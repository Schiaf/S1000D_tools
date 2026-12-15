package fr.schiaf.s1000d.brex.service;

import fr.schiaf.s1000d.brex.report.Report;
import fr.schiaf.s1000d.brex.report.Report.IncompleteRule;
import fr.schiaf.s1000d.brex.report.Report.ReportError;
import fr.schiaf.s1000d.brex.report.Report.Summary;
import fr.schiaf.s1000d.brex.report.Report.Tool;
import fr.schiaf.s1000d.brex.report.Report.Violation;
import fr.schiaf.s1000d.brex.service.BrexRuleEngine.CheckResult;
import fr.schiaf.s1000d.brex.service.DmCatalog.Catalog;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Contrôle les Data Modules d'un dossier contre le BREX que chacun référence.
 */
@Service
public class ControlService {

    private static final String TOOL_NAME = "brex-controller";
    private static final String S1000D_ISSUE = "6.0";

    private final DmCatalog catalog;
    private final BrexRuleEngine engine;
    private final String version;

    /**
     * @param catalog chargeur de fichiers XML
     * @param engine  moteur de règles BREX
     * @param version version de l'outil
     */
    public ControlService(DmCatalog catalog, BrexRuleEngine engine, @Value("${app.version}") String version) {
        this.catalog = catalog;
        this.engine = engine;
        this.version = version;
    }

    /**
     * Contrôle tous les Data Modules du dossier. Un problème sur un fichier est rapporté sans interrompre les autres.
     *
     * @param folder dossier d'entrée
     * @return rapport de contrôle
     */
    public Report control(Path folder) {
        Catalog loaded = catalog.load(folder);
        Map<DmCode, List<DmFile>> dmsByCode = loaded.dms().stream().collect(Collectors.groupingBy(DmFile::code));
        Map<String, BrexRules> rulesByBrex = new HashMap<>();
        List<Violation> violations = new ArrayList<>();
        List<ReportError> errors = new ArrayList<>(loaded.errors());
        List<IncompleteRule> incompleteRules = new ArrayList<>();
        int dmChecked = 0;
        int dmWithViolations = 0;
        int rulesIgnored = 0;

        for (DmFile dm : loaded.dms()) {
            if (dm.schema() == null) {
                errors.add(new ReportError(dm.file(), dm.code().toDmc(), "DM_SCHEMA_MISSING",
                        "Aucun xsi:noNamespaceSchemaLocation sur l'élément racine du Data Module."));
                continue;
            }
            if (dm.brexRef() == null) {
                errors.add(new ReportError(dm.file(), dm.code().toDmc(), "BREX_REF_MISSING",
                        "Aucun brexDmRef dans le Data Module."));
                continue;
            }
            DmFile brex = resolveBrex(dm, dmsByCode);
            if (brex == null) {
                errors.add(new ReportError(dm.file(), dm.code().toDmc(), "BREX_NOT_FOUND",
                        "brexDmRef " + dm.brexRef().toDmc() + " introuvable dans le dossier."));
                continue;
            }
            BrexRules rules = rulesByBrex.get(brex.file());
            if (rules == null) {
                rules = engine.parse(brex);
                rulesByBrex.put(brex.file(), rules);
                errors.addAll(rules.errors());
                rulesIgnored += rules.ignored();
                incompleteRules.addAll(rules.incomplete());
            }
            CheckResult result = engine.check(dm, brex, rules);
            violations.addAll(result.violations());
            errors.addAll(result.errors());
            dmChecked++;
            if (!result.violations().isEmpty()) {
                dmWithViolations++;
            }
        }
        errors.sort(Comparator.comparing(ReportError::file));

        Summary summary = new Summary(loaded.filesScanned(), dmChecked, dmWithViolations, violations.size(),
                errors.size(), loaded.skipped().size(), rulesIgnored, incompleteRules.size());
        return new Report(new Tool(TOOL_NAME, version), S1000D_ISSUE, folder.toAbsolutePath().normalize().toString(),
                summary, violations, errors, loaded.skipped(), incompleteRules);
    }

    /**
     * Le BREX référencé sans numéro d'édition est résolu vers la langue du Data Module, puis l'édition la plus haute.
     * À égalité, le premier fichier par ordre de chemin l'emporte.
     */
    private DmFile resolveBrex(DmFile dm, Map<DmCode, List<DmFile>> dmsByCode) {
        return dmsByCode.getOrDefault(dm.brexRef(), List.of()).stream()
                .max(Comparator.comparing((DmFile candidate) -> candidate.language().equals(dm.language()))
                        .thenComparingInt(DmFile::issueNumber)
                        .thenComparingInt(DmFile::inWork))
                .orElse(null);
    }
}
