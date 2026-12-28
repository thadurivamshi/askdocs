package com.vamshi.askdocs.answers;

import static org.assertj.core.api.Assertions.assertThat;

import com.vamshi.askdocs.answers.AnswerWriter.Draft;
import com.vamshi.askdocs.questions.FoundPassage;
import java.util.List;
import org.junit.jupiter.api.Test;

class QuotingAnswerWriterTest {

    @Test
    void quotesTheClosestSentenceAndNamesItsPassage() {
        List<FoundPassage> passages = List.of(
                new FoundPassage("a.md", null, null, "You can choose a refund or a new date.", 1),
                new FoundPassage("b.md", null, null, "We answer mail daily. Refunds take up to five days.", 1));

        assertThat(new QuotingAnswerWriter().write("How long does a refund take?", passages))
                .isEqualTo(new Draft(true, "Refunds take up to five days.", List.of(2)));
    }
}
