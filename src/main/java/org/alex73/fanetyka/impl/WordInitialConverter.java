package org.alex73.fanetyka.impl;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.alex73.fanetyka.Constants;
import org.alex73.fanetyka.impl.Huk.BAZAVY_HUK;
import org.alex73.fanetyka.impl.str.IPAReader;
import org.alex73.fanetyka.impl.str.ToStringIPA;
import org.alex73.fanetyka.utils.ReadResource;
import org.alex73.grammardb.StressUtils;

/**
 * Гэты клас адказвае за нармалізацыю слова і выцягванне дадатковай інфармацыі
 * пра слова(націскі, межы) з граматычнай базы.
 */
public class WordInitialConverter {
    private final ILogging logger;
    public String word;
    private final WordInitialConverter nextWord;
    private boolean appendToNextWord;
    protected List<Huk> huki;
    protected float debugPartBegin = 0, debugPartEnd = 0; // if debug, value will be from 0 to 1 - position in word
    private WordContext wordContext = new WordContext();

    public WordInitialConverter(String wordToProcess, WordInitialConverter nextWord, ILogging logger) {
        this.logger = logger;
        this.word = wordToProcess;
        this.nextWord = nextWord;
        wordContext.sourceWord = wordToProcess;

        debugSetup();
        fanetykaBazy();
        if (huki == null) { // фанетыка не ўзялася з базы
            String wlower = word.toLowerCase();
            if (wlower.equals("ў") || NIENACISKNYJA.contains(wlower)) {
                // Простыя ненаціскныя словы - не бяром націск і прыстаўкі з базы.
                if (logger != null) {
                    logger.logPrepare("Слова '" + word + "' - у спісе ненаціскных, не бяром націск і прыстаўкі з базы");
                }
            } else {
                // Звычайныя словы - глядзім базу.
                word = zBazy(word);
            }
            checkNextWord();
            stvarajemBazavyjaHuki();
        }
    }

    /**
     * It stores debug positions.
     */
    private void debugSetup() {
        int debugBegin = -1, debugEnd = -1;
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < word.length(); i++) {
            char c = word.charAt(i);
            if (c == '(') {
                debugBegin = s.length();
            } else if (c == ')') {
                debugEnd = s.length();
            } else {
                s.append(c);
            }
        }
        word = s.toString();
        if (word.length() >= 0) {
            if (debugBegin < 0 && debugEnd >= 0) {
                debugBegin = 0;
            }
            if (debugBegin >= 0 && debugEnd < 0) {
                debugEnd = word.length();
            }
            if (debugBegin >= 0) {
                debugPartBegin = debugBegin * 1.0f / word.length();
            } else {
                debugPartBegin = 0;
            }
            if (debugEnd >= 0) {
                debugPartEnd = debugEnd * 1.0f / word.length();
            } else {
                debugPartEnd = 0;
            }
        }
    }

    public boolean applyDebug(float from, float to) {
        int debugBegin = Math.round(from * huki.size());
        int debugEnd = Math.round(to * huki.size());
        for (int i = debugBegin; i < debugEnd; i++) {
            huki.get(i).debug = true;
        }
        return debugEnd == huki.size();
    }

    private void checkNextWord() {
        if (nextWord != null) {
            String wl = StressUtils.unstress(word.toLowerCase());
            switch (wl) {
            case "не":
            case "без":
            case "праз":
            case "з":
                appendToNextWord = true;
                break;
            }
        }
    }

    /**
     * Канвэртуем літары ў базавыя гукі, ўлічваючы дж/дз як адзін гук і пазначаючы
     * мяккі знак як мяккасьць папярэдняга гуку.
     */
    void stvarajemBazavyjaHuki() {
        huki = new ArrayList<>();
        String wl = word.toLowerCase();
        Huk papiaredniHuk = null;
        for (int i = 0; i < wl.length(); i++) {
            char c = wl.charAt(i);
            Huk novyHuk = null;
            switch (c) {
            case 'а':
                novyHuk = new Huk("а", BAZAVY_HUK.а);
                break;
            case 'б':
                novyHuk = new Huk("б", BAZAVY_HUK.б);
                break;
            case 'в':
                novyHuk = new Huk("в", BAZAVY_HUK.в);
                break;
            case 'г':
                novyHuk = new Huk("г", BAZAVY_HUK.г);
                break;
            case 'ґ':
                novyHuk = new Huk("ґ", BAZAVY_HUK.ґ);
                break;
            case 'д':
                novyHuk = new Huk("д", BAZAVY_HUK.д);
                break;
            case 'е':
                novyHuk = new Huk("е", BAZAVY_HUK.э);
                novyHuk.miakki = Huk.MIAKKASC_PAZNACANAJA;
                break;
            case 'ё':
                novyHuk = new Huk("ё", BAZAVY_HUK.о);
                novyHuk.miakki = Huk.MIAKKASC_PAZNACANAJA;
                break;
            case 'ж':
                if (papiaredniHuk != null && "д".equals(papiaredniHuk.zychodnyjaLitary) && papiaredniHuk.padzielPasla == 0) {
                    // дж
                    papiaredniHuk.zychodnyjaLitary = "дж";
                    papiaredniHuk.bazavyHuk = BAZAVY_HUK.дж;
                } else {
                    novyHuk = new Huk("ж", BAZAVY_HUK.ж);
                }
                break;
            case 'з':
                if (papiaredniHuk != null && "д".equals(papiaredniHuk.zychodnyjaLitary) && papiaredniHuk.padzielPasla == 0) {
                    // дз
                    papiaredniHuk.zychodnyjaLitary = "дз";
                    papiaredniHuk.bazavyHuk = BAZAVY_HUK.дз;
                } else {
                    novyHuk = new Huk("з", BAZAVY_HUK.з);
                }
                break;
            case 'і':
                novyHuk = new Huk("і", BAZAVY_HUK.і);
                novyHuk.miakki = Huk.MIAKKASC_PAZNACANAJA;
                break;
            case 'й':
                novyHuk = new Huk("й", BAZAVY_HUK.j);
                novyHuk.miakki = Huk.MIAKKASC_PAZNACANAJA;
                break;
            case 'к':
                novyHuk = new Huk("к", BAZAVY_HUK.к);
                break;
            case 'л':
                novyHuk = new Huk("л", BAZAVY_HUK.л);
                break;
            case 'м':
                novyHuk = new Huk("м", BAZAVY_HUK.м);
                break;
            case 'н':
                novyHuk = new Huk("н", BAZAVY_HUK.н);
                break;
            case 'о':
                novyHuk = new Huk("о", BAZAVY_HUK.о);
                break;
            case 'п':
                novyHuk = new Huk("п", BAZAVY_HUK.п);
                break;
            case 'р':
                novyHuk = new Huk("р", BAZAVY_HUK.р);
                break;
            case 'с':
                novyHuk = new Huk("с", BAZAVY_HUK.с);
                break;
            case 'т':
                novyHuk = new Huk("т", BAZAVY_HUK.т);
                break;
            case 'у':
                novyHuk = new Huk("у", BAZAVY_HUK.у);
                break;
            case 'ў':
                novyHuk = new Huk("ў", BAZAVY_HUK.ў);
                break;
            case 'ф':
                novyHuk = new Huk("ф", BAZAVY_HUK.ф);
                break;
            case 'х':
                novyHuk = new Huk("х", BAZAVY_HUK.х);
                break;
            case 'ц':
                novyHuk = new Huk("ц", BAZAVY_HUK.ц);
                break;
            case 'ч':
                novyHuk = new Huk("ч", BAZAVY_HUK.ч);
                break;
            case 'ш':
                novyHuk = new Huk("ш", BAZAVY_HUK.ш);
                break;
            case 'ы':
                novyHuk = new Huk("ы", BAZAVY_HUK.ы);
                break;
            case 'ь':
                if (papiaredniHuk != null) {
                    papiaredniHuk.miakki = Huk.MIAKKASC_PAZNACANAJA;
                }
                break;
            case 'э':
                novyHuk = new Huk("э", BAZAVY_HUK.э);
                break;
            case 'ю':
                novyHuk = new Huk("ю", BAZAVY_HUK.у);
                novyHuk.miakki = Huk.MIAKKASC_PAZNACANAJA;
                break;
            case 'я':
                novyHuk = new Huk("я", BAZAVY_HUK.а);
                novyHuk.miakki = Huk.MIAKKASC_PAZNACANAJA;
                break;
            case Constants.APOSTRAF:
                if (papiaredniHuk != null) {
                    papiaredniHuk.padzielPasla |= Huk.PADZIEL_APOSTRAF;
                }
                break;
            case '/':
                // у базе так пазначаецца прыстаўка
                if (papiaredniHuk != null) {
                    papiaredniHuk.padzielPasla |= Huk.PADZIEL_PRYSTAUKA;
                }
                break;
            case '|':
                // у базе так пазначаецца мяжа ў двухкаранёвых словах
                if (papiaredniHuk != null) {
                    papiaredniHuk.padzielPasla |= Huk.PADZIEL_KARANI;
                }
                break;
            case '{':
            case '}':
                // Інтэрфікс - ніякіх падзелаў не робіцца, інтэрфікс у базе толькі на будучыню.
                break;
            case '-':
                // злучок
                if (papiaredniHuk != null) {
                    papiaredniHuk.padzielPasla |= Huk.PADZIEL_ZLUCOK;
                }
                break;
            case Constants.NACISK:
                if (papiaredniHuk == null || !Huk.halosnyja.contains(papiaredniHuk.bazavyHuk)
                        || (papiaredniHuk.padzielPasla & (Huk.PADZIEL_ZLUCOK | Huk.PADZIEL_SLOVY)) != 0) {
                    if (!Huk.SKIP_ERRORS) {
                        throw new RuntimeException("Няправільная пазнака націску - пасля " + papiaredniHuk);
                    }
                }
                papiaredniHuk.stress = true;
                break;
            default:
                if (!Huk.SKIP_ERRORS) {
                    throw new RuntimeException("Невядомая літара: " + c+" \\u" + Integer.toHexString(c));
                }
            }
            if (novyHuk != null) {
                novyHuk.wordContext = wordContext;
                huki.add(novyHuk);
                papiaredniHuk = novyHuk;
            }
        }
        if (!huki.isEmpty()) {
            huki.getLast().padzielPasla |= Huk.PADZIEL_SLOVY;
            if (nextWord != null) {
                if (appendToNextWord) {
                    huki.getLast().padzielPasla |= Huk.PADZIEL_PRYNAZOUNIK;
                }
            }
        }
        if (logger != null) {
            logger.logPrepare("Базавыя гукі з '" + wl + "': " + new ToStringIPA().toString(huki));
        }
    }

    /**
     * Калі ў базе прапісана адмысловая фанетыка для слова - выкарыстоўваем яе.
     */
    void fanetykaBazy() {
        String fan = FanetykaConfig.wordsInfo.getFanietyka(word);
        if (fan == null && (word.indexOf('ґ') >= 0 || word.indexOf('Ґ') >= 0)) {
            // калі ў слове ёсць 'ґ' - шукаем фанетыку для 'г', не губляючы 'ґ' у word
            String searchWord = word.replace('ґ', 'г').replace('Ґ', 'Г');
            fan = FanetykaConfig.wordsInfo.getFanietyka(searchWord);
            if (fan == null) {
                fan = FanetykaConfig.wordsInfo.getFanietyka(searchWord.toLowerCase());
            }
        }
        if (fan == null) {
            return;
        }
        if (logger != null) {
            logger.logPrepare("Адмысловая фанетыка з базы: " + fan);
        }
        huki = IPAReader.parseIpa(fan);
        for (Huk h : huki) {
            h.wordContext = wordContext;
        }
        checkNextWord();
        if (!huki.isEmpty()) {
            huki.getLast().padzielPasla |= Huk.PADZIEL_SLOVY;
            if (nextWord != null && appendToNextWord) {
                huki.getLast().padzielPasla |= Huk.PADZIEL_PRYNAZOUNIK;
            }
        }
    }

    /**
     * Узяць слова з базы, калі ёсць.
     */
    String zBazy(String w) {
        boolean pacatakUKarotki;
        if (w.startsWith("ў")) {
            pacatakUKarotki = true;
            w = "у" + w.substring(1);
        } else if (w.startsWith("Ў")) {
            pacatakUKarotki = true;
            w = "У" + w.substring(1);
        } else {
            pacatakUKarotki = false;
        }

        String dbWord = w.replace('ґ', 'г').replace('Ґ', 'Г');
        wordContext.grammarDbWord = dbWord;
        wordContext.infoPrystauka = FanetykaConfig.wordsInfo.getPrystauki(dbWord);
        wordContext.infoZmienyFanietyki = FanetykaConfig.wordsInfo.getZmienyFanietyki(dbWord);
        wordContext.infoKa = FanetykaConfig.wordsInfo.hasKa(dbWord);

        if (wordContext.infoPrystauka != null) {
            // пазначаем прыстаўкі з базы, калі яны ёсць
            String prefix = wordContext.infoPrystauka.replace("/", "").replace("|", "").replace("{", "").replace("}", "");
            if (w.startsWith(prefix)) {
                w = wordContext.infoPrystauka + w.substring(prefix.length());
            } else if (dbWord.startsWith(prefix)) {
                StringBuilder marked = new StringBuilder();
                int wi = 0;
                for (int i = 0; i < wordContext.infoPrystauka.length(); i++) {
                    char pc = wordContext.infoPrystauka.charAt(i);
                    if (pc == '/' || pc == '|' || pc == '{' || pc == '}') {
                        marked.append(pc);
                    } else {
                        marked.append(w.charAt(wi++));
                    }
                }
                w = marked.append(w.substring(prefix.length())).toString();
            }
        } else {
            // пазначаем найбольш распаўсюджаныя прыстаўкі, калі ў базе няма інфармацыі
            String wUnstressed = StressUtils.unstress(w);
            String wUnstressedLowerCase = wUnstressed.toLowerCase();
            for (Prystauka p : PRYSTAUKI) {
                if (wUnstressedLowerCase.startsWith(p.beg) && wUnstressedLowerCase.length() > p.beg.length()) {
                    int skipLength = p.result.replaceAll("[/\\|{}]", "").length();

                    if (p.result.endsWith("/")) {
                        // гэта прыстаўка - правяраем, ці магчымая яна ў гэтым слове
                        char nextLetter = skipLength < wUnstressedLowerCase.length() ? wUnstressedLowerCase.charAt(skipLength) : '\0';
                        char nextLetter2 = skipLength + 1 < wUnstressedLowerCase.length() ? wUnstressedLowerCase.charAt(skipLength + 1) : '\0';
                        if (p.beg.endsWith("й")) {
                            // прыстаўка
                        } else if (nextLetter == Constants.APOSTRAF
                                && (nextLetter2 == 'е' || nextLetter2 == 'ё' || nextLetter2 == 'ю' || nextLetter2 == 'я')) {
                            // прыстаўкі перад еёюя - толькі калі ёсць апостраф, але калі прыстаўка не на -й
                            // і выпадае з гэтага раду, бо ёсць заінелы. але заезджаны
                            // прыстаўка
                        } else if (nextLetter == 'е' || nextLetter == 'ё' || nextLetter == 'ю' || nextLetter == 'я') {
                            continue;
                        }
                    }

                    if (p.result.isEmpty()) {
                        if (logger != null) {
                            logger.logPrepare("Мяркуем, што няма прыстаўкі ці першага кораня");
                        }
                    } else {
                        if (logger != null) {
                            logger.logPrepare("Мяркуем, што прыстаўка ці першы корань '" + p.result + "'");
                        }
                        w = StressUtils.setUsuallyStress(w);
                        boolean[] stresses = StressUtils.getStressMap(w);
                        wUnstressed = p.result + wUnstressed.substring(skipLength);
                        w = StressUtils.applyStressMap(wUnstressed, stresses);
                    }
                    break;
                }
            }
        }

        // змены фанетыкі з базы
        if (wordContext.infoZmienyFanietyki != null) {
            int p = wordContext.infoZmienyFanietyki.indexOf(':');
            if (p > 0) {
                w = w.replace(wordContext.infoZmienyFanietyki.substring(0, p), wordContext.infoZmienyFanietyki.substring(p + 1));
            }
        }

        // калі слова пычынаецца з прыстаўкі са злучком, мяняем злучок на '/' каб
        // апрацоўвалася як падзел прыстаўкі, а не злучок
        String wUnstressedLowerCase = StressUtils.unstress(w).toLowerCase();
        for (String pr : PRYSTAUKI_ZLUCOK) {
            if (wUnstressedLowerCase.startsWith(pr)) {
                w = w.replaceFirst("\\-", "/");
            }
        }

        // аднаўляем 'ў' калі было
        if (pacatakUKarotki && w.startsWith("у")) {
            w = "ў" + w.substring(1); // малая літара
        } else if (pacatakUKarotki && w.startsWith("У")) {
            w = "Ў" + w.substring(1); // вялікая літара
        }

        return w;
    }

    static class Prystauka implements Comparable<Prystauka> {
        String beg;
        String result;

        @Override
        public int compareTo(Prystauka o) {
            return o.beg.length() - beg.length();
        }

        @Override
        public String toString() {
            return beg + "=" + result;
        }
    }

    static final List<Prystauka> PRYSTAUKI;
    static final List<String> PRYSTAUKI_ZLUCOK;
    static final Set<String> NIENACISKNYJA;

    static {
        Pattern RE_P = Pattern.compile("(.+)=(.*)");
        Pattern RE_N = Pattern.compile("[A-Z]/(.+)");

        PRYSTAUKI = ReadResource.readLines(WordInitialConverter.class, "prystauki.txt").map(s -> {
            Matcher m = RE_P.matcher(s);
            if (!m.matches()) {
                throw new ExceptionInInitializerError(s);
            }
            Prystauka p = new Prystauka();
            p.beg = m.group(1).trim();
            p.result = m.group(2).trim();
            if (!p.result.equals("?")) {
                return p;
            } else {
                return null;
            }
        }).filter(p -> p != null).sorted().toList();

        PRYSTAUKI_ZLUCOK = ReadResource.readLines(WordInitialConverter.class, "prystauki_zlucok.txt").toList();

        NIENACISKNYJA = ReadResource.readLines(WordInitialConverter.class, "nienacisknyja.txt").map(s -> {
            Matcher m = RE_N.matcher(s);
            if (!m.matches()) {
                throw new ExceptionInInitializerError(s);
            }
            return m.group(1);
        }).collect(Collectors.toUnmodifiableSet());
    }
}
