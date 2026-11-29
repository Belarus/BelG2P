package org.alex73.fanetyka.impl;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.alex73.fanetyka.impl.Huk.BAZAVY_HUK;
import org.junit.jupiter.api.Test;

public class ProcessCrossRunnerTest {

    @Test
    void handlesBitmaskBoundaries() {
        Huk h = new Huk("з", BAZAVY_HUK.з);
        Huk next = new Huk("п", BAZAVY_HUK.п, Huk.MIAKKASC_PAZNACANAJA, 0);

        h.padzielPasla = Huk.PADZIEL_SLOVY | Huk.PADZIEL_PRYNAZOUNIK;
        assertTrue(ProcessCrossRunner.miazaUsiaredzinieSlova(h, next, null, null));
        assertFalse(ProcessCrossRunner.miazaSlou(h, next, null, null));

        h.padzielPasla = Huk.PADZIEL_PRYSTAUKA | Huk.PADZIEL_APOSTRAF;
        assertTrue(ProcessCrossRunner.miazaUsiaredzinieSlova(h, next, null, null));
        assertFalse(ProcessCrossRunner.miazaSlou(h, next, null, null));

        h.padzielPasla = Huk.PADZIEL_SLOVY;
        assertFalse(ProcessCrossRunner.miazaUsiaredzinieSlova(h, next, null, null));
        assertTrue(ProcessCrossRunner.miazaSlou(h, next, null, null));
    }
}
