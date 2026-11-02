package com.jycloud.service.mcp.support;

import com.jycloud.service.mcp.config.McpProperties;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class McpApiKeyCipherTest {

    @Test
    void shouldHashAndRoundTripApiKey() {
        McpProperties properties = new McpProperties();
        properties.setApiKeySecret("unit-test-secret");
        McpApiKeyCipher cipher = new McpApiKeyCipher(properties);
        String rawKey = "jymk_0123456789abcdef0123456789abcdef";

        String hash = cipher.sha256(rawKey);
        String encrypted = cipher.encrypt(rawKey);

        assertEquals(64, hash.length());
        assertNotEquals(rawKey, encrypted);
        assertEquals(rawKey, cipher.decrypt(encrypted));
    }
}
