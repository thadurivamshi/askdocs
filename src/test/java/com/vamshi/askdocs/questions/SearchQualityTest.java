package com.vamshi.askdocs.questions;

import static org.assertj.core.api.Assertions.assertThat;

import com.vamshi.askdocs.PostgresTest;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;

/**
 * Asks a fixed list of questions and counts how often the search finds the right place, or rightly finds
 * nothing. Run it after any change to the search, and add every question that goes wrong in real use.
 */
@PostgresTest
class SearchQualityTest {

    @Autowired
    PassageSearch search;

    @Test
    void findsTheRightPlaceForMostQuestions() throws IOException {
        int first = 0;
        int found = 0;
        int answerable = 0;
        int rightlyEmpty = 0;
        int unanswerable = 0;
        List<String> misses = new ArrayList<>();

        for (String line : new ClassPathResource("search-questions.csv")
                .getContentAsString(java.nio.charset.StandardCharsets.UTF_8).lines().skip(1).toList()) {
            String[] cells = line.split(";", -1);
            List<String> places = search.find(cells[0]).stream()
                    .map(p -> p.document() + "#" + (p.page() != null ? p.page() : p.heading()) + String.format(" %.2f", p.score())).toList();
            String expected = cells[1];
            boolean right;
            if (expected.isEmpty()) {
                unanswerable++;
                right = places.isEmpty();
                rightlyEmpty += right ? 1 : 0;
            } else {
                answerable++;
                right = places.stream().anyMatch(p -> p.startsWith(expected + " "));
                found += right ? 1 : 0;
                first += right && places.getFirst().startsWith(expected + " ") ? 1 : 0;
            }
            if (!right) {
                misses.add(cells[0] + " -> " + places);
            }
        }

        System.out.printf("Search quality: right place found %d of %d (first result %d), rightly nothing %d of %d%n",
                found, answerable, first, rightlyEmpty, unanswerable);
        misses.forEach(miss -> System.out.println("  missed: " + miss));

        assertThat((double) found / answerable).isGreaterThanOrEqualTo(0.8);
        assertThat((double) rightlyEmpty / unanswerable).isGreaterThanOrEqualTo(0.8);
    }
}
