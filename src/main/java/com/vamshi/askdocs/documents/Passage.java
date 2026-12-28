package com.vamshi.askdocs.documents;

/**
 * A short piece of a document. {@code page} is set for PDFs and {@code heading} for Markdown,
 * and either one lets a reader find the original text.
 */
public record Passage(Integer page, String heading, String body) {
}
