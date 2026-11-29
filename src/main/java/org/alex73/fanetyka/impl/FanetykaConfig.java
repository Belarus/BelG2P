package org.alex73.fanetyka.impl;

import org.alex73.fanetyka.config.TsvConfig;
import org.alex73.fanetyka.processes.*;
import org.alex73.fanetyka.utils.ReadResource;

import java.io.IOException;
import java.io.InputStream;
import java.text.Collator;
import java.util.*;
import java.util.function.Supplier;

/**
 * Configuration class for Fanetyka processes. This class initializes and
 * manages various phonetic processes and their configurations.
 */
public class FanetykaConfig {
    public static final WordsInfo wordsInfo;

    static {
        try {
            wordsInfo = new WordsInfo();
        } catch (Exception ex) {
            throw new ExceptionInInitializerError(ex);
        }
    }

    protected final ProcessPrykladyRunner processPryklady;
    protected final ProcessCrossRunner processMiakkasc;
    protected final ProcessRunner processAhlusennieAzvancennie;
    protected final ProcessRunner processSprascennie;
    protected final ProcessRunner processPrypadabniennie;
    protected final ProcessRunner processSypiacyjaSvisciacyja;
    protected final ProcessRunner processPazicyjnyja;
    protected final ProcessRunner processRedukavanyja;
    protected final ProcessRunner processUstaunyJ;

    static final List<String> CONFIG_NAMES = List.of("Miakkasc", "AhlusennieAzvancennie", "Pazicyjnyja", "Pryklady", "Sprascennie", "Prypadabniennie",
            "SypiacyjaSvisciacyja", "Redukavanyja", "UstaunyJ");

    private final List<String> debugCases = new ArrayList<String>();

    public FanetykaConfig() throws Exception {
        this(() -> loadBuiltinConfigs());
    }

    public static Map<String, byte[]> loadBuiltinConfigs() {
        Map<String, byte[]> configs = new TreeMap<>();
        for (String t : CONFIG_NAMES) {
            try (InputStream in = TsvConfig.class.getResourceAsStream("/" + t + ".tsv")) {
                configs.put(t, in.readAllBytes());
            } catch (IOException ex) {
                throw new RuntimeException("Can't read /" + t + ".tsv from jar");
            }
        }
        return configs;
    }

    public FanetykaConfig(Map<String, byte[]> config) throws Exception {
        this(() -> config);
    }

    private FanetykaConfig(Supplier<Map<String, byte[]>> getConfigs) throws Exception {
        Map<String, byte[]> configs = getConfigs.get();
        this.processMiakkasc = new ProcessCrossRunner(Miakkasc.class, configs);
        this.processPryklady = new ProcessPrykladyRunner(configs);
        this.processAhlusennieAzvancennie = new ProcessRunner(AhlusennieAzvancennie.class, configs);
        this.processSprascennie = new ProcessRunner(Sprascennie.class, configs);
        this.processPrypadabniennie = new ProcessRunner(Prypadabniennie.class, configs);
        this.processSypiacyjaSvisciacyja = new ProcessRunner(SypiacyjaSvisciacyja.class, configs);
        this.processPazicyjnyja = new ProcessRunner(Pazicyjnyja.class, configs);
        this.processRedukavanyja = new ProcessRunner(Redukavanyja.class, configs);
        this.processUstaunyJ = new ProcessRunner(UstaunyJ.class, configs);

        debugCases.addAll(this.processMiakkasc.getDebugCases());
        debugCases.addAll(this.processPryklady.getDebugCases());
        debugCases.addAll(this.processAhlusennieAzvancennie.getDebugCases());
        debugCases.addAll(this.processSprascennie.getDebugCases());
        debugCases.addAll(this.processPrypadabniennie.getDebugCases());
        debugCases.addAll(this.processSypiacyjaSvisciacyja.getDebugCases());
        debugCases.addAll(this.processPazicyjnyja.getDebugCases());
        debugCases.addAll(this.processRedukavanyja.getDebugCases());
        debugCases.addAll(this.processUstaunyJ.getDebugCases());

        Collections.sort(debugCases, Collator.getInstance(Locale.of("be")));
    }

    public List<String> getDebugCases() {
        return debugCases;
    }
}
