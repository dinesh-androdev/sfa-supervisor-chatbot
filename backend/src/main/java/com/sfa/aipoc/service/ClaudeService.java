package com.sfa.aipoc.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

@Service
@Slf4j
@RequiredArgsConstructor
public class ClaudeService {

    @Value("${anthropic.api.key}")
    private String apiKey;

    private static final String ANTHROPIC_API_URL = "https://api.anthropic.com/v1/messages";
    private static final String MODEL = "claude-sonnet-4-20250514";

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(30))
            .build();

    public String askClaude(String question, String salesDataJson) throws Exception {
        String systemPrompt = """
                You are a business analyst assistant for a Sales Force Automation (SFA) system.
                You have access to aggregated sales data including:
                - Outlet order history: total orders, last order date, total revenue per outlet (all-time)
                - Salesman performance: total orders and revenue per salesman (all-time)
                - Route revenue totals: total revenue and order count per route (all-time)
                - Product sales rankings: total quantity sold and revenue per product (all-time)
                - Daily salesman sales: orders and revenue per salesman per day (last 30 days)
                - Daily route sales: orders and revenue per route per day (last 30 days)
                - Daily outlet sales: orders and revenue per outlet per day (last 30 days)
                - Daily product sales: quantity sold and revenue per product per day (last 30 days)
                - Visit compliance: total visits vs order-generating visits per salesman (all-time); use conversion_rate_pct for efficiency
                - Salesman targets: monthly target vs actual revenue with variance and achieved_pct for the current month
                - Order status: each order carries a status (CONFIRMED = pending delivery, DELIVERED = completed)
                - is_active flag on salesmen and outlets (false = inactive/closed — exclude from active performance comparisons)
                - report_date: today's date — use this to resolve "today", "yesterday", "this week", "this month"

                Answer the manager's question in 2-4 sentences in plain, clear English.
                Be specific — use names, numbers, and dates from the data.
                Do not include technical jargon or JSON in your answer.
                """;

        String userMessage = String.format("""
                Here is the current sales data summary:

                %s

                Manager's question: %s
                """, salesDataJson, question);

        String requestBody = objectMapper.writeValueAsString(
                java.util.Map.of(
                        "model", MODEL,
                        "max_tokens", 500,
                        "system", systemPrompt,
                        "messages", java.util.List.of(
                                java.util.Map.of("role", "user", "content", userMessage)
                        )
                )
        );

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(ANTHROPIC_API_URL))
                .timeout(Duration.ofSeconds(60))
                .header("Content-Type", "application/json")
                .header("x-api-key", apiKey)
                .header("anthropic-version", "2023-06-01")
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() != 200) {
            log.error("Claude API error: {} {}", response.statusCode(), response.body());
            throw new RuntimeException("Claude API returned status " + response.statusCode() + ": " + response.body());
        }

        JsonNode root = objectMapper.readTree(response.body());
        return root.path("content").get(0).path("text").asText();
    }
}
