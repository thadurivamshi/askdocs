package com.vamshi.askdocs.documents;

/** The upload can't be used, for a reason the person who uploaded it can fix. */
public class UnreadableDocumentException extends RuntimeException {

    public UnreadableDocumentException(String message) {
        super(message);
    }
}
