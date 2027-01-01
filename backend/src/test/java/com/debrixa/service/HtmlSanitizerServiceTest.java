package com.debrixa.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class HtmlSanitizerServiceTest {

    private final HtmlSanitizerService sanitizer = new HtmlSanitizerService();

    @Test
    void keepsSafeGuideMarkup() {
        String input = "<p>Use <code>IS NULL</code> instead of <strong>= NULL</strong>.</p><pre>SELECT 1;</pre>";
        String out = sanitizer.sanitize(input);
        assertTrue(out.contains("<code>IS NULL</code>"));
        // OWASP HTML Sanitizer encodes '=' as '&#61;' in text nodes, which browsers render as '='
        assertTrue(out.contains("<strong>= NULL</strong>") || out.contains("<strong>&#61; NULL</strong>"));
        assertTrue(out.contains("<pre>SELECT 1;</pre>"));
    }

    @Test
    void stripsScriptsAndEventHandlers() {
        String input = "<p onclick=\"alert(1)\">Hello</p><script>alert('xss')</script>";
        String out = sanitizer.sanitize(input);
        assertFalse(out.toLowerCase().contains("<script"));
        assertFalse(out.toLowerCase().contains("onclick"));
        assertTrue(out.contains("Hello"));
    }
}
