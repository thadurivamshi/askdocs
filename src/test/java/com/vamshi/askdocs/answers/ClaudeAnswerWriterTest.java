package com.vamshi.askdocs.answers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.sun.net.httpserver.HttpServer;
import com.vamshi.askdocs.answers.AnswerWriter.Draft;
import com.vamshi.askdocs.questions.FoundPassage;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Runs the real client against a stand-in server, so the request and every kind of reply are checked without a key. */
class ClaudeAnswerWriterTest {

    private static final List<FoundPassage> PASSAGES =
            List.of(new FoundPassage("policy.md", null, "Refunds", "Refunds take five days.", 0.9));

    private HttpServer server;
    private ClaudeAnswerWriter writer;
    private volatile int status = 200;
    private volatile String reply;
    private volatile String received;

    @BeforeEach
    void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/v1/messages", exchange -> {
            received = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            byte[] body = reply.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("content-type", "application/json");
            exchange.sendResponseHeaders(status, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
        writer = new ClaudeAnswerWriter(AnthropicOkHttpClient.builder()
                .apiKey("not-a-real-key").baseUrl("http://127.0.0.1:" + server.getAddress().getPort())
                .maxRetries(0).build(), "test-model");
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    @Test
    void sendsThePassagesAndReadsTheAnswer() {
        reply = message("end_turn", "{\\\"answered\\\":true,\\\"text\\\":\\\"Five days.\\\",\\\"sources\\\":[1]}");

        Draft draft = writer.write("How long do refunds take?", PASSAGES);

        assertThat(draft).isEqualTo(new Draft(true, "Five days.", List.of(1)));
        assertThat(received).contains("\"model\":\"test-model\"", "Refunds take five days.",
                "Question: How long do refunds take?", "json_schema");
    }

    @Test
    void treatsARefusalAsNoAnswer() {
        reply = message("refusal", "");

        assertThat(writer.write("How long do refunds take?", PASSAGES).answered()).isFalse();
    }

    @Test
    void reportsACutOffReplyAndAServerErrorAsUnavailable() {
        reply = message("max_tokens", "{\\\"answered\\\":tr");
        assertThatThrownBy(() -> writer.write("q", PASSAGES)).isInstanceOf(AnswerWriterException.class);

        status = 529;
        reply = "{\"type\":\"error\",\"error\":{\"type\":\"overloaded_error\",\"message\":\"Overloaded\"}}";
        assertThatThrownBy(() -> writer.write("q", PASSAGES)).isInstanceOf(AnswerWriterException.class);
    }

    private static String message(String stopReason, String text) {
        return """
                {"id":"msg_1","type":"message","role":"assistant","model":"test-model",
                 "content":[{"type":"text","text":"%s"}],"stop_reason":"%s","stop_sequence":null,
                 "usage":{"input_tokens":1,"output_tokens":1}}""".formatted(text, stopReason);
    }
}
