package org.alex73.fanetyka.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;

import org.alex73.fanetyka.impl.Huk.BAZAVY_HUK;
import org.junit.jupiter.api.Test;

public class ProcessContextTest {

    @Test
    void vydalicPieradPreservesBoundaryFlag() {
        ProcessContext ctx = new ProcessContext();
        Huk h0 = new Huk("а", BAZAVY_HUK.а);
        Huk h1 = new Huk("т", BAZAVY_HUK.т, 0, Huk.PADZIEL_PRYSTAUKA);
        Huk h2 = new Huk("с", BAZAVY_HUK.с);
        ctx.huki = new ArrayList<>(List.of(h0, h1, h2));
        ctx.currentPosition = 0;

        ctx.vydalicPierad(2);

        assertEquals(2, ctx.huki.size());
        assertEquals(Huk.PADZIEL_PRYSTAUKA, ctx.huki.get(0).padzielPasla);
        assertEquals("тс", ctx.huki.get(1).zychodnyjaLitary);
    }

    @Test
    void vydalicPieradAtStartDoesNotFail() {
        // Выдаленне першага гуку (pos == 1) не мусіць падаць
        ProcessContext ctxStart = new ProcessContext();
        ctxStart.huki = new ArrayList<>(List.of(new Huk("т", BAZAVY_HUK.т), new Huk("с", BAZAVY_HUK.с)));
        ctxStart.currentPosition = 0;

        ctxStart.vydalicPierad(1);

        assertEquals(1, ctxStart.huki.size());
    }
}
