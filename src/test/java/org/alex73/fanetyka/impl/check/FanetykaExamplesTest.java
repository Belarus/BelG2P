package org.alex73.fanetyka.impl.check;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

import org.alex73.fanetyka.Constants;
import org.alex73.fanetyka.config.Case;
import org.alex73.fanetyka.impl.Fanetyka3;
import org.alex73.fanetyka.impl.FanetykaConfig;
import org.alex73.fanetyka.impl.IProcess;
import org.alex73.fanetyka.impl.str.ToStringIPA;
import org.junit.jupiter.api.Test;

public class FanetykaExamplesTest {

    @Test
    void testExamples() throws Exception {
        FanetykaConfig config = new FanetykaConfig();
        List<String> errors = new ArrayList<>();

        for (Field f : FanetykaConfig.class.getDeclaredFields()) {
            if (IProcess.class.isAssignableFrom(f.getType())) {
                f.setAccessible(true);
                IProcess runner = (IProcess) f.get(config);
                if (runner == null || runner.getConfig() == null) {
                    continue;
                }
                for (Case.Example ex : runner.getConfig().getExamples()) {
                    Fanetyka3 fan = new Fanetyka3(config);
                    fan.setDebugRuleName(ex.caseName);
                    List<String> words = new ArrayList<>();
                    for (String w : ex.word.split("\\s+")) {
                        w = w.replace('\u00B4', Constants.NACISK).replace('\'', Constants.APOSTRAF);
                        words.add(w);
                    }
                    try {
                        fan.calcFanetyka(words);
                    } catch (Throwable e) {
                        errors.add("Памылка прыклада '%s/%s#%s': %s"
                                .formatted(runner.getProcessTypeName(), ex.caseName, ex.cell, e.getMessage()));
                        continue;
                    }
                    String ipa = fan.toString(new ToStringIPA());
                    if (!ipa.equals(ex.expected)) {
                        errors.add("Памылка прыклада '%s/%s#%s': для слова <%s> чакаецца <%s>, але сканвертавалася <%s>"
                                .formatted(runner.getProcessTypeName(), ex.caseName, ex.cell, ex.word, ex.expected, ipa));
                    }
                    if (runner.getConfig().reportRuleExecutionFail()) {
                        if (ex.ruleExecution && !fan.debugRuleProcessed) {
                            errors.add("Памылка прыклада '%s/%s#%s': для слова <%s> правіла не выконваецца, але мусіць"
                                    .formatted(runner.getProcessTypeName(), ex.caseName, ex.cell, ex.word));
                        } else if (!ex.ruleExecution && fan.debugRuleProcessed) {
                            errors.add("Памылка прыклада '%s/%s#%s': для слова <%s> правіла выконваецца, але не мусіць"
                                    .formatted(runner.getProcessTypeName(), ex.caseName, ex.cell, ex.word));
                        }
                    }
                }
            }
        }

        if (!errors.isEmpty()) {
            errors.forEach(System.err::println);
        }
        assertTrue(errors.isEmpty(), () -> "Колькасць памылак у прыкладах: " + errors.size() + "\n" + String.join("\n", errors));
    }
}
