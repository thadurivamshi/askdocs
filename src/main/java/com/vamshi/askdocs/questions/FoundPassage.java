package com.vamshi.askdocs.questions;

/** A passage that matched a question. {@code score} is the share of the question it covers, from 0 to 1. */
public record FoundPassage(String document, Integer page, String heading, String body, double score) {
}
