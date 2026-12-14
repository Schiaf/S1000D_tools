package fr.schiaf.s1000d.brex.report;

import java.util.List;

/**
 * Rapport de contrôle BREX, neutre vis-à-vis du format de sortie.
 *
 * @param tool         outil ayant produit le rapport
 * @param s1000dIssue  version S1000D ciblée
 * @param inputFolder  dossier analysé
 * @param summary      compteurs de synthèse
 * @param violations   non-conformités BREX
 * @param errors       problèmes d'exécution (BREX introuvable, XML mal formé…)
 * @param skipped      fichiers XML qui ne sont pas des Data Modules
 * @param incompleteRules règles BREX non contrôlables car incomplètes, une entrée par BREX
 */
public record Report(
        Tool tool,
        String s1000dIssue,
        String inputFolder,
        Summary summary,
        List<Violation> violations,
        List<ReportError> errors,
        List<SkippedFile> skipped,
        List<IncompleteRule> incompleteRules) {

    /**
     * @param name    nom de l'outil
     * @param version version de l'outil
     */
    public record Tool(String name, String version) {
    }

    /**
     * @param filesScanned     fichiers *.XML analysés
     * @param dmChecked        Data Modules contrôlés contre un BREX
     * @param dmWithViolations Data Modules ayant au moins une violation
     * @param violations       nombre de violations
     * @param errors           nombre d'erreurs
     * @param skipped          nombre de fichiers ignorés
     * @param rulesIgnored     règles BREX non gérées en V1 (flag autre que 2, forme de valeur inconnue)
     * @param rulesIncomplete  règles BREX non contrôlables car incomplètes (flag 2 sans {@code objectValue})
     */
    public record Summary(
            int filesScanned,
            int dmChecked,
            int dmWithViolations,
            int violations,
            int errors,
            int skipped,
            int rulesIgnored,
            int rulesIncomplete) {
    }

    /**
     * @param brexDmc    code du BREX contenant la règle
     * @param id         identifiant de la règle
     * @param objectPath chemin XPath de la règle
     * @param reason     motif, {@code NO_OBJECT_VALUE} pour une règle flag 2 sans {@code objectValue}
     */
    public record IncompleteRule(String brexDmc, String id, String objectPath, String reason) {
    }

    /**
     * @param file        chemin relatif du Data Module
     * @param dmc         code du Data Module
     * @param brexDmc     code du BREX appliqué
     * @param brexIssue   édition du BREX appliqué, au format {@code 012-00} (numéro d'édition, version de travail)
     * @param rule       règle BREX violée
     * @param nodeXPath   chemin du nœud fautif
     * @param actualValue valeur trouvée
     * @param severity    {@code brexSeverityLevel} de la règle, absent si non défini
     * @param message     message de violation
     */
    public record Violation(
            String file,
            String dmc,
            String brexDmc,
            String brexIssue,
            Rule rule,
            String nodeXPath,
            String actualValue,
            String severity,
            String message) {
    }

    /**
     * @param type              {@code objectValue} (flag 2), {@code forbiddenObject} (flag 0) ou
     *                          {@code requiredObject} (flag 1)
     * @param id                identifiant de la règle
     * @param allowedObjectFlag drapeau {@code allowedObjectFlag} de la règle
     * @param objectPath        chemin XPath de la règle
     * @param objectUse         usage décrit dans le BREX
     * @param allowedValues     valeurs autorisées telles que déclarées, absent pour les flags 0 et 1
     */
    public record Rule(
            String type,
            String id,
            String allowedObjectFlag,
            String objectPath,
            String objectUse,
            List<String> allowedValues) {
    }

    /**
     * @param file    chemin relatif du fichier
     * @param dmc     code du Data Module, déduit du nom de fichier si le XML est illisible
     * @param code    code d'erreur
     * @param message description de l'erreur
     */
    public record ReportError(String file, String dmc, String code, String message) {
    }

    /**
     * @param file   chemin relatif du fichier
     * @param reason motif de l'exclusion
     */
    public record SkippedFile(String file, String reason) {
    }
}
