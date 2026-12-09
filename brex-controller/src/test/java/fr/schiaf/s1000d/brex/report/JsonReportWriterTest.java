package fr.schiaf.s1000d.brex.report;

import static fr.schiaf.s1000d.brex.SampleFiles.BREX_BIKE;
import static fr.schiaf.s1000d.brex.SampleFiles.BREX_PARENT;
import static fr.schiaf.s1000d.brex.SampleFiles.DM_BIKE_330;
import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import fr.schiaf.s1000d.brex.SampleFiles;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class JsonReportWriterTest {

    @Test
    void write_violationFlag1EtReglesIncompletes_champsAbsentsOmisEtIncompleteRulesPresent(@TempDir Path folder)
            throws IOException {
        Path input = Files.createDirectory(folder.resolve("input"));
        String regle = "</structureObjectRule><structureObjectRule>"
                + "<brDecisionRef brDecisionIdentNumber=\"BIKE-BR-TEST-1\"/>"
                + "<objectPath allowedObjectFlag=\"1\">//orderedList</objectPath>"
                + "<objectUse>Procedural DM must contain a numbered list</objectUse></structureObjectRule>";
        SampleFiles.write(input, BREX_BIKE,
                SampleFiles.read(BREX_BIKE).replaceFirst("</structureObjectRule>", regle));
        SampleFiles.copy(input, BREX_PARENT, DM_BIKE_330);
        Report report = SampleFiles.controlService().control(input);
        Path output = folder.resolve("rapport.json");

        new JsonReportWriter().write(report, output);

        JsonNode json = new ObjectMapper().readTree(Files.readString(output));
        JsonNode violation = json.get("violations").get(0);
        assertThat(violation.get("rule").get("type").asText()).isEqualTo("requiredObject");
        assertThat(violation.get("rule").has("allowedValues")).isFalse();
        assertThat(violation.has("actualValue")).isFalse();
        assertThat(violation.has("severity")).isFalse();
        assertThat(json.get("summary").get("rulesIncomplete").asInt()).isEqualTo(19);
        assertThat(json.get("incompleteRules")).hasSize(19);
        assertThat(json.get("incompleteRules").get(0).fieldNames())
                .toIterable().containsExactly("brexDmc", "id", "objectPath", "reason");
    }
}
