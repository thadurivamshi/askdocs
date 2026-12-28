package com.vamshi.askdocs;

import com.vamshi.askdocs.documents.DocumentService;
import java.io.IOException;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.ResourcePatternResolver;
import org.springframework.stereotype.Component;

/** Fills an empty database with the made-up sample documents, so there is something to ask about. */
@Component
@ConditionalOnProperty(name = "askdocs.load-samples", havingValue = "true")
class SampleDocuments implements ApplicationRunner {

    private final DocumentService documents;
    private final ResourcePatternResolver resources;

    SampleDocuments(DocumentService documents, ResourcePatternResolver resources) {
        this.documents = documents;
        this.resources = resources;
    }

    @Override
    public void run(ApplicationArguments args) throws IOException {
        if (!documents.list().isEmpty()) {
            return;
        }
        for (Resource sample : resources.getResources("classpath:samples/*")) {
            documents.add(sample.getFilename(), sample.getContentAsByteArray());
        }
    }
}
