package com.vamshi.askdocs.answers;

import com.vamshi.askdocs.questions.FoundPassage;
import java.util.List;

/**
 * Writes an answer from the passages it is given. This is the only place that knows about an AI provider,
 * so changing provider means adding one class.
 */
public interface AnswerWriter {

    /** {@code sources} are the numbers of the passages used, counted from 1. */
    record Draft(boolean answered, String text, List<Integer> sources) {
    }

    Draft write(String question, List<FoundPassage> passages);
}
