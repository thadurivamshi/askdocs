package com.vamshi.askdocs.documents;

import java.sql.Types;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DocumentService {

    public record DocumentSummary(long id, String name, int passages, Instant uploadedAt) {
    }

    private final DocumentReader reader;
    private final JdbcClient db;
    private final JdbcTemplate batch;

    public DocumentService(DocumentReader reader, JdbcClient db, JdbcTemplate batch) {
        this.reader = reader;
        this.db = db;
        this.batch = batch;
    }

    /** Uploading a file under a name that already exists replaces the old version, so answers never mix the two. */
    @Transactional
    public DocumentSummary add(String name, byte[] content) {
        List<Passage> passages = reader.read(name, content);

        db.sql("delete from documents where name = :name").param("name", name).update();
        long id = db.sql("insert into documents (name) values (:name) returning id")
                .param("name", name).query(Long.class).single();

        List<Object[]> rows = new ArrayList<>();
        for (int i = 0; i < passages.size(); i++) {
            Passage p = passages.get(i);
            rows.add(new Object[] {id, i, p.page(), p.heading(), p.body()});
        }
        batch.batchUpdate("insert into passages (document_id, position, page, heading, body) values (?, ?, ?, ?, ?)",
                rows, new int[] {Types.BIGINT, Types.INTEGER, Types.INTEGER,
                        Types.VARCHAR, Types.VARCHAR});

        return list().stream().filter(d -> d.id() == id).findFirst().orElseThrow();
    }

    public List<DocumentSummary> list() {
        return db.sql("""
                        select d.id, d.name, count(p.id) as passages, d.uploaded_at
                        from documents d join passages p on p.document_id = d.id
                        group by d.id order by d.name
                        """)
                .query((row, n) -> new DocumentSummary(row.getLong("id"), row.getString("name"),
                        row.getInt("passages"), row.getTimestamp("uploaded_at").toInstant()))
                .list();
    }

    public boolean delete(long id) {
        return db.sql("delete from documents where id = :id").param("id", id).update() > 0;
    }
}
