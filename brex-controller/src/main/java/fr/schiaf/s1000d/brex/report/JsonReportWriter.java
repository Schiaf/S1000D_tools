package fr.schiaf.s1000d.brex.report;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.springframework.stereotype.Component;

/**
 * Sérialise un {@link Report} en JSON, sur stdout ou dans un fichier.
 */
@Component
public class JsonReportWriter {

    private final ObjectMapper mapper = new ObjectMapper()
            .enable(SerializationFeature.INDENT_OUTPUT)
            .setSerializationInclusion(JsonInclude.Include.NON_NULL);

    /**
     * Écrit le rapport.
     *
     * @param report rapport à écrire
     * @param output fichier de destination, ou {@code null} pour stdout
     * @throws IOException si l'écriture échoue
     */
    public void write(Report report, Path output) throws IOException {
        String json = mapper.writeValueAsString(report);
        if (output == null) {
            PrintStream out = new PrintStream(System.out, true, StandardCharsets.UTF_8);
            out.println(json);
        } else {
            Files.writeString(output, json + System.lineSeparator(), StandardCharsets.UTF_8);
        }
    }
}
