package com.cards.billing;

import org.junit.jupiter.api.Test;

class BillingTest {
    @Test
    void domainAcceptanceChecks() {
        BillingChecks.runAll();
    }
}
