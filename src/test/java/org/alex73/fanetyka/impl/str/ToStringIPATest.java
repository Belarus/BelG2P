package org.alex73.fanetyka.impl.str;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.alex73.fanetyka.impl.Huk;
import org.alex73.fanetyka.impl.str.ToStringIPA.HukChars;
import org.junit.jupiter.api.Test;

public class ToStringIPATest {
    @Test
    void letters() {
        Huk h1 = new Huk("", Huk.BAZAVY_HUK.б);
        Huk h2 = new Huk("", Huk.BAZAVY_HUK.в);
        Huk h3 = new Huk("", Huk.BAZAVY_HUK.г);
        Huk h4 = new Huk("", Huk.BAZAVY_HUK.а);
        Huk h5 = new Huk("", Huk.BAZAVY_HUK.б);
        assertEquals("bʋɣab", new ToStringIPA().toString(List.of(h1, h2, h3, h4, h5)));
    }

    @Test
    void doubleNoSpace() {
        Huk h1 = new Huk("", Huk.BAZAVY_HUK.б);
        Huk h2 = new Huk("", Huk.BAZAVY_HUK.б);
        assertEquals("bː", new ToStringIPA().toString(List.of(h1, h2)));
    }

    @Test
    void unknownStressPatternIsCollectedUpToLimit() {
        Map<String, Set<String>> previousUnknownStresses = ToStringIPA.UNKNOWN_IPA_STRESSES;
        int previousMaxCount = ToStringIPA.MAX_UNKNOWN_IPA_STRESS_COUNT;
        try {
            ToStringIPA.UNKNOWN_IPA_STRESSES = new HashMap<>();
            ToStringIPA.MAX_UNKNOWN_IPA_STRESS_COUNT = 2;

            Huk h1 = stressed(Huk.BAZAVY_HUK.б);
            Huk h2 = stressed(Huk.BAZAVY_HUK.в);
            Huk h3 = stressed(Huk.BAZAVY_HUK.г);
            ToStringIPA ipa = new ToStringIPA();

            assertEquals("ˈb", ipa.toString(List.of(h1)));
            assertEquals("ˈʋ", ipa.toString(List.of(h2)));
            assertEquals("ˈɣ", ipa.toString(List.of(h3)));
            assertEquals(Set.of(h1.toString(), h3.toString()), ToStringIPA.UNKNOWN_IPA_STRESSES.get("Z"));
        } finally {
            ToStringIPA.UNKNOWN_IPA_STRESSES = previousUnknownStresses;
            ToStringIPA.MAX_UNKNOWN_IPA_STRESS_COUNT = previousMaxCount;
        }
    }

    @Test
    void unknownStressPatternCollectsTheWholeInput() {
        Map<String, Set<String>> previousUnknownStresses = ToStringIPA.UNKNOWN_IPA_STRESSES;
        try {
            ToStringIPA.UNKNOWN_IPA_STRESSES = new HashMap<>();
            Huk unstressed = new Huk("", Huk.BAZAVY_HUK.а);
            Huk stressed = stressed(Huk.BAZAVY_HUK.б);

            assertEquals("ˈab", new ToStringIPA().toString(List.of(unstressed, stressed)));
            assertEquals(Set.of(unstressed + " " + stressed), ToStringIPA.UNKNOWN_IPA_STRESSES.get("HZ"));
        } finally {
            ToStringIPA.UNKNOWN_IPA_STRESSES = previousUnknownStresses;
        }
    }

    @Test
    void unknownStressInFirstSyllableFallsBackToWordStart() {
        Map<String, Set<String>> previousUnknownStresses = ToStringIPA.UNKNOWN_IPA_STRESSES;
        try {
            ToStringIPA.UNKNOWN_IPA_STRESSES = new HashMap<>();
            Huk h1 = new Huk("", Huk.BAZAVY_HUK.б);
            Huk h2 = new Huk("", Huk.BAZAVY_HUK.л);
            Huk h3 = new Huk("", Huk.BAZAVY_HUK.г);
            Huk h4 = new Huk("", Huk.BAZAVY_HUK.ж);
            Huk h5 = stressed(Huk.BAZAVY_HUK.а);

            assertEquals("ˈbɫɣʐa", new ToStringIPA().toString(List.of(h1, h2, h3, h4, h5)));
            assertEquals(1, ToStringIPA.UNKNOWN_IPA_STRESSES.get("ZSZZH").size());
        } finally {
            ToStringIPA.UNKNOWN_IPA_STRESSES = previousUnknownStresses;
        }
    }

    private Huk stressed(Huk.BAZAVY_HUK sound) {
        Huk huk = new Huk("", sound);
        huk.stress = true;
        return huk;
    }

    @Test
    void doubleAroundSpace() {
        Huk h1 = new Huk("", Huk.BAZAVY_HUK.б);
        h1.padzielPasla = Huk.PADZIEL_SLOVY;
        Huk h2 = new Huk("", Huk.BAZAVY_HUK.б);
        assertEquals("bː", new ToStringIPA().toString(List.of(h1, h2)));
    }

    @Test
    void syllBordersFromStartText() {
        ToStringIPA c = new ToStringIPA();
        List<HukChars> hs = new ArrayList<>();
        hs.add(c.new HukChars(new Huk("", Huk.BAZAVY_HUK.з)));
        hs.add(c.new HukChars(new Huk("", Huk.BAZAVY_HUK.з)));
        hs.add(c.new HukChars(new Huk("", Huk.BAZAVY_HUK.а)));
        assertEquals(0, c.getPatternStart(hs, hs.size() - 1));
    }

    @Test
    void syllBordersFromStartWord() {
        ToStringIPA c = new ToStringIPA();
        List<HukChars> hs = new ArrayList<>();
        hs.add(c.new HukChars(new Huk("", Huk.BAZAVY_HUK.а, 0, Huk.PADZIEL_SLOVY)));
        hs.add(c.new HukChars(new Huk("", Huk.BAZAVY_HUK.к)));
        hs.add(c.new HukChars(new Huk("", Huk.BAZAVY_HUK.з)));
        hs.add(c.new HukChars(new Huk("", Huk.BAZAVY_HUK.а)));
        assertEquals(1, c.getPatternStart(hs, hs.size() - 1));
    }

    @Test
    void syllBordersFromBorder() {
        ToStringIPA c = new ToStringIPA();
        List<HukChars> hs = new ArrayList<>();
        hs.add(c.new HukChars(new Huk("", Huk.BAZAVY_HUK.а, 0, Huk.PADZIEL_SLOVY)));
        hs.add(c.new HukChars(new Huk("", Huk.BAZAVY_HUK.к)));
        hs.add(c.new HukChars(new Huk("", Huk.BAZAVY_HUK.з)));
        hs.add(c.new HukChars(new Huk("", Huk.BAZAVY_HUK.а)));
        assertEquals(1, c.getPatternStart(hs, hs.size() - 1));
    }

    @Test
    void syllBordersFromBorderNoHal() {
        ToStringIPA c = new ToStringIPA();
        List<HukChars> hs = new ArrayList<>();
        hs.add(c.new HukChars(new Huk("", Huk.BAZAVY_HUK.а, 0, Huk.PADZIEL_SLOVY)));
        hs.add(c.new HukChars(new Huk("", Huk.BAZAVY_HUK.к, 0, Huk.PADZIEL_PRYSTAUKA)));
        hs.add(c.new HukChars(new Huk("", Huk.BAZAVY_HUK.з)));
        hs.add(c.new HukChars(new Huk("", Huk.BAZAVY_HUK.а)));
        assertEquals(1, c.getPatternStart(hs, hs.size() - 1));
    }

    @Test
    void syllBordersFromBorderRoots() {
        ToStringIPA c = new ToStringIPA();
        List<HukChars> hs = new ArrayList<>();
        hs.add(c.new HukChars(new Huk("", Huk.BAZAVY_HUK.к)));
        hs.add(c.new HukChars(new Huk("", Huk.BAZAVY_HUK.к, 0, Huk.PADZIEL_KARANI)));
        hs.add(c.new HukChars(new Huk("", Huk.BAZAVY_HUK.з)));
        hs.add(c.new HukChars(new Huk("", Huk.BAZAVY_HUK.а)));
        assertEquals(2, c.getPatternStart(hs, hs.size() - 1));
    }

    @Test
    void syllBordersFromBorderPryn() {
        ToStringIPA c = new ToStringIPA();
        List<HukChars> hs = new ArrayList<>();
        hs.add(c.new HukChars(new Huk("", Huk.BAZAVY_HUK.з, 0, Huk.PADZIEL_PRYNAZOUNIK)));
        hs.add(c.new HukChars(new Huk("", Huk.BAZAVY_HUK.з)));
        hs.add(c.new HukChars(new Huk("", Huk.BAZAVY_HUK.а)));
        assertEquals(1, c.getPatternStart(hs, hs.size() - 1));
    }

    @Test
    void syllBordersFromHal() {
        ToStringIPA c = new ToStringIPA();
        List<HukChars> hs = new ArrayList<>();
        hs.add(c.new HukChars(new Huk("", Huk.BAZAVY_HUK.к)));
        hs.add(c.new HukChars(new Huk("", Huk.BAZAVY_HUK.а)));
        hs.add(c.new HukChars(new Huk("", Huk.BAZAVY_HUK.з)));
        hs.add(c.new HukChars(new Huk("", Huk.BAZAVY_HUK.а)));
        assertEquals(1, c.getPatternStart(hs, hs.size() - 1));
    }

    @Test
    void stressPatternFromSounds() {
        ToStringIPA c = new ToStringIPA();
        List<HukChars> hs = parseHukChars(c, "ɔbmra");
        assertEquals("ZSJ", c.getStressPattern(hs, 1, 3));
        assertEquals("HZSJH", c.getStressPattern(hs, 0, 4));
    }

    @Test
    void stressPosForWord1() {
        ToStringIPA c = new ToStringIPA();
        List<HukChars> hs = parseHukChars(c, "s̱ʲaˈs̪t̪ra");
        assertEquals("ZHZZJH", c.getStressPattern(hs, 0, 5));
        assertEquals(0, c.getStressPosByPattern("ZH"));
        assertEquals(1, c.getStressPosByPattern("HZZJH"));
        assertEquals("s̱ʲaˈs̪t̪ra", c.toString(IPAReader.parseIpa("s̱ʲaˈs̪t̪ra")));
    }

    @Test
    void stressPosForWord2() {
        ToStringIPA c = new ToStringIPA();
        List<HukChars> hs = parseHukChars(c, "ˈws̱ʲix");
        assertEquals("JZHZ", c.getStressPattern(hs, 0, 3));
        assertEquals(0, c.getUnknownStressPos(hs, 2));
        assertEquals("ˈws̱ʲix", c.toString(IPAReader.parseIpa("ˈws̱ʲix")));
    }

    @Test
    void stressPosByPattern() {
        ToStringIPA c = new ToStringIPA();
        assertEquals(0, c.getStressPosByPattern("ZH"));
        assertEquals(1, c.getStressPosByPattern("HZH"));
        assertEquals(2, c.getStressPosByPattern("HJZZH"));
        assertNull(c.getStressPosByPattern("ZSZZH"));
    }

    @Test
    void unknownStressPosAtStart() {
        ToStringIPA c = new ToStringIPA();
        List<HukChars> hs = parseHukChars(c, "bɫa");
        assertEquals(0, c.getUnknownStressPos(hs, hs.size() - 1));
    }

    @Test
    void unknownStressPosAfterVowel() {
        ToStringIPA c = new ToStringIPA();
        List<HukChars> hs = parseHukChars(c, "abɫa");
        assertEquals(2, c.getUnknownStressPos(hs, hs.size() - 1));
    }

    @Test
    void unknownStressPosAfterSpaceConsonant() {
        ToStringIPA c = new ToStringIPA();
        List<HukChars> hs = parseHukChars(c, "k ba");
        assertEquals(1, c.getUnknownStressPos(hs, hs.size() - 1));
    }

    private List<HukChars> parseHukChars(ToStringIPA c, String ipa) {
        return IPAReader.parseIpa(ipa).stream().map(h -> c.new HukChars(h)).toList();
    }
}
