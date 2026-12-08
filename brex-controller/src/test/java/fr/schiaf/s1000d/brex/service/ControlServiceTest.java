package fr.schiaf.s1000d.brex.service;

import static fr.schiaf.s1000d.brex.SampleFiles.BREX_BIKE;
import static fr.schiaf.s1000d.brex.SampleFiles.BREX_PARENT;
import static fr.schiaf.s1000d.brex.SampleFiles.DDN;
import static fr.schiaf.s1000d.brex.SampleFiles.DM_CONFORME;
import static fr.schiaf.s1000d.brex.SampleFiles.DM_CONFORME_BIS;
import static fr.schiaf.s1000d.brex.SampleFiles.DM_ERR_1;
import static fr.schiaf.s1000d.brex.SampleFiles.DM_ERR_2;
import static fr.schiaf.s1000d.brex.SampleFiles.DM_ERR_3;
import static fr.schiaf.s1000d.brex.SampleFiles.SAMPLES;
import static org.assertj.core.api.Assertions.assertThat;

import fr.schiaf.s1000d.brex.SampleFiles;
import fr.schiaf.s1000d.brex.report.Report;
import fr.schiaf.s1000d.brex.report.Report.ReportError;
import fr.schiaf.s1000d.brex.report.Report.Violation;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ControlServiceTest {

    private static final String DMC_ERR_1 = "DMC-ERR-AAA-D00-00-00-00AA-041A-A";
    private static final String DMC_ERR_2 = "DMC-ERR-AAA-D10-00-00-00AA-258A-A";
    private static final String DMC_ERR_3 = "DMC-ERR-AAA-D00-00-00-00AA-999A-A";
    private static final String DMC_BIKE_042 = "DMC-S1000DBIKE-AAA-D00-00-00-00AA-042A-A";

    private final ControlService service = SampleFiles.controlService();

    @Test
    void control_jeuBikeComplet_seulsLesTroisDmErrSontEnViolation() {
        Report report = service.control(SAMPLES);

        assertThat(report.violations()).extracting(Violation::dmc)
                .containsOnly(DMC_ERR_1, DMC_ERR_2, DMC_ERR_3);
        assertThat(report.summary().dmWithViolations()).isEqualTo(3);
        assertThat(report.errors()).isEmpty();
    }

    @Test
    void control_jeuBikeComplet_ddnIgnoreEtAbsentDesErreurs() {
        Report report = service.control(SAMPLES);

        assertThat(report.skipped()).extracting(Report.SkippedFile::file).contains(DDN);
        assertThat(report.errors()).extracting(ReportError::file).doesNotContain(DDN);
    }

    @Test
    void control_dmErr1ModelIdentHorsListe_violationBr00052(@TempDir Path folder) throws IOException {
        SampleFiles.copy(folder, BREX_BIKE, BREX_PARENT, DM_ERR_1);

        Report report = service.control(folder);

        assertThat(report.violations()).singleElement().satisfies(violation -> {
            assertThat(violation.dmc()).isEqualTo(DMC_ERR_1);
            assertThat(violation.brexDmc()).isEqualTo("DMC-S1000DBIKE-AAA-D00-00-00-00AA-022A-D");
            assertThat(violation.brexIssue()).isEqualTo("011-00");
            assertThat(violation.rule().id()).isEqualTo("BIKE-BR-00052");
            assertThat(violation.rule().allowedValues()).containsExactly("S1000DBIKE", "S1000DLIGHTING", "BRAKE");
            assertThat(violation.actualValue()).isEqualTo("ERR");
            assertThat(violation.nodeXPath()).endsWith("/dmCode[1]/@modelIdentCode");
            assertThat(violation.severity()).isNull();
        });
    }

    @Test
    void control_dmErr2SystemCodeHorsPlage_violationBr00053(@TempDir Path folder) throws IOException {
        SampleFiles.copy(folder, BREX_BIKE, BREX_PARENT, DM_ERR_2);

        Report report = service.control(folder);

        assertThat(report.violations()).filteredOn(violation -> violation.rule().id().equals("BIKE-BR-00053"))
                .singleElement().satisfies(violation -> {
                    assertThat(violation.dmc()).isEqualTo(DMC_ERR_2);
                    assertThat(violation.actualValue()).isEqualTo("D10");
                    assertThat(violation.rule().allowedValues()).containsExactly("D00~D09", "DA0~DA9");
                });
    }

    @Test
    void control_dmErr3InfoCodeHorsListe_violationBr00012(@TempDir Path folder) throws IOException {
        SampleFiles.copy(folder, BREX_BIKE, BREX_PARENT, DM_ERR_3);

        Report report = service.control(folder);

        assertThat(report.violations()).filteredOn(violation -> violation.rule().id().equals("BIKE-BR-00012"))
                .singleElement().satisfies(violation -> {
                    assertThat(violation.dmc()).isEqualTo(DMC_ERR_3);
                    assertThat(violation.actualValue()).isEqualTo("999");
                });
    }

    @Test
    void control_deuxEditionsDuBrex_plusHauteEditionAppliquee(@TempDir Path folder) throws IOException {
        SampleFiles.copy(folder, BREX_BIKE, BREX_PARENT, DM_CONFORME);
        assertThat(service.control(folder).violations()).isEmpty();

        // L'édition 012 retire le modèle S1000DBIKE de la liste autorisée.
        String edition012 = SampleFiles.read(BREX_BIKE)
                .replace("issueNumber=\"011\"", "issueNumber=\"012\"")
                .replace("valueAllowed=\"S1000DBIKE\"", "valueAllowed=\"S1000DBIKE-RETIRE\"");
        SampleFiles.write(folder, "DMC-S1000DBIKE-AAA-D00-00-00-00AA-022A-D_012-00_EN-US.XML", edition012);

        Report report = service.control(folder);

        assertThat(report.violations()).extracting(Violation::rule).extracting(Report.Rule::id)
                .contains("BIKE-BR-00052");
        assertThat(report.violations()).extracting(Violation::brexIssue).containsOnly("012-00");
        assertThat(report.violations()).extracting(Violation::dmc)
                .contains("DMC-S1000DBIKE-AAA-D00-00-00-00AA-041A-A");
    }

    @Test
    void control_brexIntrouvable_erreurAvecDmcSansInterrompreLesAutresDm(@TempDir Path folder) throws IOException {
        SampleFiles.copy(folder, BREX_BIKE, BREX_PARENT, DM_ERR_1);
        // brexDmRef pointe vers l'information code 023, absente du dossier.
        SampleFiles.write(folder, DM_CONFORME_BIS,
                SampleFiles.read(DM_CONFORME_BIS).replaceFirst("infoCode=\"022\"", "infoCode=\"023\""));

        Report report = service.control(folder);

        assertThat(report.errors()).singleElement().satisfies(error -> {
            assertThat(error.code()).isEqualTo("BREX_NOT_FOUND");
            assertThat(error.dmc()).isEqualTo(DMC_BIKE_042);
            assertThat(error.file()).isEqualTo(DM_CONFORME_BIS);
        });
        assertThat(report.violations()).extracting(Violation::dmc).contains(DMC_ERR_1);
    }

    @Test
    void control_dmSansBrexDmRef_erreurBrexRefMissing(@TempDir Path folder) throws IOException {
        SampleFiles.copy(folder, BREX_BIKE, BREX_PARENT);
        SampleFiles.write(folder, DM_CONFORME_BIS, SampleFiles.read(DM_CONFORME_BIS)
                .replaceAll("(?s)<brexDmRef>.*?</brexDmRef>", ""));

        Report report = service.control(folder);

        assertThat(report.errors()).singleElement().satisfies(error -> {
            assertThat(error.code()).isEqualTo("BREX_REF_MISSING");
            assertThat(error.dmc()).isEqualTo(DMC_BIKE_042);
        });
    }

    @Test
    void control_xmlMalForme_erreurAvecDmcDuNomDeFichier(@TempDir Path folder) throws IOException {
        SampleFiles.copy(folder, BREX_BIKE, BREX_PARENT, DM_ERR_1);
        String tronque = "DMC-S1000DBIKE-AAA-D00-00-00-00AA-999A-A_001-00_EN-US.XML";
        SampleFiles.write(folder, tronque, "<dmodule><identAndStatusSection>");

        Report report = service.control(folder);

        assertThat(report.errors()).singleElement().satisfies(error -> {
            assertThat(error.code()).isEqualTo("XML_MALFORMED");
            assertThat(error.file()).isEqualTo(tronque);
            assertThat(error.dmc()).isEqualTo("DMC-S1000DBIKE-AAA-D00-00-00-00AA-999A-A");
        });
        assertThat(report.violations()).extracting(Violation::dmc).contains(DMC_ERR_1);
    }

    @Test
    void control_jeuBikeComplet_reglesNonControleesCompteesCommeIgnorees() {
        Report report = service.control(SAMPLES);

        // 182 règles interdites ou simplement autorisées (flag 0 ou 1) + 19 règles flag 2 sans objectValue.
        assertThat(report.summary().rulesIgnored()).isEqualTo(201);
    }

    @Test
    void control_regleFlag2SansObjectValue_compteeCommeIgnoreeEtNonControlee(@TempDir Path avant, @TempDir Path apres)
            throws IOException {
        SampleFiles.copy(avant, BREX_BIKE, BREX_PARENT, DM_ERR_1);
        int ignoreesAvant = service.control(avant).summary().rulesIgnored();

        // BIKE-BR-00052 n'a plus aucune valeur autorisée déclarée.
        String brexSansValeurs = SampleFiles.read(BREX_BIKE).replaceAll(
                "(?s)<objectValue valueForm=\"single\"\\s+valueAllowed=\"(S1000DBIKE|S1000DLIGHTING|BRAKE)\""
                        + "\\s+valueTailoring=\"closed\">[^<]*</objectValue>", "");
        SampleFiles.write(apres, BREX_BIKE, brexSansValeurs);
        SampleFiles.copy(apres, BREX_PARENT, DM_ERR_1);

        Report report = service.control(apres);

        assertThat(report.summary().rulesIgnored()).isEqualTo(ignoreesAvant + 1);
        assertThat(report.violations()).isEmpty();
    }

    @Test
    void control_objectPathInvalideDansLeBrex_erreurBrexRuleInvalideEtAutresReglesAppliquees(@TempDir Path folder)
            throws IOException {
        String brexCasse = SampleFiles.read(BREX_BIKE)
                .replace("//dmAddress/dmIdent/dmCode/@modelIdentCode", "//dmAddress/[");
        SampleFiles.write(folder, BREX_BIKE, brexCasse);
        SampleFiles.copy(folder, BREX_PARENT, DM_ERR_2);

        Report report = service.control(folder);

        assertThat(report.errors()).filteredOn(error -> error.code().equals("BREX_RULE_INVALID"))
                .singleElement().satisfies(error -> {
                    assertThat(error.file()).isEqualTo(BREX_BIKE);
                    assertThat(error.dmc()).isEqualTo("DMC-S1000DBIKE-AAA-D00-00-00-00AA-022A-D");
                });
        assertThat(report.violations()).extracting(violation -> violation.rule().id())
                .containsExactly("BIKE-BR-00053");
    }

    @Test
    void control_regleAvecBrexSeverityLevel_laViolationPorteLaSeverite(@TempDir Path folder) throws IOException {
        String brex = SampleFiles.read(BREX_BIKE).replaceFirst("<structureObjectRule>",
                "<structureObjectRule brexSeverityLevel=\"brsl01\">");
        SampleFiles.write(folder, BREX_BIKE, brex);
        SampleFiles.copy(folder, BREX_PARENT, DM_ERR_1);

        Report report = service.control(folder);

        assertThat(report.violations()).singleElement()
                .extracting(Violation::severity).isEqualTo("brsl01");
    }

    @Test
    void control_fichiersEnMinusculesDansDesSousDossiers_ilsSontTrouvesEtLeCheminEstRelatif(@TempDir Path folder)
            throws IOException {
        Path brexDir = Files.createDirectory(folder.resolve("brex"));
        Path dmDir = Files.createDirectory(folder.resolve("dm"));
        SampleFiles.write(brexDir, BREX_BIKE.replace(".XML", ".xml"), SampleFiles.read(BREX_BIKE));
        SampleFiles.write(brexDir, BREX_PARENT.replace(".XML", ".xml"), SampleFiles.read(BREX_PARENT));
        SampleFiles.write(dmDir, DM_ERR_1.replace(".XML", ".xml"), SampleFiles.read(DM_ERR_1));

        Report report = service.control(folder);

        assertThat(report.violations()).singleElement()
                .extracting(Violation::file).isEqualTo("dm/" + DM_ERR_1.replace(".XML", ".xml"));
    }

    @Test
    void control_deuxBrexDeLanguesDifferentes_celuiDeLaLangueDuDmEstApplique(@TempDir Path folder)
            throws IOException {
        SampleFiles.copy(folder, BREX_BIKE, BREX_PARENT, DM_CONFORME);
        // Le BREX allemand trie avant l'anglais et refuserait S1000DBIKE : il ne doit pas être choisi.
        String brexDe = SampleFiles.read(BREX_BIKE)
                .replace("countryIsoCode=\"US\" languageIsoCode=\"en\"", "countryIsoCode=\"DE\" languageIsoCode=\"de\"")
                .replace("valueAllowed=\"S1000DBIKE\"", "valueAllowed=\"S1000DBIKE-RETIRE\"");
        SampleFiles.write(folder, "DMC-S1000DBIKE-AAA-D00-00-00-00AA-022A-D_011-00_DE-DE.XML", brexDe);

        Report report = service.control(folder);

        assertThat(report.violations()).isEmpty();
    }

    @Test
    void control_deuxExecutionsSurLeMemeDossier_rapportsIdentiques() {
        Report premier = service.control(SAMPLES);
        Report second = service.control(SAMPLES);

        assertThat(second).isEqualTo(premier);
        List<String> fichiers = premier.violations().stream().map(Violation::file).toList();
        assertThat(fichiers).isSorted();
    }
}
