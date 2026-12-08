package fr.schiaf.s1000d.brex.service;

import net.sf.saxon.s9api.XdmNode;

/**
 * Code d'un Data Module (élément {@code dmCode}), sans numéro d'édition.
 *
 * @param modelIdentCode      code du modèle
 * @param systemDiffCode      code de différence système
 * @param systemCode          code système
 * @param subSystemCode       code sous-système
 * @param subSubSystemCode    code sous-sous-système
 * @param assyCode            code d'ensemble
 * @param disassyCode         code de démontage
 * @param disassyCodeVariant  variante du code de démontage
 * @param infoCode            code d'information
 * @param infoCodeVariant     variante du code d'information
 * @param itemLocationCode    code d'emplacement
 */
public record DmCode(
        String modelIdentCode,
        String systemDiffCode,
        String systemCode,
        String subSystemCode,
        String subSubSystemCode,
        String assyCode,
        String disassyCode,
        String disassyCodeVariant,
        String infoCode,
        String infoCodeVariant,
        String itemLocationCode) {

    /**
     * Lit les attributs d'un élément {@code dmCode}.
     *
     * @param dmCodeNode élément {@code dmCode}
     * @return code correspondant, les attributs absents valant la chaîne vide
     */
    static DmCode from(XdmNode dmCodeNode) {
        return new DmCode(
                attribute(dmCodeNode, "modelIdentCode"),
                attribute(dmCodeNode, "systemDiffCode"),
                attribute(dmCodeNode, "systemCode"),
                attribute(dmCodeNode, "subSystemCode"),
                attribute(dmCodeNode, "subSubSystemCode"),
                attribute(dmCodeNode, "assyCode"),
                attribute(dmCodeNode, "disassyCode"),
                attribute(dmCodeNode, "disassyCodeVariant"),
                attribute(dmCodeNode, "infoCode"),
                attribute(dmCodeNode, "infoCodeVariant"),
                attribute(dmCodeNode, "itemLocationCode"));
    }

    /**
     * @return code au format des noms de fichier, ex. {@code DMC-S1000DBIKE-AAA-D00-00-00-00AA-041A-A}
     */
    public String toDmc() {
        return "DMC-" + modelIdentCode + "-" + systemDiffCode + "-" + systemCode + "-"
                + subSystemCode + subSubSystemCode + "-" + assyCode + "-"
                + disassyCode + disassyCodeVariant + "-" + infoCode + infoCodeVariant
                + (itemLocationCode.isEmpty() ? "" : "-" + itemLocationCode);
    }

    private static String attribute(XdmNode node, String name) {
        String value = node.attribute(name);
        return value == null ? "" : value;
    }
}
