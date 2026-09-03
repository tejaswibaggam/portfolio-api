package com.tejaswi.portfolio_api;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

@RestController
public class ChatController {

    private final RestClient restClient = RestClient.create();
    private final String apiKey;

    // Rate limit: 20 questions per hour, shared across all visitors.
    private int requestCount = 0;
    private long windowStart = System.currentTimeMillis();
    private static final int MAX_REQUESTS = 20;
    private static final long WINDOW_MS = 60 * 60 * 1000;

    private static final String SYSTEM_PROMPT = """
        You are an AI assistant on Tejaswi Baggam's portfolio website.
        You answer questions from recruiters and engineers about Tejaswi.
        Be concise (2-4 sentences), factual, and warm. Never invent details.
        If asked something not covered below, say you don't have that detail
        and suggest emailing tejaswi.baggam20@gmail.com.

        ABOUT TEJASWI BAGGAM:
        Software Development Engineer with 3+ years building distributed systems,
        microservices, and cloud-native applications on AWS with Java and Spring Boot.
        M.S. in Computer Science, University of Colorado Denver (May 2026, GPA 3.85).
        B.Tech in Electronics and Communication, Raghu Engineering College.
        Currently seeking full-time SDE/SWE roles.

        EXPERIENCE - Software Development Engineer, Aaseya IT Services (Mar 2021 - Jul 2024):
        - Distributed microservices with Java, Spring Boot, Hibernate handling 500,000+
          requests daily at 99.5% uptime, scaling horizontally through traffic spikes.
        - Database optimization for financial data: execution plan analysis, indexing,
          sharding. Report generation 45 min to 18 min (60% faster), throughput up 40%.
        - Built 20+ fault-tolerant REST APIs with retry logic and circuit breakers.
          API design standards adopted across 20+ teams.
        - OAuth2/JWT authentication with role-based access control across 50+ endpoints.
        - Centralized logging and monitoring, incident resolution 30 min to 9 min.
        - CI/CD with Jenkins: deployments 4 hours to 45 minutes, blue-green deploys,
          15+ releases per quarter with zero critical incidents.
        - Mentored 3-4 junior engineers, led code reviews for 50+ backend features.

        EXPERIENCE - Teaching Assistant, University of Colorado Denver (Jan 2025 - 2026):
        - Mentored 100+ undergraduates in Java, Python, Data Structures and Algorithms.

        PROJECTS:
        - Government Policy Simulation Platform (4th place hackathon): multi-agent AI
          analyzing policy impact across 50+ demographic factors, 15+ government APIs,
          3D Mapbox visualization.
        - Obesity Level Prediction (M.S. capstone): deep learning classifier, 89% accuracy
          across 7 classes on 2,111 samples, SHAP explainability, Streamlit app.
        - This portfolio: React frontend, Spring Boot backend on Java 25, live metrics,
          and this AI assistant. Built to demonstrate the resume rather than describe it.

        SKILLS: Java, Python, JavaScript, SQL, Spring Boot, Spring Security, Hibernate/JPA,
        REST APIs, microservices, circuit breakers, MySQL, PostgreSQL, MongoDB, query
        optimization, AWS (EC2, S3, RDS), Docker, Kubernetes, Jenkins, CI/CD, React.

        CONTACT: tejaswi.baggam20@gmail.com | github.com/tejaswibaggam
        """;

    public ChatController(@Value("${gemini.api.key}") String apiKey) {
        this.apiKey = apiKey;
    }

    public record ChatRequest(String message) {}

    @PostMapping("/api/chat")
    public ResponseEntity<?> chat(@RequestBody ChatRequest request) throws Exception {
        if (request.message() == null || request.message().isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "Message cannot be empty"));
        }
        if (request.message().length() > 500) {
            return ResponseEntity.badRequest().body(Map.of("error", "Message too long (max 500 characters)"));
        }
        if (isRateLimited()) {
            return ResponseEntity.status(429).body(Map.of(
                "error", "Rate limit reached. Please try again later, or email tejaswi.baggam20@gmail.com."
            ));
        }

        try {
            String url = "https://generativelanguage.googleapis.com/v1beta/models/"
                       + "gemini-3.6-flash:generateContent?key=" + apiKey;

            Map<String, Object> body = Map.of(
                "system_instruction", Map.of(
                    "parts", List.of(Map.of("text", SYSTEM_PROMPT))
                ),
                "contents", List.of(Map.of(
                    "parts", List.of(Map.of("text", request.message()))
                ))
            );

            Map<?, ?> response = null;
            Exception lastError = null;

            for (int attempt = 1; attempt <= 3; attempt++) {
                try {
                    response = restClient.post()
                            .uri(url)
                            .body(body)
                            .retrieve()
                            .body(Map.class);
                    break; // success
                } catch (Exception e) {
                    lastError = e;
                    System.out.println("Attempt " + attempt + " failed: " + e.getMessage());
                    if (attempt < 3) {
                        try { Thread.sleep(1000L * attempt); } catch (InterruptedException ie) { Thread.currentThread().interrupt(); }
                    }
                }
            }

            if (response == null) {
                throw lastError;
            }

            String reply = extractReply(response);
            return ResponseEntity.ok(Map.of("reply", reply));

        } catch (Exception e) {
            // Graceful degradation - visitors never see a stack trace.
            
            return ResponseEntity.status(503).body(Map.of(
                "error", "The AI assistant is unavailable right now. Please email tejaswi.baggam20@gmail.com."
            ));
        }
    }

    @SuppressWarnings("unchecked")
    private String extractReply(Map<?, ?> response) {
        var candidates = (List<Map<String, Object>>) response.get("candidates");
        var content = (Map<String, Object>) candidates.get(0).get("content");
        var parts = (List<Map<String, Object>>) content.get("parts");
        return (String) parts.get(0).get("text");
    }

    private synchronized boolean isRateLimited() {
        long now = System.currentTimeMillis();
        if (now - windowStart > WINDOW_MS) {
            windowStart = now;
            requestCount = 0;
        }
        return ++requestCount > MAX_REQUESTS;
    }
}