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
 */
record DmFile(String file, XdmNode document, DmCode code, DmCode brexRef, int issueNumber, int inWork,
              String language) {

    /**
     * @return édition au format {@code 012-00} (numéro d'édition, version de travail)
     */
    String issue() {
        return String.format("%03d-%02d", issueNumber, inWork);
    }
}
