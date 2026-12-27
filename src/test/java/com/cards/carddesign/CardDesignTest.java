package com.cards.carddesign;

import org.junit.jupiter.api.Test;

class CardDesignTest {
    @Test
    void validatesDesignAndPreviewRules() {
        CardDesignChecks.runAll();
    }
}
