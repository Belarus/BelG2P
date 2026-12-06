package org.alex73.fanetyka.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.alex73.fanetyka.Constants;
import org.alex73.fanetyka.impl.str.ToStringIPA;
import org.junit.jupiter.api.Test;

public class Fanetyka3Test {

    @Test
    void prepositionBoundaryAllowsCrossWordAssimilation() throws Exception {
        FanetykaConfig config = new FanetykaConfig();

        // Прыназоўнік "з" з мяжой PADZIEL_SLOVY | PADZIEL_PRYNAZOUNIK
        Fanetyka3 fPrep = new Fanetyka3(config);
        fPrep.calcFanetyka(List.of("з", "пяці" + Constants.NACISK));
        assertEquals("s̱ʲ pʲaˈt͟͡sʲi", fPrep.toString(new ToStringIPA()));

        // Звычайная мяжа слова
        Fanetyka3 fWord = new Fanetyka3(config);
        fWord.calcFanetyka(List.of("ле" + Constants.NACISK + "с", "пяці" + Constants.NACISK));
        assertEquals("ˈlʲɛs̪ pʲaˈt͟͡sʲi", fWord.toString(new ToStringIPA()));

        // Націск на мяжы каранёў
        Fanetyka3 f3 = new Fanetyka3(config);
        f3.calcFanetyka(List.of("фольксшту" + Constants.NACISK + "рмаўскі"));
        assertEquals("fɔlʲkˈʂːt̪urmaws̪kʲi", f3.toString(new ToStringIPA()));
    }

    @Test
    void jakannieChecksLastVowelInHuki() throws Exception {
        FanetykaConfig config = new FanetykaConfig();

        Fanetyka3 f1 = new Fanetyka3(config);
        f1.calcFanetyka(List.of("не", "я" + Constants.NACISK));
        assertEquals("nʲa ˈja", f1.toString(new ToStringIPA()));

        Fanetyka3 f2 = new Fanetyka3(config);
        f2.calcFanetyka(List.of("без", "дна" + Constants.NACISK));
        assertEquals("bʲaz̪ ˈd̪n̪a", f2.toString(new ToStringIPA()));
    }

    @Test
    void preservesExplosiveGWhenNotInFanietyka() throws Exception {
        FanetykaConfig config = new FanetykaConfig();

        Fanetyka3 fMiddle = new Fanetyka3(config);
        fMiddle.calcFanetyka(List.of("аґрэ" + Constants.NACISK + "ст"));
        assertEquals("aˈgrɛs̪t̪", fMiddle.toString(new ToStringIPA()));

        Fanetyka3 fStart = new Fanetyka3(config);
        fStart.calcFanetyka(List.of("ґа" + Constants.NACISK + "нак"));
        assertEquals("ˈgan̪ak", fStart.toString(new ToStringIPA()));
    }
}
