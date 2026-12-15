package fr.schiaf.s1000d.brex.service;

import fr.schiaf.s1000d.brex.report.Report.IncompleteRule;
import fr.schiaf.s1000d.brex.report.Report.ReportError;
import fr.schiaf.s1000d.brex.report.Report.Rule;
import fr.schiaf.s1000d.brex.report.Report.Violation;
import fr.schiaf.s1000d.brex.service.BrexRules.AllowedValue;
import fr.schiaf.s1000d.brex.service.BrexRules.StructureRule;
import java.util.ArrayList;
import java.util.List;
import net.sf.saxon.s9api.Processor;
import net.sf.saxon.s9api.SaxonApiException;
import net.sf.saxon.s9api.XPathCompiler;
import net.sf.saxon.s9api.XPathExecutable;
import net.sf.saxon.s9api.XPathSelector;
import net.sf.saxon.s9api.XdmItem;
import net.sf.saxon.s9api.XdmNode;
import net.sf.saxon.s9api.XdmValue;
import net.sf.saxon.tree.util.Navigator;
import org.springframework.stereotype.Service;

/**
 * Lit les règles d'un BREX et les applique à un Data Module.
 */
@Service
public class BrexRuleEngine {

    /** Résultat du contrôle d'un Data Module. */
    record CheckResult(List<Violation> violations, List<ReportError> errors) {
    }

    private static final String FLAG_FORBIDDEN = "0";
    private static final String FLAG_REQUIRED = "1";
    private static final String FLAG_VALUES_ONLY = "2";
    private static final String TYPE_VALUE = "objectValue";
    private static final String TYPE_FORBIDDEN = "forbiddenObject";
    private static final String TYPE_REQUIRED = "requiredObject";
    private static final String REASON_NO_OBJECT_VALUE = "NO_OBJECT_VALUE";

    private final Processor processor;

    /**
     * @param processor processeur Saxon partagé
     */
    public BrexRuleEngine(Processor processor) {
        this.processor = processor;
    }

    /**
     * Extrait les {@code structureObjectRule} d'un BREX. Les flags 0 et 1 sont contrôlables ; le flag 2 l'est si toutes
     * ses valeurs sont {@code single} ou {@code range}, et incomplet s'il n'a aucune {@code objectValue}.
     * L'{@code objectValue} d'une règle flag 0 ou 1 est ignorée.
     *
     * @param brex Data Module BREX
     * @return règles contrôlables, règles incomplètes, nombre de règles ignorées et règles invalides
     */
    BrexRules parse(DmFile brex) {
        XPathCompiler xpath = processor.newXPathCompiler();
        List<StructureRule> checkable = new ArrayList<>();
        List<IncompleteRule> incomplete = new ArrayList<>();
        List<ReportError> errors = new ArrayList<>();
        int ignored = 0;
        try {
            int index = 0;
            for (XdmItem item : xpath.evaluate("//structureObjectRule", brex.document())) {
                index++;
                XdmNode rule = (XdmNode) item;
                XdmNode objectPath = (XdmNode) xpath.evaluateSingle("objectPath", rule);
                String flag = objectPath == null ? null : objectPath.attribute("allowedObjectFlag");
                boolean valueFlag = FLAG_VALUES_ONLY.equals(flag);
                List<AllowedValue> values = valueFlag ? allowedValues(xpath, rule) : List.of();
                if (objectPath == null || !(valueFlag || FLAG_FORBIDDEN.equals(flag) || FLAG_REQUIRED.equals(flag))
                        || values == null) {
                    ignored++;
                    continue;
                }
                String path = objectPath.getStringValue().strip();
                String id = ruleId(xpath, rule, brex, index);
                if (valueFlag && values.isEmpty()) {
                    incomplete.add(new IncompleteRule(brex.code().toDmc(), id, path, REASON_NO_OBJECT_VALUE));
                    continue;
                }
                try {
                    XPathExecutable compiled = xpath.compile(path);
                    checkable.add(new StructureRule(id, flag, path, compiled,
                            textOrNull(xpath, rule, "normalize-space(objectUse)"),
                            rule.attribute("brexSeverityLevel"), values,
                            DmFile.schemaFileName(textOrNull(xpath, rule, "string(ancestor::contextRules[1]/@rulesContext)"))));
                } catch (SaxonApiException e) {
                    errors.add(new ReportError(brex.file(), brex.code().toDmc(), "BREX_RULE_INVALID",
                            "objectPath invalide '" + path + "' : " + e.getMessage()));
                }
            }
        } catch (SaxonApiException e) {
            errors.add(new ReportError(brex.file(), brex.code().toDmc(), "BREX_UNREADABLE", e.getMessage()));
        }
        return new BrexRules(checkable, ignored, incomplete, errors);
    }

    /**
     * Applique les règles contrôlables d'un BREX à un Data Module.
     *
     * @param dm    Data Module à contrôler
     * @param brex  Data Module BREX appliqué
     * @param rules règles extraites de {@code brex}
     * @return violations dans l'ordre des règles puis du document, et erreurs d'évaluation
     */
    CheckResult check(DmFile dm, DmFile brex, BrexRules rules) {
        List<Violation> violations = new ArrayList<>();
        List<ReportError> errors = new ArrayList<>();
        String dmc = dm.code().toDmc();
        for (StructureRule rule : rules.checkable()) {
            if (rule.context() != null && !rule.context().equals(dm.schema())) {
                continue;
            }
            try {
                XPathSelector selector = rule.path().load();
                selector.setContextItem(dm.document());
                XdmValue selected = selector.evaluate();
                if (FLAG_REQUIRED.equals(rule.flag())) {
                    if (selected.size() == 0) {
                        violations.add(violation(dm, brex, rule, TYPE_REQUIRED, rule.objectPath(), null,
                                "Objet obligatoire absent"));
                    }
                    continue;
                }
                for (XdmItem item : selected) {
                    String nodePath = item instanceof XdmNode node
                            ? Navigator.getPath(node.getUnderlyingNode())
                            : rule.objectPath();
                    if (FLAG_FORBIDDEN.equals(rule.flag())) {
                        violations.add(violation(dm, brex, rule, TYPE_FORBIDDEN, nodePath, null,
                                "Objet interdit"));
                        continue;
                    }
                    String value = item.getStringValue().strip();
                    if (rule.values().stream().noneMatch(allowed -> allowed.accepts(value))) {
                        violations.add(violation(dm, brex, rule, TYPE_VALUE, nodePath, value,
                                "Valeur '" + value + "' non autorisée"));
                    }
                }
            } catch (SaxonApiException e) {
                errors.add(new ReportError(dm.file(), dmc, "RULE_EVALUATION_FAILED",
                        "Règle " + rule.id() + " : " + e.getMessage()));
            }
        }
        return new CheckResult(violations, errors);
    }

    private Violation violation(DmFile dm, DmFile brex, StructureRule rule, String type, String nodeXPath,
            String value, String defaultMessage) {
        String message = rule.objectUse() != null ? rule.objectUse() : defaultMessage;
        List<String> allowed = rule.values().isEmpty()
                ? null
                : rule.values().stream().map(AllowedValue::allowed).toList();
        return new Violation(dm.file(), dm.code().toDmc(), brex.code().toDmc(), brex.issue(),
                new Rule(type, rule.id(), rule.flag(), rule.objectPath(), rule.objectUse(), allowed),
                nodeXPath, value, rule.severity(), message);
    }

    /** Retourne {@code null} si une valeur a une forme non gérée, ce qui rend la règle non contrôlable. */
    private List<AllowedValue> allowedValues(XPathCompiler xpath, XdmNode rule) throws SaxonApiException {
        List<AllowedValue> values = new ArrayList<>();
        for (XdmItem item : xpath.evaluate("objectValue", rule)) {
            XdmNode node = (XdmNode) item;
            String form = node.attribute("valueForm");
            String allowed = node.attribute("valueAllowed");
            if (allowed == null || !("single".equals(form) || "range".equals(form))) {
                return null;
            }
            values.add(new AllowedValue(form, allowed));
        }
        return values;
    }

    private String ruleId(XPathCompiler xpath, XdmNode rule, DmFile brex, int index) throws SaxonApiException {
        String decision = textOrNull(xpath, rule, "string(brDecisionRef/@brDecisionIdentNumber)");
        return decision != null ? decision : brex.code().toDmc() + "#structureObjectRule[" + index + "]";
    }

    private String textOrNull(XPathCompiler xpath, XdmNode context, String expression) throws SaxonApiException {
        XdmItem result = xpath.evaluateSingle(expression, context);
        String text = result == null ? "" : result.getStringValue();
        return text.isEmpty() ? null : text;
    }
}
