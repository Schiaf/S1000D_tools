package fr.schiaf.s1000d.brex.service;

import fr.schiaf.s1000d.brex.report.Report.IncompleteRule;
import fr.schiaf.s1000d.brex.report.Report.ReportError;
import java.math.BigInteger;
import java.util.List;
import net.sf.saxon.s9api.XPathExecutable;

/**
 * Règles d'un BREX applicables en V1.
 *
 * @param checkable  règles {@code structureObjectRule} contrôlables, dans l'ordre du BREX
 * @param ignored    nombre de règles hors périmètre (flag inconnu, forme de valeur non gérée)
 * @param incomplete règles flag 2 sans {@code objectValue}, non contrôlables
 * @param errors     règles dont le {@code objectPath} n'est pas un XPath valide
 */
record BrexRules(List<StructureRule> checkable, int ignored, List<IncompleteRule> incomplete,
        List<ReportError> errors) {

    /**
     * @param id         identifiant de la règle
     * @param flag       valeur de {@code allowedObjectFlag}
     * @param objectPath chemin XPath tel que déclaré
     * @param path       chemin XPath compilé
     * @param objectUse  usage décrit dans le BREX, ou {@code null}
     * @param severity   {@code brexSeverityLevel}, ou {@code null}
     * @param values     valeurs autorisées, vide pour les flags 0 et 1
     * @param context    nom {@code .xsd} du {@code rulesContext} du bloc {@code contextRules} parent, ou {@code null}
     *                   si la règle s'applique à tous les schémas
     */
    record StructureRule(
            String id,
            String flag,
            String objectPath,
            XPathExecutable path,
            String objectUse,
            String severity,
            List<AllowedValue> values,
            String context) {
    }

    /**
     * @param form    {@code valueForm} : {@code single} ou {@code range}
     * @param allowed {@code valueAllowed} tel que déclaré
     */
    record AllowedValue(String form, String allowed) {

        /**
         * Entre bornes numériques, une plage {@code a~b} compare des nombres ({@code 00~99} accepte {@code 5}) et
         * refuse une valeur non numérique. Sinon elle contient toutes les chaînes comprises entre {@code a} et
         * {@code b} dans l'ordre « plus court d'abord, puis lexicographique » : {@code A~ZZ} accepte {@code B} et
         * {@code AA} mais pas {@code AAA}.
         *
         * @param value valeur à tester
         * @return {@code true} si la valeur est autorisée
         */
        boolean accepts(String value) {
            if (!"range".equals(form)) {
                return allowed.equals(value);
            }
            String[] bounds = allowed.split("~", 2);
            if (bounds.length < 2) {
                return allowed.equals(value);
            }
            if (isDigits(bounds[0]) && isDigits(bounds[1])) {
                return isDigits(value)
                        && new BigInteger(value).compareTo(new BigInteger(bounds[0])) >= 0
                        && new BigInteger(value).compareTo(new BigInteger(bounds[1])) <= 0;
            }
            return compareLengthFirst(value, bounds[0]) >= 0 && compareLengthFirst(value, bounds[1]) <= 0;
        }

        private static int compareLengthFirst(String first, String second) {
            int byLength = Integer.compare(first.length(), second.length());
            return byLength != 0 ? byLength : first.compareTo(second);
        }

        private static boolean isDigits(String text) {
            return !text.isEmpty() && text.chars().allMatch(Character::isDigit);
        }
    }
}
