package fr.schiaf.s1000d.brex.service;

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

    private static final String FLAG_VALUES_ONLY = "2";
    private static final String RULE_TYPE = "objectValue";

    private final Processor processor;

    /**
     * @param processor processeur Saxon partagé
     */
    public BrexRuleEngine(Processor processor) {
        this.processor = processor;
    }

    /**
     * Extrait les {@code structureObjectRule} d'un BREX. Seules les règles {@code allowedObjectFlag="2"} dont
     * toutes les valeurs sont {@code single} ou {@code range} sont contrôlables en V1.
     *
     * @param brex Data Module BREX
     * @return règles contrôlables, nombre de règles ignorées et règles invalides
     */
    BrexRules parse(DmFile brex) {
        XPathCompiler xpath = processor.newXPathCompiler();
        List<StructureRule> checkable = new ArrayList<>();
        List<ReportError> errors = new ArrayList<>();
        int ignored = 0;
        try {
            int index = 0;
            for (XdmItem item : xpath.evaluate("//structureObjectRule", brex.document())) {
                index++;
                XdmNode rule = (XdmNode) item;
                XdmNode objectPath = (XdmNode) xpath.evaluateSingle("objectPath", rule);
                List<AllowedValue> values = allowedValues(xpath, rule);
                if (objectPath == null || !FLAG_VALUES_ONLY.equals(objectPath.attribute("allowedObjectFlag"))
                        || values == null || values.isEmpty()) {
                    ignored++;
                    continue;
                }
                String path = objectPath.getStringValue().strip();
                try {
                    XPathExecutable compiled = xpath.compile(path);
                    checkable.add(new StructureRule(ruleId(xpath, rule, brex, index), FLAG_VALUES_ONLY, path,
                            compiled, textOrNull(xpath, rule, "normalize-space(objectUse)"),
                            rule.attribute("brexSeverityLevel"), values));
                } catch (SaxonApiException e) {
                    errors.add(new ReportError(brex.file(), brex.code().toDmc(), "BREX_RULE_INVALID",
                            "objectPath invalide '" + path + "' : " + e.getMessage()));
                }
            }
        } catch (SaxonApiException e) {
            errors.add(new ReportError(brex.file(), brex.code().toDmc(), "BREX_UNREADABLE", e.getMessage()));
        }
        return new BrexRules(checkable, ignored, errors);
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
            try {
                XPathSelector selector = rule.path().load();
                selector.setContextItem(dm.document());
                XdmValue selected = selector.evaluate();
                for (XdmItem item : selected) {
                    String value = item.getStringValue().strip();
                    if (rule.values().stream().noneMatch(allowed -> allowed.accepts(value))) {
                        violations.add(violation(dm, brex, rule, item, value));
                    }
                }
            } catch (SaxonApiException e) {
                errors.add(new ReportError(dm.file(), dmc, "RULE_EVALUATION_FAILED",
                        "Règle " + rule.id() + " : " + e.getMessage()));
            }
        }
        return new CheckResult(violations, errors);
    }

    private Violation violation(DmFile dm, DmFile brex, StructureRule rule, XdmItem item, String value) {
        String nodeXPath = item instanceof XdmNode node
                ? Navigator.getPath(node.getUnderlyingNode())
                : rule.objectPath();
        String message = rule.objectUse() != null
                ? rule.objectUse()
                : "Valeur '" + value + "' non autorisée";
        List<String> allowed = rule.values().stream().map(AllowedValue::allowed).toList();
        return new Violation(dm.file(), dm.code().toDmc(), brex.code().toDmc(), brex.issue(),
                new Rule(RULE_TYPE, rule.id(), rule.flag(), rule.objectPath(), rule.objectUse(), allowed),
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
