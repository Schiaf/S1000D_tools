package fr.schiaf.s1000d.brex.service;

import net.sf.saxon.s9api.XdmNode;

/**
 * Data Module chargé en mémoire.
 *
 * @param file        chemin relatif au dossier d'entrée, avec des {@code /}
 * @param document    document XML parsé
 * @param code        code du Data Module
 * @param brexRef     code du BREX référencé par {@code brexDmRef}, ou {@code null} s'il est absent
 * @param issueNumber numéro d'édition
 * @param inWork      numéro de version de travail
 * @param language    langue au format {@code en-US}, vide si absente
 * @param schema      nom de fichier {@code .xsd} de {@code xsi:noNamespaceSchemaLocation}, ou {@code null} s'il est
 *                    absent ou vide
 */
record DmFile(String file, XdmNode document, DmCode code, DmCode brexRef, int issueNumber, int inWork,
              String language, String schema) {

    /**
     * Seul le nom de fichier compte : une même famille de schémas est référencée par des URL différentes.
     *
     * @param location URL ou chemin d'un schéma, ou {@code null}
     * @return nom de fichier du schéma, ou {@code null} si {@code location} est absent ou vide
     */
    static String schemaFileName(String location) {
        if (location == null) {
            return null;
        }
        String trimmed = location.strip();
        String name = trimmed.substring(Math.max(trimmed.lastIndexOf('/'), trimmed.lastIndexOf('\\')) + 1);
        return name.isEmpty() ? null : name;
    }

    /**
     * @return édition au format {@code 012-00} (numéro d'édition, version de travail)
     */
    String issue() {
        return String.format("%03d-%02d", issueNumber, inWork);
    }
}
