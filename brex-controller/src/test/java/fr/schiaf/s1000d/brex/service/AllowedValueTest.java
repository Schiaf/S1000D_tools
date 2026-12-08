package fr.schiaf.s1000d.brex.service;

import static org.assertj.core.api.Assertions.assertThat;

import fr.schiaf.s1000d.brex.service.BrexRules.AllowedValue;
import org.junit.jupiter.api.Test;

class AllowedValueTest {

    @Test
    void accepts_codeSystemeDansLaPlageAlphanumerique_vrai() {
        assertThat(new AllowedValue("range", "D00~D09").accepts("D05")).isTrue();
    }

    @Test
    void accepts_codeSystemeHorsDeLaPlageAlphanumerique_faux() {
        assertThat(new AllowedValue("range", "D00~D09").accepts("D10")).isFalse();
    }

    @Test
    void accepts_plageNumeriqueSurDeuxChiffresEtValeurSurUnChiffre_vraiCarCeSontDesNombres() {
        AllowedValue range = new AllowedValue("range", "00~99");

        assertThat(range.accepts("5")).isTrue();
        assertThat(range.accepts("05")).isTrue();
        assertThat(range.accepts("100")).isFalse();
    }

    @Test
    void accepts_plageNumeriqueAuxBornesDeLongueursDifferentes_accepteLesValeursDeLaPlage() {
        AllowedValue range = new AllowedValue("range", "1~12");

        assertThat(range.accepts("10")).isTrue();
        assertThat(range.accepts("12")).isTrue();
        assertThat(range.accepts("13")).isFalse();
    }

    @Test
    void accepts_plageAlphanumeriqueAuxBornesDeLongueursDifferentes_accepteToutEntreLesBornesLongueurIncluse() {
        AllowedValue range = new AllowedValue("range", "A~ZZ");

        assertThat(range.accepts("B")).isTrue();
        assertThat(range.accepts("AA")).isTrue();
        assertThat(range.accepts("ZZ")).isTrue();
        assertThat(range.accepts("AAA")).isFalse();
    }

    @Test
    void accepts_plageNumeriqueAvecValeurNonNumerique_faux() {
        assertThat(new AllowedValue("range", "00~99").accepts("AA")).isFalse();
    }

    @Test
    void accepts_valeurUniqueDeLaListeFermee_vraiSeulementPourLaValeurExacte() {
        AllowedValue single = new AllowedValue("single", "S1000DBIKE");

        assertThat(single.accepts("S1000DBIKE")).isTrue();
        assertThat(single.accepts("ERR")).isFalse();
    }
}
