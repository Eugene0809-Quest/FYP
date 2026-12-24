package com.questiu.scheduler.ui;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MaskedTextTest {

    @Test
    void keepsOnlyTheLastFourCharacters() {
        assertEquals("\u2022\u2022\u2022\u20222656", MaskedText.mask("12342656"));
    }

    @Test
    void hidesShortValuesCompletelyAndShowsADashWhenEmpty() {
        assertEquals("\u2022\u2022\u2022", MaskedText.mask("123"));
        assertEquals("-", MaskedText.mask(" "));
        assertEquals("-", MaskedText.mask(null));
    }
}
