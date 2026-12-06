package org.alex73.fanetyka.impl.str;

import org.alex73.fanetyka.impl.Huk;
import org.alex73.fanetyka.impl.Huk.BAZAVY_HUK;
import org.alex73.fanetyka.utils.ReadResource;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Канвертаванне гукаў у String для IPA.
 * <p>
 * У IPA знак націску ({@link #IPA_STRESS_CHAR} — {@code ˈ}) ставіцца не над
 * галоснай, а перад пачаткам націскнога складу. Паслядоўнасць расстаноўкі
 * націскаў:
 * <ol>
 * <li>Спіс {@link Huk} пераўтвараецца ў {@link HukChars}, дзе кожны гук
 * атрымлівае IPA-радок, тып ({@link TYPE}: {@code H}, {@code J}, {@code S},
 * {@code Z}), пазнакі межаў ({@code spaceAfter}, {@code padzielPasla}) і
 * {@code stress}.</li>
 * <li>Суседнія аднолькавыя зычныя аб'ядноўваюцца ў адзін падоўжаны гук з
 * {@code ː}, пры гэтым пераносяцца націск, прагал і межы марфем.</li>
 * <li>Для кожнага націскнога гуку метад {@link #getPatternStart(List, int)}
 * шукае левую мяжу кантэксту для вызначэння пачатку складу: да мяжы слова,
 * кораня, злучка або да папярэдняй галоснай (пры гэтым мяжа пасля прыстаўкі
 * ўлічваецца толькі тады, калі ў самой прыстаўцы была галосная).</li>
 * <li>Метад {@link #getStressPattern(List, int, int)} будуе радок тыпаў гукаў
 * ад гэтай мяжы да націскнога гуку, а {@link #getStressPosByPattern(String)}
 * шукае зрушэнне знака {@code ˈ} у табліцы {@link #IPA_STRESSES} (загружанай з
 * {@code ipa_stress.txt}).</li>
 * <li>Калі шаблон адсутнічае ў {@code ipa_stress.txt}, спрацоўвае запасны
 * алгарытм {@link #getUnknownStressPos(List, int)}, а невядомы шаблон пры
 * ўключанай калекцыі {@link #UNKNOWN_IPA_STRESSES} захоўваецца для
 * дыягностыкі.</li>
 * <li>Пры фінальнай зборцы радка перад элементамі з {@code ipaStressBefore}
 * дадаецца {@code ˈ}.</li>
 * </ol>
 */
public class ToStringIPA extends ToStringBase {
    public static final char IPA_STRESS_CHAR = 'ˈ';

    public static final Map<Huk.POUNY_HUK, String> IPA_MAP = loadOutputMap("out_ipa.txt");

    /**
     * Канвертуе спіс гукаў у IPA-радок: аб'ядноўвае падоўжаныя зычныя,
     * расстаўляе знакі націску перад націскнымі складамі і фарміруе прагалы
     * паміж словамі.
     *
     * @param huki спіс гукаў для канвертавання
     * @return радок у фармаце IPA з націскамі перад складамі
     */
    @Override
    public String toString(List<Huk> huki) {
        // 1. Папярэдняя канвертацыя кожнага гуку ў прамежкавы аб'ект HukChars
        List<HukChars> hs = new ArrayList<>(huki.stream().map(h -> new HukChars(h)).toList());

        // 2. Падваенне: аб'яднанне суседніх аднолькавых зычных у адзін гук з 'ː'
        for (int i = 1; i < hs.size(); i++) {
            HukChars prev = hs.get(i - 1);
            HukChars current = hs.get(i);
            if (prev.zycny && current.zycny && prev.str.equals(current.str)) {
                prev.str += getPadvojenyChar();
                prev.stress |= current.stress;
                prev.spaceAfter = current.spaceAfter;
                // Пераносім мяжу, якая была пасля першага зычнага (паміж prev і current),
                // на папярэдні гук перад падоўжаным, бо prev і current зліліся ў адзін элемент.
                if (i > 1) {
                    hs.get(i - 2).padzielPasla |= prev.padzielPasla;
                    prev.padzielPasla = 0;
                }
                prev.padzielPasla |= current.padzielPasla;
                hs.remove(i);
                i--;
            }
        }

        // 3. Расстаноўка націскаў: для кожнага націскнога гуку вызначаем пачатак складу
        // і пазначаем адпаведны гук сцягам ipaStressBefore
        for (int i = 0; i < hs.size(); i++) {
            HukChars h = hs.get(i);
            if (h.stress) {
                // Знаходзім пачатковы індэкс кантэксту (пачатак слова/марфемы або папярэдняя галосная)
                int patternStart = getPatternStart(hs, i);
                // Складаем шаблон з тыпаў гукаў (H, J, S, Z) ад patternStart да націскнога гуку
                String pattern = getStressPattern(hs, patternStart, i);
                // Шукаем зрушэнне націску ад пачатку кантэксту ў загружаных шаблонах ipa_stress.txt
                Integer stressPos = getStressPosByPattern(pattern);
                if (stressPos == null) {
                    // Калі шаблон невядомы — пры патрэбе фіксуем яго і вылічваем пазіцыю эўрыстычна
                    if (UNKNOWN_IPA_STRESSES != null) {
                        synchronized (UNKNOWN_IPA_STRESSES) {
                            Set<String> unknownInputs = UNKNOWN_IPA_STRESSES.computeIfAbsent(pattern, k -> new HashSet<>());
                            if (unknownInputs.size() < MAX_UNKNOWN_IPA_STRESS_COUNT) {
                                unknownInputs.add(huki.stream().map(Huk::toString).collect(Collectors.joining(" ")));
                            }
                        }
                    }
                    hs.get(getUnknownStressPos(hs, i)).ipaStressBefore = true;
                } else {
                    // Пазіцыя націску вызначаецца адносна patternStart
                    hs.get(patternStart + stressPos).ipaStressBefore = true;
                }
            }
        }

        // Адкідаем прагал пасля апошняга гуку, каб не дадаваць лішні прагал у канцы радка
        if (!hs.isEmpty()) {
            hs.getLast().spaceAfter = false;
        }

        // 4. Зборка выніковага радка са знакамі націску і прагаламі
        StringBuilder out = new StringBuilder();
        for (HukChars h : hs) {
            if (h.ipaStressBefore) {
                out.append(IPA_STRESS_CHAR);
            }
            out.append(h.str);
            if (h.spaceAfter) {
                out.append(' ');
            }
        }
        return out.toString();
    }

    /**
     * Вяртае IPA-прадстаўленне аднаго гуку па табліцы {@link #IPA_MAP}.
     *
     * @param h гук
     * @return адпаведны радок у IPA
     */
    @Override
    public String huk2str(Huk h) {
        return IPA_MAP.get(h.pouny());
    }

    /**
     * Не выкарыстоўваецца ў {@code ToStringIPA}, бо націск ставіцца перад
     * складам у перавызначаным метадзе {@link #toString(List)}, а не непасрэдна
     * перад націскным гукам у базавым класе.
     *
     * @return {@code 0}
     */
    @Override
    protected char getStressCharBefore() {
        return 0;
    }

    /**
     * Не выкарыстоўваецца ў {@code ToStringIPA}, бо націск ставіцца перад
     * складам у перавызначаным метадзе {@link #toString(List)}, а не пасля
     * націскнога гуку.
     *
     * @return {@code 0}
     */
    @Override
    protected char getStressCharAfter() {
        return 0;
    }

    /**
     * Вяртае сімвал падаўжэння (падваення) зычнага гуку ў IPA.
     *
     * @return сімвал {@code 'ː'}
     */
    @Override
    protected char getPadvojenyChar() {
        return 'ː';
    }

    /**
     * Канвертуе паслядоўнасць гукаў ад {@code patternStart} да {@code halIndex}
     * (уключна) у шаблон тыпаў гукаў ({@code H}, {@code J}, {@code S}, {@code Z})
     * для пошуку ў {@link #IPA_STRESSES}.
     *
     * @param hs спіс прамежкавых элементаў {@link HukChars}
     * @param patternStart пачатковы індэкс кантэксту (знойдзены ў {@link #getPatternStart(List, int)})
     * @param halIndex індэкс націскнога гуку
     * @return радок з назваў тыпаў {@link TYPE}
     */
    protected String getStressPattern(List<HukChars> hs, int patternStart, int halIndex) {
        StringBuilder pattern = new StringBuilder(halIndex - patternStart + 1);
        for (int p = patternStart; p <= halIndex; p++) {
            pattern.append(hs.get(p).tp.name());
        }
        return pattern.toString();
    }

    /**
     * Шукае зрушэнне знака націску (адносна {@code patternStart}) па шаблоне
     * тыпаў гукаў у табліцы {@link #IPA_STRESSES}.
     *
     * @param pattern шаблон тыпаў гукаў (напрыклад, {@code "HZH"}, {@code "ZH"})
     * @return індэкс гуку ўнутры шаблону, перад якім ставіцца {@code ˈ}, або
     *         {@code null}, калі шаблон не знойдзены
     */
    protected Integer getStressPosByPattern(String pattern) {
        return IPA_STRESSES.get(pattern);
    }

    /**
     * Запасны алгарытм вызначэння пазіцыі націску, калі шаблон не знойдзены ў
     * {@link #IPA_STRESSES}.
     * <p>
     * Ідзе назад ад {@code halIndex - 1}, пакуль не сустрэне пачатак тэксту,
     * прагал ({@code spaceAfter}) або папярэднюю галосную ({@link TYPE#H}):
     * <ul>
     * <li>калі ў межах таго ж слова знойдзена папярэдняя галосная — націск
     * ставіцца перад адным зычным перад націскной галоснай
     * ({@code halIndex - 1});</li>
     * <li>інакш (дасягнуты пачатак слова або тэксту) — націск ставіцца ў самым
     * пачатку гэтага слова/паслядоўнасці ({@code pos + 1} пасля прагалу або
     * {@code 0} на пачатку тэксту).</li>
     * </ul>
     *
     * @param hs спіс прамежкавых элементаў {@link HukChars}
     * @param halIndex індэкс націскнога гуку
     * @return індэкс элемента ў {@code hs}, перад якім трэба паставіць націск
     */
    protected int getUnknownStressPos(List<HukChars> hs, int halIndex) {
        for (int pos = halIndex - 1; pos >= 0; pos--) {
            HukChars c = hs.get(pos);
            if (c.spaceAfter) {
                // першым сустрэўся пачатак слова
                return pos + 1;
            }
            if (c.tp == TYPE.H) {
                // першай сустрэлася галосная
                return halIndex - 1;
            }
        }
        // дайшлі да самага пачатку
        return 0;
    }

    /**
     * Знаходзіць левую мяжу кантэксту (пачатковы індэкс {@code patternStart}) для
     * пабудовы шаблону націску да націскнога гуку {@code halIndex}.
     * <p>
     * Рухаецца ад {@code halIndex - 1} назад:
     * <ul>
     * <li>калі сустракаецца прагал ({@code spaceAfter}) або мяжа
     * кораня/злучка ({@link Huk#PADZIEL_KARANI}, {@link Huk#PADZIEL_ZLUCOK}),
     * кантэкст пачынаецца адразу пасля гэтай мяжы ({@code i + 1});</li>
     * <li>калі сустракаецца мяжа прыстаўкі ({@link Huk#PADZIEL_PRYSTAUKA}), яна
     * запамінаецца, але ўжываецца толькі тады, калі левей у слове знойдзецца
     * галосная (калі прыстаўка без галоснай, яна не аддзяляе склад);</li>
     * <li>калі сустракаецца папярэдняя галосная ({@link TYPE#H}), то пры
     * наяўнасці запомненай мяжы прыстаўкі вяртаецца пазіцыя пасля прыстаўкі,
     * інакш вяртаецца індэкс самой папярэдняй галоснай (каб у шаблон трапіў
     * міжскладовы інтэрвал {@code H...H});</li>
     * <li>калі межаў і галосных левей няма — вяртаецца {@code 0} (пачатак
     * тэксту).</li>
     * </ul>
     *
     * @param hs спіс прамежкавых элементаў {@link HukChars}
     * @param halIndex індэкс націскнога гуку
     * @return пачатковы індэкс для пабудовы шаблону націску
     */
    protected int getPatternStart(List<HukChars> hs, int halIndex) {
        // шукаем пачатак кантэксту для пабудовы шаблону націску
        int patternStart = 0;
        int patternStartAfterPadziel = -1;
        for (int i = halIndex - 1; i >= 0; i--) {
            HukChars t = hs.get(i);
            if (t.spaceAfter || (t.padzielPasla & (Huk.PADZIEL_KARANI | Huk.PADZIEL_ZLUCOK)) != 0) {
                patternStart = i + 1;
                break;
            }
            if (t.tp == TYPE.H) {
                if (patternStartAfterPadziel >= 0) {
                    // У прыстаўцы была галосная — склад пачынаецца адразу пасля прыстаўкі
                    patternStart = patternStartAfterPadziel;
                } else {
                    // Уключаем папярэднюю галосную ў шаблон для падзелу паміж галоснымі
                    patternStart = i;
                }
                break;
            }
            if ((t.padzielPasla & Huk.PADZIEL_PRYSTAUKA) != 0) {
                // Запамінаем мяжу прыстаўкі; спрацуе, калі далей знойдзем галосную да прагалу
                patternStartAfterPadziel = i + 1;
            }
        }
        return patternStart;
    }

    /**
     * Класіфікацыя гукаў для пабудовы шаблонаў складовай мяжы ў {@code ipa_stress.txt}.
     */
    enum TYPE {
        J, // ў, j, р
        H, // галосныя
        S, // санорныя (акрамя ў, j, р)
        Z // астатнія зычныя
    }

    /**
     * Прамежкавае прадстаўленне гуку (або аб'яднанага падоўжанага зычнага) для
     * вылічэння падваення, пазіцый націску і выніковага IPA-радка.
     */
    public class HukChars {
        boolean ipaStressBefore, spaceAfter, stress;
        int padzielPasla;
        boolean zycny;
        String str;
        TYPE tp;

        /**
         * Стварае элемент {@code HukChars} з зыходнага гуку {@link Huk}:
         * вызначае яго IPA-радок, сцягі націску і падзелаў, прыналежнасць да
         * зычных і тып {@link TYPE}.
         *
         * @param huk зыходны гук
         */
        public HukChars(Huk huk) {
            str = huk2str(huk);
            stress = huk.stress;
            spaceAfter = (huk.padzielPasla & (Huk.PADZIEL_SLOVY | Huk.PADZIEL_PRYNAZOUNIK)) != 0;
            padzielPasla = huk.padzielPasla;
            zycny = !Huk.halosnyja.contains(huk.bazavyHuk);

            if (huk.bazavyHuk == BAZAVY_HUK.ў || huk.bazavyHuk == BAZAVY_HUK.j || huk.bazavyHuk == BAZAVY_HUK.р) {
                tp = TYPE.J;
            } else if (Huk.halosnyja.contains(huk.bazavyHuk)) {
                tp = TYPE.H;
            } else if (Huk.sanornyja.contains(huk.bazavyHuk)) {
                tp = TYPE.S;
            } else {
                tp = TYPE.Z;
            }
        }
    }

    /** Табліца шаблонаў складовай мяжы: шаблон тыпаў гукаў -> пазіцыя знака {@code ˈ}. */
    private static final Map<String, Integer> IPA_STRESSES = new HashMap<>();

    /** Сюды збіраюцца невядомыя шаблоны націску, калі гэтае поле не {@code null}. */
    public static Map<String, Set<String>> UNKNOWN_IPA_STRESSES;
    /** Колькі максімальна збіраць прыкладаў для аднаго невядомага шаблону ў {@link #UNKNOWN_IPA_STRESSES}. */
    public static int MAX_UNKNOWN_IPA_STRESS_COUNT = 10;

    // Загрузка і праверка шаблонаў пазначэння націску з рэсурсу ipa_stress.txt
    static {
        ReadResource.readLines(ToStringIPA.class, "ipa_stress.txt").forEach(s -> {
            int p = s.indexOf('ˈ');
            if (p < 0) {
                throw new RuntimeException("No stress in '" + s + "' in the ipa_stress.txt");
            }
            s = s.substring(0, p) + s.substring(p + 1);
            if (!s.matches("[HZJS]+")) {
                throw new RuntimeException("Wrong line '" + s + "' in the ipa_stress.txt");
            }
            if (IPA_STRESSES.put(s, p) != null) {
                throw new RuntimeException("Duplicate line '" + s + "' in the ipa_stress.txt");
            }
        });
    }
}
