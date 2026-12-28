package com.vamshi.askdocs.questions;

import com.vamshi.askdocs.AskDocsProperties;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * Finds the passages that best match a question, using PostgreSQL's own full-text search.
 *
 * <p>Each word of the question gets a weight: a word found in few passages says more about what is being
 * asked than one found everywhere. A passage's score is the weight of the question words it contains,
 * divided by the weight of all of them. A score near 1 means it covers the question; near 0, that it
 * only shares a common word. A question word that no document contains keeps its full weight, which pulls
 * the score down when the documents don't cover the subject.
 */
@Repository
public class PassageSearch {

    /** Words that shape a question without saying what it is about, in the short form PostgreSQL stores them in. */
    private static final List<String> FILLERS = List.of("much", "mani", "long", "often", "get", "got", "need", "want",
            "use", "go", "take", "happen", "mean", "tell", "know", "pleas", "find", "could", "would", "may",
            "must", "still");

    private static final String SQL = """
            with question_words as (
                select word from unnest(tsvector_to_array(to_tsvector('english', :question))) as word
                where word not in (:fillers)
            ),
            weights as (
                select word,
                       quote_literal(word)::tsquery as query,
                       ln(1 + (select count(*) from passages)::float
                            / (1 + (select count(*) from passages where words @@ quote_literal(word)::tsquery))) as weight
                from question_words
            ),
            scored as (
                select p.id, sum(w.weight) / (select sum(weight) from weights) as score
                from passages p join weights w on p.words @@ w.query
                group by p.id
            )
            select d.name, p.page, p.heading, p.body, s.score
            from scored s
                     join passages p on p.id = s.id
                     join documents d on d.id = p.document_id
            where s.score >= :minScore
            order by s.score desc, length(p.body), p.id
            limit :maxPassages
            """;

    private final JdbcClient db;
    private final AskDocsProperties.Search settings;

    public PassageSearch(JdbcClient db, AskDocsProperties properties) {
        this.db = db;
        this.settings = properties.search();
    }

    public List<FoundPassage> find(String question) {
        return db.sql(SQL)
                .param("question", question)
                .param("fillers", FILLERS)
                .param("minScore", settings.minScore())
                .param("maxPassages", settings.maxPassages())
                .query((row, n) -> new FoundPassage(row.getString("name"), row.getObject("page", Integer.class),
                        row.getString("heading"), row.getString("body"), row.getDouble("score")))
                .list();
    }
}
