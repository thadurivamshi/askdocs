package com.vamshi.askdocs.questions;

import com.vamshi.askdocs.answers.AnswerWriter;
import com.vamshi.askdocs.answers.AnswerWriter.Draft;
import java.time.Instant;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;

@Service
public class QuestionService {

    public record UnansweredQuestion(String question, long timesAsked, Instant lastAsked) {
    }

    private static final Logger log = LoggerFactory.getLogger(QuestionService.class);

    private final PassageSearch search;
    private final AnswerWriter writer;
    private final JdbcClient db;

    public QuestionService(PassageSearch search, AnswerWriter writer, JdbcClient db) {
        this.search = search;
        this.writer = writer;
        this.db = db;
    }

    public Answer ask(String question) {
        List<FoundPassage> passages = search.find(question);
        // With nothing to go on, the AI is never called. That costs nothing and leaves no room to make something up.
        Answer answer = passages.isEmpty() ? Answer.notFound() : check(writer.write(question, passages), passages);
        if (!answer.answered()) {
            db.sql("insert into unanswered_questions (question) values (:q)").param("q", question).update();
        }
        return answer;
    }

    /** An answer goes out only if every source it names is a passage that was really handed to the writer. */
    static Answer check(Draft draft, List<FoundPassage> passages) {
        if (!draft.answered()) {
            return Answer.notFound();
        }
        boolean sourcesAreReal = !draft.sources().isEmpty()
                && draft.sources().stream().allMatch(n -> n >= 1 && n <= passages.size());
        if (!sourcesAreReal || draft.text() == null || draft.text().isBlank()) {
            log.warn("Dropped an answer without valid sources. It named {} of {} passages",
                    draft.sources(), passages.size());
            return Answer.notFound();
        }
        return new Answer(true, draft.text().strip(),
                draft.sources().stream().distinct().map(n -> Answer.Source.of(passages.get(n - 1))).toList());
    }

    public List<UnansweredQuestion> unanswered() {
        return db.sql("""
                        select min(question) as question, count(*) as times, max(asked_at) as last_asked
                        from unanswered_questions
                        group by lower(trim(question)) order by times desc, last_asked desc limit 100
                        """)
                .query((row, n) -> new UnansweredQuestion(row.getString("question"), row.getLong("times"),
                        row.getTimestamp("last_asked").toInstant()))
                .list();
    }
}
