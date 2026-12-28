package com.vamshi.askdocs;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Everything that can be changed without touching code. See application.properties for what each one does. */
@ConfigurationProperties("askdocs")
public record AskDocsProperties(String adminKey, boolean loadSamples, Answers answers, Search search) {

    public record Answers(String provider, String claudeModel) {
    }

    public record Search(int maxPassages, double minScore) {
    }
}
