package org.alex73.fanetyka.impl.str;

import org.alex73.fanetyka.impl.Huk;

import java.util.Map;

/**
 * Канвертавання гукаў у String для IPA, але з спрошчаным пазначэннем націскаў(проста над літарай).
 * Патрэбна для перадачы ў BelVoice, бо там трэба аднаўляць гукі, а націскі перад складам гэтаму моцна замінаюць.
 */
public class ToStringSimpleStressIPA extends ToStringBase {
    public static final char STRESS_CHAR = '\u0301'; // combining acute accent
    public static final Map<Huk.POUNY_HUK, String> IPA_MAP = ToStringBase.loadOutputMap("out_ipa.txt");


    @Override
    public String huk2str(Huk h) {
        return IPA_MAP.get(h.pouny());
    }

    @Override
    protected char getStressCharBefore() {
        return 0;
    }

    @Override
    protected char getStressCharAfter() {
        return STRESS_CHAR;
    }

    @Override
    protected char getPadvojenyChar() {
        return 'ː';
    }

}
