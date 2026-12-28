package com.vamshi.askdocs;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

@PostgresTest
@Transactional
class AskDocsApiTest {

    @Autowired
    MockMvc http;

    @Test
    void answersFromMarkdownAndNamesTheSection() throws Exception {
        ask("How late can I cancel and still get a full refund?")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answered").value(true))
                .andExpect(jsonPath("$.text", containsString("48 hours")))
                .andExpect(jsonPath("$.sources[0].document").value("booking-policy.md"))
                .andExpect(jsonPath("$.sources[0].heading").value("Cancelling a trip"));
    }

    @Test
    void answersFromAPdfAndNamesThePage() throws Exception {
        ask("When is a life jacket retired?")
                .andExpect(jsonPath("$.text", containsString("five years")))
                .andExpect(jsonPath("$.sources[0].document").value("gear-care-guide.pdf"))
                .andExpect(jsonPath("$.sources[0].page").value(2));
    }

    @Test
    void saysSoWhenTheDocumentsDoNotCoverTheQuestionAndRemembersIt() throws Exception {
        ask("Do you sell gift vouchers?")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answered").value(false))
                .andExpect(jsonPath("$.sources", hasSize(0)));
        ask("do you sell gift vouchers? ");

        http.perform(get("/api/questions/unanswered").header("X-Admin-Key", "test-key"))
                .andExpect(jsonPath("$[0].question", containsString("gift vouchers")))
                .andExpect(jsonPath("$[0].timesAsked").value(2));
    }

    @Test
    void aNewVersionOfADocumentReplacesTheOldOne() throws Exception {
        upload("prices.txt", "A sunset tour costs 40 dollars.").andExpect(status().isCreated());
        upload("prices.txt", "A sunset tour costs 45 dollars.").andExpect(status().isCreated());

        ask("What does a sunset tour cost?")
                .andExpect(jsonPath("$.text", containsString("45 dollars")))
                .andExpect(jsonPath("$.sources", hasSize(1)));
    }

    @Test
    void aDeletedDocumentIsNoLongerUsed() throws Exception {
        String created = upload("prices.txt", "A sunset tour costs 40 dollars.")
                .andReturn().getResponse().getContentAsString();
        int id = JsonPath.read(created, "$.id");

        http.perform(delete("/api/documents/" + id).header("X-Admin-Key", "test-key"))
                .andExpect(status().isNoContent());
        http.perform(delete("/api/documents/" + id).header("X-Admin-Key", "test-key"))
                .andExpect(status().isNotFound());
        http.perform(get("/api/documents")).andExpect(jsonPath("$[*].name", not(hasItem("prices.txt"))));
        ask("What does a sunset tour cost?").andExpect(jsonPath("$.answered").value(false));
    }

    @Test
    void changingDocumentsAndReadingQuestionsNeedTheAdminKey() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "a.txt", "text/plain", "text".getBytes());
        http.perform(multipart("/api/documents").file(file)).andExpect(status().isUnauthorized());
        http.perform(multipart("/api/documents").file(file).header("X-Admin-Key", "wrong"))
                .andExpect(status().isUnauthorized());
        http.perform(delete("/api/documents/1")).andExpect(status().isUnauthorized());
        http.perform(get("/api/questions/unanswered")).andExpect(status().isUnauthorized());
        http.perform(get("/api/documents")).andExpect(status().isOk());
    }

    @Test
    void refusesBadInputWithAClearReason() throws Exception {
        ask("  ").andExpect(status().isBadRequest());
        ask("a".repeat(501)).andExpect(status().isBadRequest());
        ask("???").andExpect(status().isOk()).andExpect(jsonPath("$.answered").value(false));
        ask("'; drop table passages; --").andExpect(status().isOk());
        upload("photo.png", "x").andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.detail", containsString(".pdf, .md and .txt")));
        upload("broken.pdf", "not a pdf").andExpect(status().isUnprocessableContent());
        upload("empty.txt", "  ").andExpect(status().isUnprocessableContent());
        http.perform(get("/api/documents")).andExpect(jsonPath("$", hasSize(3)));
    }

    private ResultActions ask(String question) throws Exception {
        String json = "{\"question\": \"%s\"}".formatted(question);
        return http.perform(post("/api/questions").contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private ResultActions upload(String name, String text) throws Exception {
        return http.perform(multipart("/api/documents")
                .file(new MockMultipartFile("file", name, null, text.getBytes()))
                .header("X-Admin-Key", "test-key"));
    }
}
