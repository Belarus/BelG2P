package org.alex73.fanetyka.prepare;

import morfologik.fsa.FSA;
import morfologik.fsa.builders.CFSA2Serializer;
import morfologik.fsa.builders.FSABuilder;
import org.alex73.fanetyka.impl.WordsInfo;
import org.alex73.grammardb.GrammarDB2;
import org.alex73.grammardb.SetUtils;
import org.alex73.grammardb.StressUtils;
import org.alex73.grammardb.structures.Fan;
import org.alex73.grammardb.structures.Form;
import org.alex73.grammardb.structures.Variant;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.function.Function;

public class PrepareData {
    private static final Charset UTF8 = StandardCharsets.UTF_8;
    private static final Charset CP1251 = Charset.forName("windows-1251");

    public static void main(String[] args) throws Exception {
        GrammarDB2 db = GrammarDB2.initializeFromDir("../GrammarDB/data");

        // захоўваем key->value і пазнакі места, дзе бралі кожнае значэнне
        Map<String, Map<String, List<String>>> fanietyka = new TreeMap<>();
        Map<String, Map<String, List<String>>> prystauki = new TreeMap<>();
        Map<String, Map<String, List<String>>> zmienyFanietyki = new TreeMap<>();
        Map<String, Map<String, List<String>>> ka = new TreeMap<>();

        db.getAllParadigms().stream().forEach(p -> {
            for (Variant v : p.getVariant()) {
                for (Fan fa : v.getFan()) {
                    putValue(fanietyka, fa.getS(), fa.getValue(), v.getLemma() + " / " + SetUtils.tag(p, v) + " #" + p.getPdgId() + v.getId());
                }
                if (v.getPrystauki() != null) {
                    for (Form f : v.getForm()) {
                        if (!f.getValue().isEmpty()) {
                            putValue(prystauki, f.getValue(), v.getPrystauki(), v.getLemma() + " / " + SetUtils.tag(p, v, f) + " #" + p.getPdgId() + v.getId());
                        }
                    }
                }
                if (v.getZmienyFanietyki() != null) {
                    for (Form f : v.getForm()) {
                        if (!f.getValue().isEmpty()) {
                            putValue(zmienyFanietyki, f.getValue(), v.getZmienyFanietyki(), v.getLemma() + " / " + SetUtils.tag(p, v, f) + " #" + p.getPdgId() + v.getId());
                        }
                    }
                }
                if (StressUtils.unstress(v.getLemma()).endsWith("ка")) {
                    for (Form f : v.getForm()) {
                        if (!f.getValue().isEmpty()) {
                            putValue(ka, f.getValue(), "", v.getLemma() + " / " + SetUtils.tag(p, v, f) + " #" + p.getPdgId() + v.getId());
                        }
                    }
                }
            }
        });

        System.out.println("prystauki: " + prystauki.size());
        System.out.println("zmienyFanietyki: " + zmienyFanietyki.size());
        System.out.println("fanietyka: " + fanietyka.size());
        System.out.println("ka: " + ka.size());

        try (DataOutputStream out = new DataOutputStream(Files.newOutputStream(Path.of("src/main/resources/org/alex73/fanetyka/impl/grammardb_info.fsa")))) {
            prystauki.keySet().parallelStream().forEach(PrepareData::checkCp1251);
            prystauki.values().parallelStream().map(v -> v.keySet().iterator().next()).distinct().forEach(PrepareData::checkCp1251);
            System.out.println("=== Прыстаўкі ===");
            write(prystauki, out, WordsInfo::encodeCp1251, WordsInfo::encodeCp1251);

            zmienyFanietyki.keySet().parallelStream().forEach(PrepareData::checkCp1251);
            zmienyFanietyki.values().parallelStream().map(v -> v.keySet().iterator().next()).distinct().forEach(PrepareData::checkCp1251);
            System.out.println("=== Змены фанетыкі ===");
            write(zmienyFanietyki, out, WordsInfo::encodeCp1251, WordsInfo::encodeCp1251);

            fanietyka.keySet().parallelStream().forEach(PrepareData::checkCp1251);
            System.out.println("=== Фанетыка ===");
            write(fanietyka, out, WordsInfo::encodeCp1251, WordsInfo::encodeUTF8);

            ka.keySet().parallelStream().forEach(PrepareData::checkCp1251);
            System.out.println("=== -ка ===");
            write(ka, out, WordsInfo::encodeCp1251, WordsInfo::encodeCp1251);
        }
    }

    static void putValue(Map<String, Map<String, List<String>>> myMap, String key, String value, String place) {
        myMap.computeIfAbsent(key, k -> new TreeMap<>())
                .computeIfAbsent(value, v -> new ArrayList<>())
                .add(place);
    }

    static void write(Map<String, Map<String, List<String>>> myMap, DataOutputStream out, Function<String, byte[]> keyConverter, Function<String, byte[]> valueConverter) throws Exception {
        ByteArrayOutputStream temp = new ByteArrayOutputStream();

        // 1. Ператвараем у байты UTF-8 і сартуем як unsigned bytes
        List<byte[]> entries = new ArrayList<>(myMap.size());
        for (Map.Entry<String, Map<String, List<String>>> entry : myMap.entrySet()) {
            if (entry.getKey().indexOf(WordsInfo.SEPARATOR) >= 0) {
                throw new IllegalArgumentException("Ключ змяшчае раздзяляльнік: " + entry.getKey());
            }

            // паказвае дублікаты значэнняў
            if (entry.getValue().keySet().size() > 1) {
                System.out.println(entry.getKey() + " -> ");
                for (String value : entry.getValue().keySet()) {
                    System.out.println("    '" + value + "'  " + entry.getValue().get(value));
                }
            }

            // Ператвараем у байты
            byte[] bytes1 = keyConverter.apply(entry.getKey() + WordsInfo.SEPARATOR);
            byte[] bytes2 = valueConverter.apply(entry.getValue().keySet().iterator().next());
            temp.reset();
            temp.write(bytes1);
            temp.write(bytes2);

            entries.add(temp.toByteArray());
        }
        entries.sort(FSABuilder.LEXICAL_ORDERING);

        // 2. Будуем FSA
        FSABuilder builder = new FSABuilder();
        for (byte[] seq : entries) {
            builder.add(seq, 0, seq.length);
        }
        FSA fsa = builder.complete();

        temp.reset();
        new CFSA2Serializer().serialize(fsa, temp);
        out.writeInt(temp.size());
        out.write(temp.toByteArray());
    }

    static void checkCp1251(String s) {
        if (s.indexOf(WordsInfo.SEPARATOR) >= 0) {
            throw new IllegalArgumentException("Ключ ці значэнне змяшчае раздзяляльнік: " + s);
        }

        byte[] bytes = WordsInfo.encodeCp1251(s);
        String decoded = WordsInfo.decodeCp1251(bytes, 0, bytes.length);

        if (!s.equals(decoded)) {
            throw new RuntimeException("Cannot encode/decode line in CP1251: " + s);
        }
    }
}
