package com.sfa.aipoc.controller;

import com.sfa.aipoc.service.ClaudeService;
import com.sfa.aipoc.service.SalesDataService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.Map;

@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
@Slf4j
public class AiQueryController {

    private final SalesDataService salesDataService;
    private final ClaudeService claudeService;

    @PostMapping("/query")
    public ResponseEntity<Map<String, String>> query(@RequestBody Map<String, String> body) {
        String question = body.get("question");

        if (question == null || question.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Question must not be empty"));
        }

        log.info("Received question: {}", question);

        try {
            String salesData = salesDataService.buildSummaryJson();
            String answer = claudeService.askClaude(question, salesData);

            return ResponseEntity.ok(Map.of(
                    "question", question,
                    "answer", answer,
                    "timestamp", Instant.now().toString()
            ));
        } catch (Exception e) {
            log.error("Error processing AI query", e);
            return ResponseEntity.internalServerError().body(Map.of(
                    "question", question,
                    "answer", "Sorry, I could not process your question at this time. Please try again.",
                    "timestamp", Instant.now().toString(),
                    "error", e.getMessage()
            ));
        }
    }
}
