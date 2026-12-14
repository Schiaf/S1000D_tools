package fr.schiaf.s1000d.brex;

import fr.schiaf.s1000d.brex.service.BrexRuleEngine;
import fr.schiaf.s1000d.brex.service.ControlService;
import fr.schiaf.s1000d.brex.service.DmCatalog;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import net.sf.saxon.s9api.Processor;

/**
 * Accès aux fichiers réels du jeu S1000D Bike et assemblage du service de contrôle, sans mock.
 */
public final class SampleFiles {

    public static final Path SAMPLES = Path.of("..", "samples", "s1000d-6.0");

    public static final String BREX_BIKE = "DMC-S1000DBIKE-AAA-D00-00-00-00AA-022A-D_011-00_EN-US.XML";
    public static final String BREX_PARENT = "DMC-S1000D-H-04-10-0301-00A-022A-D_001-00_EN-US.XML";
    public static final String DM_CONFORME = "DMC-S1000DBIKE-AAA-D00-00-00-00AA-041A-A_012-00_EN-US.XML";
    public static final String DM_CONFORME_BIS = "DMC-S1000DBIKE-AAA-D00-00-00-00AA-042A-A_011-00_EN-US.XML";
    public static final String DM_ERR_1 = "DMC-ERR-AAA-D00-00-00-00AA-041A-A_012-00_EN-US.XML";
    public static final String DM_ERR_2 = "DMC-ERR-AAA-D10-00-00-00AA-258A-A_011-00_EN-US.XML";
    public static final String DM_ERR_3 = "DMC-ERR-AAA-D00-00-00-00AA-999A-A_006-00_EN-US.XML";
    public static final String DM_ERR_4 = "DMC-ERR-AAA-D00-00-00-00AA-330A-A_011-00_EN-US.XML";
    public static final String DM_BIKE_330 = "DMC-S1000DBIKE-AAA-D00-00-00-00AA-330A-A_011-00_EN-US.XML";
    public static final String DDN = "DDN-S1000DBIKE-B6865-B6865-2024-00001.XML";

    private SampleFiles() {
    }

    /**
     * @return service de contrôle assemblé avec Saxon et le parseur XML réels
     */
    public static ControlService controlService() {
        Processor processor = new Processor(false);
        return new ControlService(new DmCatalog(processor), new BrexRuleEngine(processor), "test");
    }

    /**
     * Copie des fichiers du jeu Bike dans un dossier de travail.
     *
     * @param target dossier de destination
     * @param names  noms des fichiers du jeu Bike
     */
    public static void copy(Path target, String... names) throws IOException {
        for (String name : names) {
            Files.copy(SAMPLES.resolve(name), target.resolve(name));
        }
    }

    /**
     * @param name nom d'un fichier du jeu Bike
     * @return son contenu texte
     */
    public static String read(String name) throws IOException {
        return Files.readString(SAMPLES.resolve(name), StandardCharsets.UTF_8);
    }

    /**
     * Écrit un fichier dans un dossier de travail.
     *
     * @param target  dossier de destination
     * @param name    nom du fichier
     * @param content contenu texte
     */
    public static void write(Path target, String name, String content) throws IOException {
        Files.writeString(target.resolve(name), content, StandardCharsets.UTF_8);
    }
}
