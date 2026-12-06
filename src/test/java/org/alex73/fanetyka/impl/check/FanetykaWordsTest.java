package org.alex73.fanetyka.impl.check;

import org.alex73.fanetyka.Constants;
import org.alex73.fanetyka.impl.Fanetyka3;
import org.alex73.fanetyka.impl.FanetykaConfig;
import org.alex73.fanetyka.impl.str.ToStringIPA;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class FanetykaWordsTest {
    Map<String, String> tests = Map.of(
            "не ва ўсі´х", "nʲɛ ʋa ˈws̱ʲix"
    );

    @Test
    void testExamples() throws Exception {
        FanetykaConfig fc = new FanetykaConfig();
        for (Map.Entry<String, String> entry : tests.entrySet()) {
            Fanetyka3 f = new Fanetyka3(fc);
            String text = entry.getKey().replace('\u00B4', Constants.NACISK).replace('\'', Constants.APOSTRAF);
            f.calcFanetyka(Arrays.asList(text.split("\\s+")));
            assertEquals(entry.getValue(), f.toString(new ToStringIPA()));
        }
    }
}
