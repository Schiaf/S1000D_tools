package fr.schiaf.s1000d.brex;

import static fr.schiaf.s1000d.brex.SampleFiles.BREX_BIKE;
import static fr.schiaf.s1000d.brex.SampleFiles.BREX_PARENT;
import static fr.schiaf.s1000d.brex.SampleFiles.DM_CONFORME;
import static fr.schiaf.s1000d.brex.SampleFiles.DM_CONFORME_BIS;
import static fr.schiaf.s1000d.brex.SampleFiles.DM_ERR_1;
import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import fr.schiaf.s1000d.brex.report.JsonReportWriter;
import fr.schiaf.s1000d.brex.report.Report;
import fr.schiaf.s1000d.brex.service.ControlService;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import picocli.CommandLine;

class BrexCommandTest {

    private final ObjectMapper mapper = new ObjectMapper();

    private record Result(int exitCode, String stdout) {
    }

    private Result run(String... args) {
        PrintStream original = System.out;
        ByteArrayOutputStream captured = new ByteArrayOutputStream();
        System.setOut(new PrintStream(captured, true, StandardCharsets.UTF_8));
        try {
            BrexCommand command = new BrexCommand(SampleFiles.controlService(), new JsonReportWriter());
            int exitCode = new CommandLine(command).execute(args);
            return new Result(exitCode, captured.toString(StandardCharsets.UTF_8));
        } finally {
            System.setOut(original);
        }
    }

    @Test
    void execute_dossierConforme_codeSortie0(@TempDir Path folder) throws IOException {
        SampleFiles.copy(folder, BREX_BIKE, BREX_PARENT, DM_CONFORME);

        assertThat(run(folder.toString()).exitCode()).isZero();
    }

    @Test
    void execute_dossierAvecViolation_codeSortie1(@TempDir Path folder) throws IOException {
        SampleFiles.copy(folder, BREX_BIKE, BREX_PARENT, DM_CONFORME, DM_ERR_1);

        assertThat(run(folder.toString()).exitCode()).isEqualTo(1);
    }

    @Test
    void execute_brexIntrouvableEtViolation_codeSortie2PrioritaireSur1(@TempDir Path folder) throws IOException {
        SampleFiles.copy(folder, BREX_BIKE, BREX_PARENT, DM_ERR_1);
        SampleFiles.write(folder, DM_CONFORME_BIS,
                SampleFiles.read(DM_CONFORME_BIS).replaceFirst("infoCode=\"022\"", "infoCode=\"023\""));

        assertThat(run(folder.toString()).exitCode()).isEqualTo(2);
    }

    @Test
    void execute_dmSansSchemaLocationEtAutreDmEnViolation_codeSortie2PrioritaireSur1() {
        Path scenario = Path.of("src", "test", "resources", "contextrules", "dm-sans-schema-et-dm-ipd");

        assertThat(run(scenario.toString()).exitCode()).isEqualTo(2);
    }

    @Test
    void run_exceptionInattendueDuControle_codeSortie2PlutotQueLeCodeDesViolations(@TempDir Path folder) {
        ControlService plantage = new ControlService(null, null, "test") {
            @Override
            public Report control(Path dossier) {
                throw new IllegalStateException("plantage simulé");
            }
        };
        BrexCommandRunner runner = new BrexCommandRunner(new BrexCommand(plantage, new JsonReportWriter()));

        runner.run(folder.toString());

        assertThat(runner.getExitCode()).isEqualTo(2);
    }

    @Test
    void execute_dossierInexistant_codeSortie2(@TempDir Path folder) {
        assertThat(run(folder.resolve("absent").toString()).exitCode()).isEqualTo(2);
    }

    @Test
    void execute_sansOutput_stdoutContientUniquementLeJson(@TempDir Path folder) throws IOException {
        SampleFiles.copy(folder, BREX_BIKE, BREX_PARENT, DM_ERR_1);

        Result result = run(folder.toString());

        JsonNode json = mapper.readTree(result.stdout());
        assertThat(json.path("s1000dIssue").asText()).isEqualTo("6.0");
        assertThat(json.path("violations").get(0).path("rule").path("id").asText()).isEqualTo("BIKE-BR-00052");
    }

    @Test
    void execute_avecOutput_rapportDansLeFichierEtStdoutVide(@TempDir Path folder) throws IOException {
        Path input = Files.createDirectory(folder.resolve("input"));
        SampleFiles.copy(input, BREX_BIKE, BREX_PARENT, DM_ERR_1);
        Path rapport = folder.resolve("rapport.json");

        Result result = run(input.toString(), "--output", rapport.toString());

        assertThat(result.stdout()).isEmpty();
        JsonNode json = mapper.readTree(Files.readString(rapport, StandardCharsets.UTF_8));
        assertThat(json.path("summary").path("violations").asInt()).isEqualTo(1);
    }
}
