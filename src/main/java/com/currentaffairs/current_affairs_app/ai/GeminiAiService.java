
package com.currentaffairs.current_affairs_app.ai;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

@Service
public class GeminiAiService {

    private final RestClient restClient;
    private final String apiKey;
    private final String model;

    private static final int MAX_RETRIES = 1;

    private static final Set<String> ALLOWED_CATEGORIES = Set.of(
            "BANKING_RBI",
            "INSURANCE",
            "ECONOMY_FINANCE",
            "GOVERNMENT_SCHEMES",
            "NATIONAL_AFFAIRS",
            "INTERNATIONAL_AFFAIRS",
            "APPOINTMENTS",
            "AWARDS",
            "REPORTS_INDEXES",
            "SCIENCE_TECHNOLOGY",
            "SPORTS",
            "NOT_RELEVANT"
    );

    public GeminiAiService(
            @Value("${gemini.api.url}") String apiUrl,
            @Value("${gemini.api.key}") String apiKey,
            @Value("${gemini.api.model}") String model) {

        this.restClient = RestClient.builder()
                .baseUrl(apiUrl)
                .build();

        this.apiKey = apiKey;
        this.model = model;
    }

    // --------------------------------------------------
    // GENERAL NEWS SUMMARY
    // --------------------------------------------------

    public String summarizeNews(String title, String content) {

        String prompt = """
                You are an expert Indian current affairs analyst.
                
                Summarize the following news article into exactly
                3 concise bullet points.
                
                Rules:
                1. Use simple, clear English.
                2. Include only facts present in the article.
                3. Do not invent information.
                4. Preserve important names, dates and figures.
                5. Explain why the news matters for India,
                   only when supported by the article.
                6. Each bullet must be a complete sentence.
                7. Never use placeholders or incomplete sentences.
                
                Return exactly 3 bullet points.
                
                Article title:
                %s
                
                Article content:
                %s
                """.formatted(title, content);

        for (int attempt = 0; attempt <= MAX_RETRIES; attempt++) {

            String currentPrompt = prompt;

            if (attempt > 0) {
                currentPrompt += """
                        
                        IMPORTANT: Your previous response was invalid.
                        
                        Generate exactly 3 complete and meaningful
                        bullet points.
                        
                        Every bullet must be a complete sentence
                        ending with punctuation.
                        
                        Do not return placeholders or incomplete text.
                        """;
            }

            String summary = generateContent(currentPrompt, 300);

            if (isValidSummary(summary)) {
                return summary.trim();
            }

            System.out.println(
                    "Invalid summary from Gemini. Attempt: "
                            + (attempt + 1)
            );
        }

        throw new RuntimeException(
                "Gemini failed to generate a valid summary after retry: "
                        + title
        );
    }

    // --------------------------------------------------
    // BANK EXAM NEWS CLASSIFICATION AND SUMMARY
    // --------------------------------------------------

    public String analyzeBankExamNews(String title, String content) {

        String prompt = """
                You are an expert Indian current-affairs analyst
                preparing news for banking and government competitive exams.
                
                Classify the article into EXACTLY ONE category:
                
                BANKING_RBI
                INSURANCE
                ECONOMY_FINANCE
                GOVERNMENT_SCHEMES
                NATIONAL_AFFAIRS
                INTERNATIONAL_AFFAIRS
                APPOINTMENTS
                AWARDS
                REPORTS_INDEXES
                SCIENCE_TECHNOLOGY
                SPORTS
                NOT_RELEVANT
                
                CLASSIFICATION RULES:
                
                1. BANKING_RBI:
                   Use only for RBI, commercial banks, banking regulations,
                   bank loans, NPAs, repo rate, digital banking and payment systems.
                
                2. INSURANCE:
                   Use for IRDAI, insurance companies, insurance policies,
                   premiums, insurance regulations, health insurance and life insurance.
                
                   IMPORTANT:
                   IRDAI-related news MUST be classified as INSURANCE.
                   Do not classify insurance regulations as BANKING_RBI.
                
                3. ECONOMY_FINANCE:
                   Use for GDP, inflation, fiscal policy, taxation,
                   financial markets, trade and general economic developments.
                
                4. GOVERNMENT_SCHEMES:
                   Use for central and state government schemes and initiatives.
                
                5. NATIONAL_AFFAIRS:
                   Use for important Indian government, political,
                   infrastructure and national developments.
                
                6. INTERNATIONAL_AFFAIRS:
                   Use for international relations, foreign governments,
                   global agreements and important international developments.
                
                7. APPOINTMENTS:
                   Use for important appointments and resignations.
                
                8. AWARDS:
                   Use for important awards and honours.
                
                9. REPORTS_INDEXES:
                   Use for reports, rankings, surveys and indexes.
                
                10. SCIENCE_TECHNOLOGY:
                    Use for important scientific and technological developments.
                
                11. SPORTS:
                    Use for important sports events, records and achievements.
                
                If the article is not useful for Indian competitive exams,
                classify it as NOT_RELEVANT.
                
                SUMMARY RULES:
                
                1. Write exactly 3 meaningful bullet points.
                2. Each bullet must contain a complete sentence.
                3. Include important names, dates, figures and organisations
                   when available in the article.
                4. Explain why the news is important for competitive exams.
                5. Never produce placeholders such as "Explain what happened".
                6. Never return incomplete sentences.
                7. Do not invent information absent from the article.
                8. Each bullet must end with proper punctuation.
                
                REQUIRED OUTPUT FORMAT:
                
                CATEGORY: category_name
                SUMMARY:
                - First complete point.
                - Second complete point.
                - Third complete point.
                
                ARTICLE TITLE:
                %s
                
                ARTICLE CONTENT:
                %s
                """.formatted(title, content);

        for (int attempt = 0; attempt <= MAX_RETRIES; attempt++) {

            String currentPrompt = prompt;

            if (attempt > 0) {
                currentPrompt += """
                        
                        IMPORTANT: Your previous response failed validation.
                        
                        Correct the response and return:
                        - Exactly one valid category from the allowed list.
                        - Exactly 3 complete summary bullet points.
                        - Each bullet must be meaningful and end with punctuation.
                        - No placeholders or unfinished sentences.
                        
                        Follow the required output format exactly.
                        """;
            }

            String result = generateContent(currentPrompt, 500);

            if (isValidBankExamResponse(result)) {
                return result.trim();
            }

            System.out.println(
                    "Invalid Gemini analysis. Retrying article: "
                            + title
                            + " | Attempt: "
                            + (attempt + 1)
            );
        }

        throw new RuntimeException(
                "Gemini failed to generate valid bank exam analysis "
                        + "after retry: " + title
        );
    }

    // --------------------------------------------------
    // GEMINI API REQUEST
    // --------------------------------------------------

    private String generateContent(String prompt, int maxTokens) {

        Map<String, Object> requestBody = Map.of(
                "contents", List.of(
                        Map.of(
                                "parts", List.of(
                                        Map.of("text", prompt)
                                )
                        )
                ),
                "generationConfig", Map.of(
                        "temperature", 0.2,
                        "maxOutputTokens", maxTokens
                )
        );

        JsonNode response = restClient.post()
                .uri("/{model}:generateContent", model)
                .header("x-goog-api-key", apiKey)
                .body(requestBody)
                .retrieve()
                .body(JsonNode.class);

        if (response == null) {
            throw new RuntimeException(
                    "Empty response received from Gemini"
            );
        }

        String result = response
                .path("candidates")
                .path(0)
                .path("content")
                .path("parts")
                .path(0)
                .path("text")
                .asText("");

        if (result.isBlank()) {
            throw new RuntimeException(
                    "Gemini returned an empty response: " + response
            );
        }

        return result.trim();
    }

    // --------------------------------------------------
    // BANK EXAM RESPONSE VALIDATION
    // --------------------------------------------------

    private boolean isValidBankExamResponse(String result) {

        if (result == null || result.isBlank()) {
            return false;
        }

        String category = extractCategory(result);
        String summary = extractSummary(result);

        if (category == null
                || !ALLOWED_CATEGORIES.contains(category)) {
            System.out.println("Invalid Gemini category: " + category);
            return false;
        }

        if (!isValidSummary(summary)) {
            System.out.println("Gemini summary validation failed.");
            return false;
        }

        return true;
    }

    private String extractCategory(String result) {

        for (String line : result.split("\\R")) {

            String trimmed = line.trim();

            if (trimmed.toUpperCase().startsWith("CATEGORY:")) {

                return trimmed.substring("CATEGORY:".length())
                        .trim()
                        .toUpperCase();
            }
        }

        return null;
    }

    private String extractSummary(String result) {

        String[] sections = result.split(
                "(?im)^\\s*SUMMARY\\s*:\\s*$",
                2
        );

        if (sections.length < 2) {
            return "";
        }

        return sections[1].trim();
    }

    // --------------------------------------------------
    // SUMMARY VALIDATION
    // --------------------------------------------------

    private boolean isValidSummary(String summary) {

        if (summary == null || summary.isBlank()) {
            return false;
        }

        String[] lines = summary.split("\\r?\\n");

        int bulletCount = 0;

        for (String line : lines) {

            String cleaned = line
                    .replaceFirst("^\\s*[-*•]\\s*", "")
                    .trim();

            if (cleaned.isBlank()) {
                continue;
            }

            // Ignore a SUMMARY heading if present.
            if (cleaned.equalsIgnoreCase("SUMMARY:")) {
                continue;
            }

            // Every summary point must be a bullet.
            if (!line.trim().matches("^(?:[-*•]|\\d+[.)])\\s*.+")) {
                return false;
            }

            if (cleaned.length() < 25) {
                return false;
            }

            String lower = cleaned.toLowerCase();

            if (lower.contains("explain what happened")
                    || lower.contains("summary unavailable")
                    || lower.contains("to be added")) {
                return false;
            }

            bulletCount++;
        }

        return bulletCount == 3;
    }
}
