package fr.schiaf.s1000d.brex.service;

import static org.assertj.core.api.Assertions.assertThat;

import fr.schiaf.s1000d.brex.SampleFiles;
import fr.schiaf.s1000d.brex.report.Report;
import fr.schiaf.s1000d.brex.report.Report.Violation;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/**
 * Application des {@code contextRules} du BREX selon le schéma déclaré par chaque Data Module.
 * <p>
 * Chaque scénario est un dossier de {@code src/test/resources/contextrules} contrôlé tel quel : un BREX SCHIAF (022)
 * et des DM de l'entreprise E0001, soit un IPD (941, {@code ipd.xsd}) soit un descriptif (040, {@code descript.xsd}).
 * Le BREX est lui-même un DM contrôlé (schéma {@code brex.xsd}), d'où un {@code dmChecked} qui l'inclut.
 */
class ControlServiceContextRulesTest {

    private static final Path SCENARIOS = Path.of("src", "test", "resources", "contextrules");

    private static final String BREX_DMC = "DMC-SCHIAF-D-00-00-00-00A-022A-D";
    private static final String DM_DESCRIPTIF_FILE = "DMC-SCHIAF-A-00-00-00-00A-040A-D_001-00_EN-US.XML";
    private static final String DM_DESCRIPTIF_DMC = "DMC-SCHIAF-A-00-00-00-00A-040A-D";
    private static final String DM_IPD_DMC = "DMC-SCHIAF-A-00-00-00-00A-941A-D";
    private static final String RULE_SDC_IPD = "ORG-E0001-SDC-001_003";

    private final ControlService service = SampleFiles.controlService();

    @Test
    void control_dmIpdAvecSystemDiffCodeNonZ_violationForbiddenObjectDeLaRegleIpd() {
        Report report = service.control(SCENARIOS.resolve("ipd-dm-ipd-non-conforme"));

        assertThat(report.errors()).isEmpty();
        assertThat(report.violations()).singleElement().satisfies(violation -> {
            assertThat(violation.dmc()).isEqualTo(DM_IPD_DMC);
            assertThat(violation.brexDmc()).isEqualTo(BREX_DMC);
            assertThat(violation.rule().type()).isEqualTo("forbiddenObject");
            assertThat(violation.rule().id()).isEqualTo(RULE_SDC_IPD);
            assertThat(violation.nodeXPath()).endsWith("/dmIdent[1]/dmCode[1]");
        });
    }

    @Test
    void control_dmDescriptifMemeSystemDiffCodeQueDmIpd_regleIpdNonAppliqueeSilencieusement() {
        Report report = service.control(SCENARIOS.resolve("ipd-dm-descriptif"));

        assertThat(report.violations()).isEmpty();
        assertThat(report.errors()).isEmpty();
        // BREX + DM descriptif contrôlés : la règle hors contexte n'est ni une erreur ni une règle ignorée.
        assertThat(report.summary().dmChecked()).isEqualTo(2);
        assertThat(report.summary().rulesIgnored()).isZero();
        assertThat(report.summary().rulesIncomplete()).isZero();
    }

    @Test
    void control_blocSansRulesContext_regleAppliqueeAuxDmDeTousLesSchemas() {
        Report report = service.control(SCENARIOS.resolve("sans-contexte-dm-ipd-et-descriptif"));

        assertThat(report.violations()).extracting(Violation::dmc)
                .containsExactly(DM_DESCRIPTIF_DMC, DM_IPD_DMC);
    }

    @Test
    void control_dmSansSchemaLocation_erreurDmSchemaMissingEtAutresDmQuandMemeControles() {
        Report report = service.control(SCENARIOS.resolve("dm-sans-schema-et-dm-ipd"));

        assertThat(report.errors()).singleElement().satisfies(error -> {
            assertThat(error.code()).isEqualTo("DM_SCHEMA_MISSING");
            assertThat(error.dmc()).isEqualTo(DM_DESCRIPTIF_DMC);
            assertThat(error.file()).isEqualTo(DM_DESCRIPTIF_FILE);
        });
        assertThat(report.violations()).extracting(Violation::dmc).containsExactly(DM_IPD_DMC);
        // BREX + DM ipd : le DM sans schéma n'est pas compté comme contrôlé.
        assertThat(report.summary().dmChecked()).isEqualTo(2);
        assertThat(report.summary().errors()).isEqualTo(1);
    }

    @Test
    void control_schemaLocationVide_erreurDmSchemaMissing() {
        Report report = service.control(SCENARIOS.resolve("dm-schema-vide"));

        assertThat(report.errors()).singleElement().satisfies(error -> {
            assertThat(error.code()).isEqualTo("DM_SCHEMA_MISSING");
            assertThat(error.dmc()).isEqualTo(DM_IPD_DMC);
        });
        assertThat(report.violations()).isEmpty();
    }

    @Test
    void control_dmSansSchemaEtBrexSansContexte_dmNonControleMalgreLaRegleUniverselle() {
        Report report = service.control(SCENARIOS.resolve("sans-contexte-dm-sans-schema"));

        assertThat(report.errors()).extracting(Report.ReportError::code).containsExactly("DM_SCHEMA_MISSING");
        assertThat(report.violations()).isEmpty();
        assertThat(report.summary().dmChecked()).isEqualTo(1);
    }

    @Test
    void control_rulesContextAvecAutreUrlMaisMemeNomXsd_regleAppliquee() {
        Report report = service.control(SCENARIOS.resolve("url-interne"));

        assertThat(report.violations()).extracting(violation -> violation.rule().id())
                .containsExactly(RULE_SDC_IPD);
    }

    @Test
    void control_nomXsdAvecCasseDifferente_regleNonAppliquee() {
        Report report = service.control(SCENARIOS.resolve("casse-differente"));

        assertThat(report.violations()).isEmpty();
        assertThat(report.errors()).isEmpty();
    }

    @Test
    void control_blocsDeSchemasDifferents_seulLeBlocDuSchemaDuDmEstApplique() {
        Report report = service.control(SCENARIOS.resolve("prd-puis-ipd"));

        assertThat(report.violations()).extracting(violation -> violation.rule().id())
                .containsExactly(RULE_SDC_IPD);
    }

    @Test
    void control_blocSansContextePuisBlocIpd_violationsDansLOrdreDesReglesDuBrex() {
        Report report = service.control(SCENARIOS.resolve("sans-contexte-puis-ipd"));

        assertThat(report.violations()).extracting(violation -> violation.rule().id())
                .containsExactly("ORG-E0001-GEN-001", RULE_SDC_IPD);
    }

    @Test
    void control_dmIpdAvecSystemDiffCodeZ_aucuneViolationDeLaRegleIpd() {
        Report report = service.control(SCENARIOS.resolve("ipd-dm-ipd-conforme"));

        assertThat(report.violations()).isEmpty();
        assertThat(report.errors()).isEmpty();
    }
}
