package com.vamshi.askdocs.answers;

import com.vamshi.askdocs.questions.FoundPassage;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Needs no AI account. It answers with the sentence, word for word, that shares the most words with the
 * question. Good for tests, for trying the app, and as a fallback that can't invent anything.
 */
@Component
@ConditionalOnProperty(name = "askdocs.answers.provider", havingValue = "quote")
class QuotingAnswerWriter implements AnswerWriter {

    @Override
    public Draft write(String question, List<FoundPassage> passages) {
        Set<String> asked = roots(question);
        String best = "";
        int source = 1;
        long bestShared = -1;
        for (int i = 0; i < passages.size(); i++) {
            for (String sentence : passages.get(i).body().split("(?<=[.!?])\\s+|\\n")) {
                long shared = roots(sentence).stream().filter(asked::contains).count();
                if (shared > bestShared) {
                    best = sentence;
                    source = i + 1;
                    bestShared = shared;
                }
            }
        }
        return new Draft(true, best.replaceFirst("^[-*]\\s+", "").replace("**", ""), List.of(source));
    }

    /** The first five letters are a rough stand-in for a word's root, so "cancelled" meets "cancel". */
    private static Set<String> roots(String text) {
        return Arrays.stream(text.toLowerCase(Locale.ROOT).split("[^\\p{L}\\p{N}]+"))
                .filter(word -> word.length() > 3)
                .map(word -> word.substring(0, Math.min(5, word.length())))
                .collect(Collectors.toSet());
    }
}
