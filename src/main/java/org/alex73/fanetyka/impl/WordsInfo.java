package org.alex73.fanetyka.impl;

import morfologik.fsa.ByteSequenceIterator;
import morfologik.fsa.FSA;
import morfologik.fsa.FSATraversal;
import morfologik.fsa.MatchResult;
import org.alex73.fanetyka.Constants;
import org.alex73.fanetyka.utils.ReadResource;

import java.io.*;
import java.nio.ByteBuffer;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;

/**
 * Інфармацыя з граматычнай базы пра словы.
 */
public class WordsInfo {
    private static final Charset UTF8 = StandardCharsets.UTF_8;
    private static final Charset CP1251 = Charset.forName("windows-1251");
    public static final char SEPARATOR = ';';


    public interface TriFunction<A, B, C, R> {
        R apply(A a, B b, C c);
    }


    private FSA prystauki;
    private FSA fanietyka;
    private FSA zmienyFanietyki;
    private FSA ka;

    public String getFanietyka(String word) {
        byte[] key = encodeCp1251(word + SEPARATOR);
        return getValueWithSep(fanietyka, key, WordsInfo::decodeUTF8);
    }

    public String getPrystauki(String word) {
        byte[] key = encodeCp1251(word + SEPARATOR);
        return getValueWithSep(prystauki, key, WordsInfo::decodeCp1251);
    }

    public String getZmienyFanietyki(String word) {
        byte[] key = encodeCp1251(word + SEPARATOR);
        return getValueWithSep(zmienyFanietyki, key, WordsInfo::decodeCp1251);
    }

    public boolean hasKa(String word) {
        byte[] key = encodeCp1251(word + SEPARATOR);
        return getValueWithSep(ka, key, WordsInfo::decodeCp1251) != null;
    }

    public static String getValueWithSep(FSA fsa, byte[] prefixBytes, TriFunction<byte[], Integer, Integer, String> valueConverter) {
        FSATraversal traversal = new FSATraversal(fsa);
        MatchResult match = traversal.match(prefixBytes);

        switch (match.kind) {
            case MatchResult.NO_MATCH:
            case MatchResult.AUTOMATON_HAS_PREFIX:
                return null;
            case MatchResult.EXACT_MATCH:
                return "";
            case MatchResult.SEQUENCE_IS_A_PREFIX:
                ByteSequenceIterator it = new ByteSequenceIterator(fsa, match.node);
                if (it.hasNext()) {
                    ByteBuffer bb = it.next();
                    return valueConverter.apply(bb.array(), bb.arrayOffset() + bb.position(), bb.remaining());
                } else {
                    throw new IllegalStateException("No value found");
                }
            default:
                throw new IllegalStateException("Unknown MatchResult kind: " + match.kind);
        }
    }

    public static byte[] encodeCp1251(String s) {
        String fixedLine = s.replace(Constants.NACISK, '+').replace(Constants.APOSTRAF, '\'');
        return fixedLine.getBytes(CP1251);
    }

    public static String decodeCp1251(byte[] bytes, int offset, int length) {
        return new String(bytes, offset, length, CP1251).replace('+', Constants.NACISK).replace('\'', Constants.APOSTRAF);
    }

    public static byte[] encodeUTF8(String s) {
        return s.getBytes(UTF8);
    }

    public static String decodeUTF8(byte[] bytes, int offset, int length) {
        return new String(bytes, offset, length, UTF8);
    }

    private static final String WORD_INFOS_RESOURCE_PATH = "/org/alex73/fanetyka/impl/grammardb_info.fsa";

    public WordsInfo() throws IOException {
        try (InputStream rawIn = ReadResource.class.getResourceAsStream(WORD_INFOS_RESOURCE_PATH)) {
            if (rawIn == null) {
                throw new FileNotFoundException("Resource not found: " + WORD_INFOS_RESOURCE_PATH);
            }

            try (DataInputStream dis = new DataInputStream(rawIn)) {
                prystauki = readFSA(dis);
                zmienyFanietyki = readFSA(dis);
                fanietyka = readFSA(dis);
                ka = readFSA(dis);
                if (dis.read() != -1) {
                    throw new IOException("Unexpected data after reading FSAs");
                }
            }
        }
    }

    private static FSA readFSA(DataInputStream dis) throws IOException {
        byte[] chunk = new byte[dis.readInt()];
        dis.readFully(chunk);

        return FSA.read(new ByteArrayInputStream(chunk));
    }
}
