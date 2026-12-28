package com.vamshi.askdocs.documents;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Component;

/** Turns an uploaded file into passages. PDFs are read page by page, Markdown heading by heading. */
@Component
public class DocumentReader {

    /** Long enough to hold a full rule or step, short enough that a reader can check it at a glance. */
    static final int MAX_PASSAGE_LENGTH = 900;

    public List<Passage> read(String fileName, byte[] content) {
        String name = fileName.toLowerCase(Locale.ROOT);
        List<Passage> passages;
        if (name.endsWith(".pdf")) {
            passages = readPdf(content);
        } else if (name.endsWith(".md") || name.endsWith(".txt")) {
            passages = readText(new String(content, StandardCharsets.UTF_8));
        } else {
            throw new UnreadableDocumentException("Only .pdf, .md and .txt files are supported");
        }
        if (passages.isEmpty()) {
            throw new UnreadableDocumentException("No text was found in the file. A scanned PDF needs OCR first");
        }
        return passages;
    }

    private List<Passage> readPdf(byte[] content) {
        try (PDDocument pdf = Loader.loadPDF(content)) {
            List<Passage> passages = new ArrayList<>();
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setParagraphEnd("\n\n");
            for (int page = 1; page <= pdf.getNumberOfPages(); page++) {
                stripper.setStartPage(page);
                stripper.setEndPage(page);
                for (String body : split(rejoinLines(stripper.getText(pdf)))) {
                    passages.add(new Passage(page, null, body));
                }
            }
            return passages;
        } catch (IOException e) {
            throw new UnreadableDocumentException("The PDF could not be opened. It may be damaged or password protected");
        }
    }

    /** A PDF stores lines, not sentences. A line that goes on in lower case belongs to the one before it. */
    private static String rejoinLines(String text) {
        return text.replaceAll("(?<![.!?:\\s])\\s*\\R\\s*(?=\\p{Ll})", " ");
    }

    private List<Passage> readText(String text) {
        List<Passage> passages = new ArrayList<>();
        String heading = null;
        StringBuilder section = new StringBuilder();
        for (String line : text.lines().toList()) {
            if (line.matches("#{1,6}\\s+.*")) {
                addSection(passages, heading, section);
                heading = line.replaceFirst("#+\\s+", "").strip();
            } else {
                section.append(line).append('\n');
            }
        }
        addSection(passages, heading, section);
        return passages;
    }

    private static void addSection(List<Passage> passages, String heading, StringBuilder section) {
        for (String body : split(section.toString())) {
            passages.add(new Passage(null, heading, body));
        }
        section.setLength(0);
    }

    /** Packs whole paragraphs together up to the limit. Only a paragraph that is too long by itself is cut, at a space. */
    static List<String> split(String text) {
        List<String> parts = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        for (String paragraph : text.split("\\R\\s*\\R")) {
            String rest = paragraph.strip().replaceAll("\\s+", " ");
            while (rest.length() > MAX_PASSAGE_LENGTH) {
                flush(parts, current);
                int cut = rest.lastIndexOf(' ', MAX_PASSAGE_LENGTH);
                cut = cut > 0 ? cut : MAX_PASSAGE_LENGTH;
                parts.add(rest.substring(0, cut));
                rest = rest.substring(cut).strip();
            }
            if (rest.isEmpty()) {
                continue;
            }
            if (current.length() + rest.length() + 1 > MAX_PASSAGE_LENGTH) {
                flush(parts, current);
            }
            current.append(current.isEmpty() ? "" : "\n").append(rest);
        }
        flush(parts, current);
        return parts;
    }

    private static void flush(List<String> parts, StringBuilder current) {
        if (!current.isEmpty()) {
            parts.add(current.toString());
            current.setLength(0);
        }
    }
}
