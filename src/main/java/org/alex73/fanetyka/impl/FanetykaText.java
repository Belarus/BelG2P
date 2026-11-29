package org.alex73.fanetyka.impl;

import java.util.ArrayList;
import java.util.List;

import org.alex73.fanetyka.Constants;
import org.alex73.fanetyka.impl.str.ToStringIPA;
import org.alex73.fanetyka.impl.str.ToStringIPA2TTS;
import org.alex73.fanetyka.impl.str.ToStringSkolny;

/**
 * Абгортка для фанетычнага пераўтварэння адвольнага тэксту са знакамі прыпынку і прагаламі.
 * <p>
 * Разбівае тэкст на бесперапынныя групы слоў паміж знакамі прыпынку і перадае кожную групу
 * ў {@link Fanetyka3}, каб улічваць міжслоўныя фанетычныя з'явы (напрыклад, асіміляцыю і яканне).
 */
public class FanetykaText {
    /**
     * Агульная патокабяспечная канфігурацыя, каб не перачытваць TSV-табліцы на кожны тэкст.
     */
    private static final FanetykaConfig DEFAULT_CONFIG;

    static {
        try {
            DEFAULT_CONFIG = new FanetykaConfig();
        } catch (Exception ex) {
            throw new ExceptionInInitializerError(ex);
        }
    }

    /** Выніковая транскрыпцыя ў стандарце IPA. */
    public String ipa = "";
    /** Выніковая транскрыпцыя ў школьнай натацыі. */
    public String skola = "";
    /** Выніковая транскрыпцыя ў фармаце IPA для сінтэзу маўлення (TTS). */
    public String ipa2tts = "";
    /** Спіс HTML-тлумачэнняў фанетычных змен для кожнай апрацаванай групы слоў. */
    public List<String> why = new ArrayList<>();

    /**
     * Выконвае разбор і фанетычную канвертацыю ўсяго перададзенага тэксту.
     */
    public FanetykaText(String text) throws Exception {
        // Сціскаем некалькі прагалаў запар да аднаго, каб далей не сачыць за паўторнымі прагаламі
        text = text.replaceAll(" +", " ");

        // Літары бягучага слова, якое яшчэ збіраецца
        String word = "";
        // Спіс слоў бягучай сінтагмы (паміж знакамі прыпынку) для сумеснага разліку міжслоўнай фанетыкі
        List<String> words = new ArrayList<>();

        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            boolean letter = isLetter(c);
            if (c == '-') {
                // Злучок лічым часткай слова толькі тады, калі з абодвух бакоў ад яго стаяць не-злучковыя сімвалы слова
                letter = i > 0 && isLetter(text.charAt(i - 1)) && text.charAt(i - 1) != '-'
                        && i + 1 < text.length() && isLetter(text.charAt(i + 1)) && text.charAt(i + 1) != '-';
            }
            if (letter) {
                // Працягваем назапашваць літары бягучага слова
                word += c;
            } else {
                if (!word.isEmpty()) {
                    // Слова скончылася: дадаем яго ў спіс сінтагмы
                    words.add(word);
                    word = "";
                }
                if (c == ' ') {
                    // Калі слоў у сінтагме яшчэ няма (пачатак тэксту ці пасля пунктуацыі), дадаем прагал адразу;
                    // паміж словамі адной сінтагмы прагал дадасць ToString*, а перад пунктуацыяй яго адновіць галіна ніжэй
                    if (words.isEmpty()) {
                        appendChar(c);
                    }
                } else {
                    // Знак прыпынку спыняе міжслоўны кантэкст: спачатку канвертуем назапашаныя словы,
                    // потым вяртаем прагал, калі ён быў непасрэдна перад знакам (напрыклад, "лё ."), і сам знак
                    flushWords(words);
                    if (i > 0 && text.charAt(i - 1) == ' ' && !ipa.endsWith(" ")) {
                        appendChar(' ');
                    }
                    appendChar(c);
                }
            }
        }
        // Пасля канца радка дадаем апошняе незавершанае слова і канвертуем рэшту сінтагмы
        if (!word.isEmpty()) {
            words.add(word);
        }
        flushWords(words);
        // Калі тэкст заканчваўся прагалам пасля слова, дадаем гэты хваставы прагал
        if (text.endsWith(" ") && !ipa.endsWith(" ")) {
            appendChar(' ');
        }
    }

    /**
     * Канвертуе назапашаны спіс слоў адной сінтагмы праз {@link Fanetyka3} і дапісвае вынік.
     */
    private void flushWords(List<String> words) throws Exception {
        if (words.isEmpty()) {
            return;
        }
        Fanetyka3 f = new Fanetyka3(DEFAULT_CONFIG);
        f.calcFanetyka(new ArrayList<>(words));
        words.clear();
        ipa += f.toString(new ToStringIPA());
        skola += f.toString(new ToStringSkolny());
        ipa2tts += f.toString(new ToStringIPA2TTS());
        why.add(f.logPhenomenon.dump());
    }

    private void appendChar(char c) {
        ipa += c;
        skola += c;
        ipa2tts += c;
    }

    /**
     * Правярае, ці можа сімвал уваходзіць у склад слова (беларускія літары, злучок,
     * знак падзелу каранёў '|', апострафы і знак націску).
     */
    boolean isLetter(char c) {
        c = Character.toLowerCase(c);
        return ("ёйцукенгшўзх'фывапролджэячсмітьбюґ|-" + Constants.APOSTRAF + Constants.NACISK).indexOf(c) >= 0;
    }

    public static void main(String[] a) throws Exception {
        String text = "лё кі.";// new String(System.in.readAllBytes());
        FanetykaText t = new FanetykaText(text);
        System.out.println(t.skola);
    }
}
