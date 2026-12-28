package com.vamshi.askdocs.questions;

import static org.assertj.core.api.Assertions.assertThat;

import com.vamshi.askdocs.answers.AnswerWriter.Draft;
import java.util.List;
import org.junit.jupiter.api.Test;

/** What happens when the AI misbehaves. No database and no AI needed. */
class QuestionServiceTest {

    private static final List<FoundPassage> PASSAGES = List.of(
            new FoundPassage("policy.md", null, "Refunds", "Refunds take five days.", 0.9),
            new FoundPassage("guide.pdf", 3, null, "Store kayaks on their side.", 0.5));

    @Test
    void keepsAnAnswerWhoseSourcesExist() {
        Answer answer = QuestionService.check(new Draft(true, " Five days. ", List.of(1, 1)), PASSAGES);

        assertThat(answer.answered()).isTrue();
        assertThat(answer.text()).isEqualTo("Five days.");
        assertThat(answer.sources()).singleElement()
                .satisfies(source -> assertThat(source.passage()).isEqualTo("Refunds take five days."));
    }

    @Test
    void dropsAnAnswerThatNamesASourceItWasNeverGiven() {
        assertThat(QuestionService.check(new Draft(true, "Ten days.", List.of(1, 7)), PASSAGES).answered()).isFalse();
        assertThat(QuestionService.check(new Draft(true, "Ten days.", List.of(0)), PASSAGES).answered()).isFalse();
    }

    @Test
    void dropsAnAnswerWithNoSourceOrNoText() {
        assertThat(QuestionService.check(new Draft(true, "Trust me.", List.of()), PASSAGES).answered()).isFalse();
        assertThat(QuestionService.check(new Draft(true, " ", List.of(1)), PASSAGES).answered()).isFalse();
    }

    @Test
    void passesOnThatTheAnswerIsNotThere() {
        assertThat(QuestionService.check(new Draft(false, "", List.of()), PASSAGES)).isEqualTo(Answer.notFound());
    }
}
