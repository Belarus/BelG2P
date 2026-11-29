package org.alex73.fanetyka.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

public class FanetykaTextTest {

    @Test
    void handlesTrailingPunctuation() throws Exception {
        FanetykaText trailingPunct = new FanetykaText("кі.");
        assertEquals("kʲi.", trailingPunct.ipa);
        assertEquals(1, trailingPunct.why.size());
    }

    @Test
    void handlesDoubleSpace() throws Exception {
        FanetykaText doubleSpace = new FanetykaText("лё  кі");
        assertEquals("lʲɔ kʲi", doubleSpace.ipa);
    }

    @Test
    void handlesDoubleSpaceAfterComma() throws Exception {
        FanetykaText doubleSpaceAfterComma = new FanetykaText("лё,  кі");
        assertEquals("lʲɔ, kʲi", doubleSpaceAfterComma.ipa);
    }

    @Test
    void handlesSpaceBeforePunctuation() throws Exception {
        FanetykaText spaceBeforePunct = new FanetykaText("лё  .");
        assertEquals("lʲɔ .", spaceBeforePunct.ipa);
    }

    @Test
    void handlesLeadingAndTrailingSpaces() throws Exception {
        FanetykaText leadingAndTrailingSpaces = new FanetykaText("  лё  ");
        assertEquals(" lʲɔ ", leadingAndTrailingSpaces.ipa);
    }

    @Test
    void handlesDashes() throws Exception {
        FanetykaText dashes = new FanetykaText("- лё -");
        assertEquals("- lʲɔ -", dashes.ipa);
    }

    @Test
    void handlesHyphenatedWord() throws Exception {
        FanetykaText hyphenated = new FanetykaText("па-беларуску");
        assertEquals("pabʲɛɫarus̪ku", hyphenated.ipa);
    }
}
