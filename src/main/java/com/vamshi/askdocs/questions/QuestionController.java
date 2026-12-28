package com.vamshi.askdocs.questions;

import com.vamshi.askdocs.AdminOnly;
import com.vamshi.askdocs.answers.AnswerWriterException;
import com.vamshi.askdocs.questions.QuestionService.UnansweredQuestion;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/questions")
class QuestionController {

    private static final Logger log = LoggerFactory.getLogger(QuestionController.class);

    record AskRequest(@NotBlank @Size(max = 500) String question) {
    }

    private final QuestionService questions;

    QuestionController(QuestionService questions) {
        this.questions = questions;
    }

    @PostMapping
    Answer ask(@Valid @RequestBody AskRequest request) {
        return questions.ask(request.question());
    }

    @AdminOnly
    @GetMapping("/unanswered")
    List<UnansweredQuestion> unanswered() {
        return questions.unanswered();
    }

    @ExceptionHandler
    ProblemDetail aiUnavailable(AnswerWriterException e) {
        log.warn("The AI provider failed", e);
        return ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE,
                "The answer service is not available right now. Please try again");
    }
}
