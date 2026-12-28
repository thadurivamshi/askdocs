package com.vamshi.askdocs.questions;

import java.util.List;

public record Answer(boolean answered, String text, List<Source> sources) {

    static final String NOT_FOUND = "I couldn't find that in the documents.";

    public record Source(String document, Integer page, String heading, String passage) {

        static Source of(FoundPassage p) {
            return new Source(p.document(), p.page(), p.heading(), p.body());
        }
    }

    static Answer notFound() {
        return new Answer(false, NOT_FOUND, List.of());
    }
}
