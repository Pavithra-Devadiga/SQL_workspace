package com.debrixa.service;

import org.owasp.html.HtmlPolicyBuilder;
import org.owasp.html.PolicyFactory;
import org.springframework.stereotype.Service;

@Service
public class HtmlSanitizerService {

    private final PolicyFactory policy = new HtmlPolicyBuilder()
            .allowElements(
                    "p", "h2", "h3", "h4", "ul", "ol", "li", "strong", "b", "em", "i",
                    "code", "pre", "br", "hr", "blockquote", "span",
                    "table", "thead", "tbody", "tr", "th", "td", "a"
            )
            .allowAttributes("href", "target", "rel").onElements("a")
            .allowStandardUrlProtocols()
            .requireRelNofollowOnLinks()
            .toFactory();

    public String sanitize(String html) {
        if (html == null) return "";
        return policy.sanitize(html);
    }
}
