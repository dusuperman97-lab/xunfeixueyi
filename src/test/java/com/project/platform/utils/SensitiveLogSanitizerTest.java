package com.project.platform.utils;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SensitiveLogSanitizerTest {

    @Test
    void masksTokensAndOpenIdsWithoutLeakingRawValues() {
        assertEquals("jwt-...7890", SensitiveLogSanitizer.maskToken("jwt-token-value-1234567890"));
        assertEquals("open...abcd", SensitiveLogSanitizer.maskIdentifier("openid-secret-abcd"));
        assertEquals("<empty>", SensitiveLogSanitizer.maskToken(""));
        assertEquals("<null>", SensitiveLogSanitizer.maskIdentifier(null));
    }
}
