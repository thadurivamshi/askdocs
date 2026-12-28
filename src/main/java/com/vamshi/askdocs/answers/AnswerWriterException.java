package com.vamshi.askdocs.answers;

/** The provider could not be reached or gave nothing usable. The question itself may be fine. */
public class AnswerWriterException extends RuntimeException {

    public AnswerWriterException(String message) {
        super(message);
    }

    public AnswerWriterException(String message, Throwable cause) {
        super(message, cause);
    }
}
