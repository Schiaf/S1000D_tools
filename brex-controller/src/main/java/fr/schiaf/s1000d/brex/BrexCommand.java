package fr.schiaf.s1000d.brex;

import fr.schiaf.s1000d.brex.report.JsonReportWriter;
import fr.schiaf.s1000d.brex.report.Report;
import fr.schiaf.s1000d.brex.service.ControlService;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.Callable;
import org.springframework.stereotype.Component;
import picocli.CommandLine.Command;
import picocli.CommandLine.Option;
import picocli.CommandLine.Parameters;

/**
 * Commande « brex-controller » : contrôle les Data Modules d'un dossier contre leur BREX.
 *
 * <p>Codes de sortie : 0 = aucune violation, 1 = violations, 2 = erreur (prioritaire).
 */
@Component
@Command(name = "brex-controller", mixinStandardHelpOptions = true,
        description = "Contrôle les Data Modules S1000D d'un dossier contre leur BREX.")
public class BrexCommand implements Callable<Integer> {

    static final int EXIT_OK = 0;
    static final int EXIT_VIOLATIONS = 1;
    static final int EXIT_ERROR = 2;

    @Parameters(index = "0", paramLabel = "DOSSIER", description = "Dossier contenant les fichiers XML à contrôler.")
    private Path folder;

    @Option(names = {"-o", "--output"}, paramLabel = "FICHIER",
            description = "Écrit le rapport JSON dans ce fichier au lieu de stdout.")
    private Path output;

    private final ControlService controlService;
    private final JsonReportWriter reportWriter;

    /**
     * @param controlService service de contrôle
     * @param reportWriter   sérialiseur du rapport
     */
    public BrexCommand(ControlService controlService, JsonReportWriter reportWriter) {
        this.controlService = controlService;
        this.reportWriter = reportWriter;
    }

    @Override
    public Integer call() {
        if (!Files.isDirectory(folder)) {
            System.err.println("Dossier introuvable : " + folder);
            return EXIT_ERROR;
        }
        Report report;
        try {
            report = controlService.control(folder);
        } catch (UncheckedIOException e) {
            System.err.println("Lecture du dossier impossible : " + e.getCause().getMessage());
            return EXIT_ERROR;
        }
        try {
            reportWriter.write(report, output);
        } catch (IOException e) {
            System.err.println("Écriture du rapport impossible : " + e.getMessage());
            return EXIT_ERROR;
        }
        if (report.summary().errors() > 0) {
            return EXIT_ERROR;
        }
        return report.summary().violations() > 0 ? EXIT_VIOLATIONS : EXIT_OK;
    }
}
