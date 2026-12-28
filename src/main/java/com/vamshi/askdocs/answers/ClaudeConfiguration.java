package com.vamshi.askdocs.answers;

import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import com.vamshi.askdocs.AskDocsProperties;
import java.time.Duration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.Assert;

@Configuration
@ConditionalOnProperty(name = "askdocs.answers.provider", havingValue = "claude")
class ClaudeConfiguration {

    @Bean
    AnswerWriter claudeAnswerWriter(AskDocsProperties properties) {
        String model = properties.answers().claudeModel();
        Assert.hasText(model, "Set ANTHROPIC_MODEL to the model that should write the answers");
        // Reads ANTHROPIC_API_KEY from the environment, so the key is never in the code or the settings file.
        return new ClaudeAnswerWriter(
                AnthropicOkHttpClient.builder().fromEnv().timeout(Duration.ofSeconds(60)).build(), model);
    }
}
