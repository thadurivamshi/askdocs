package com.vamshi.askdocs.documents;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

class DocumentReaderTest {

    private final DocumentReader reader = new DocumentReader();

    @Test
    void keepsTheHeadingWithEachPieceOfMarkdown() {
        List<Passage> passages = reader.read("a.md", "Intro.\n\n# One\nFirst.\n\n## Two\nSecond.".getBytes());

        assertThat(passages).containsExactly(
                new Passage(null, null, "Intro."),
                new Passage(null, "One", "First."),
                new Passage(null, "Two", "Second."));
    }

    @Test
    void keepsThePageNumberForAPdf() throws IOException {
        byte[] pdf = new ClassPathResource("samples/gear-care-guide.pdf").getContentAsByteArray();

        List<Passage> passages = reader.read("Guide.PDF", pdf);

        assertThat(passages).extracting(Passage::page).containsExactly(1, 2, 3);
        assertThat(passages.get(2).body()).contains("Store kayaks on their side");
    }

    @Test
    void splitsLongTextWithoutLosingAWord() {
        String longParagraph = "word ".repeat(500).strip();

        List<String> parts = DocumentReader.split("Short one.\n\n" + longParagraph + "\n\nLast one.");

        assertThat(parts).allSatisfy(p -> assertThat(p.length()).isLessThanOrEqualTo(DocumentReader.MAX_PASSAGE_LENGTH));
        assertThat(String.join(" ", parts).split("\\s+")).hasSize(504);
    }

    @Test
    void explainsWhyAFileCannotBeUsed() {
        assertThatThrownBy(() -> reader.read("a.docx", new byte[0]))
                .isInstanceOf(UnreadableDocumentException.class).hasMessageContaining(".pdf, .md and .txt");
        assertThatThrownBy(() -> reader.read("a.pdf", "nope".getBytes()))
                .isInstanceOf(UnreadableDocumentException.class).hasMessageContaining("could not be opened");
    }
}
