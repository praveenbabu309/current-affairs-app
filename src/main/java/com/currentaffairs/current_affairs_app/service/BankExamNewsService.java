
package com.currentaffairs.current_affairs_app.service;

import com.currentaffairs.current_affairs_app.ai.GeminiAiService;
import com.currentaffairs.current_affairs_app.entity.News;
import com.currentaffairs.current_affairs_app.repository.NewsRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import tools.jackson.databind.JsonNode;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.Map;

@Service
public class BankExamNewsService {

    private static final ZoneId INDIA_ZONE =
            ZoneId.of("Asia/Kolkata");

    private final NewsRepository newsRepository;
    private final GeminiAiService geminiAiService;
    private final RestClient restClient;
    private final String apiKey;

    public BankExamNewsService(
            NewsRepository newsRepository,
            GeminiAiService geminiAiService,
            @Value("${news.api.url}") String apiUrl,
            @Value("${news.api.key}") String apiKey) {

        this.newsRepository = newsRepository;
        this.geminiAiService = geminiAiService;
        this.restClient = RestClient.builder()
                .baseUrl(apiUrl)
                .build();
        this.apiKey = apiKey;
    }

    public int fetchAndSaveBankExamNews() {

        LocalDate today = LocalDate.now(INDIA_ZONE);

        String domains = String.join(",",
                "thehindu.com",
                "indianexpress.com",
                "hindustantimes.com",
                "timesofindia.indiatimes.com",
                "ndtv.com",
                "deccanherald.com",
                "newindianexpress.com",
                "business-standard.com",
                "livemint.com",
                "pib.gov.in",
                "theprint.in"
        );

        JsonNode response = restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/everything")
                        .queryParam("q", "India OR Indian")
                        .queryParam("language", "en")
                        .queryParam("domains", domains)
                        .queryParam("from", today.minusDays(1))
                        .queryParam("to", today.plusDays(1))
                        .queryParam("sortBy", "publishedAt")
                        .queryParam("pageSize", 50)
                        .build())
                .header("X-Api-Key", apiKey)
                .retrieve()
                .body(JsonNode.class);

        if (response == null) {
            throw new RuntimeException("NewsAPI returned an empty response");
        }

        JsonNode articles = response.path("articles");

        int saved = 0;
        int skippedOld = 0;
        int skippedDuplicate = 0;
        int skippedIrrelevant = 0;
        int failed = 0;

        for (JsonNode article : articles) {

            try {
                String title = article.path("title").asText("");
                String url = article.path("url").asText("");
                String source = article.path("source")
                        .path("name").asText("Unknown");

                String publishedAt =
                        article.path("publishedAt").asText("");

                String content = article.path("content").asText("");

                if (content.isBlank()) {
                    content = article.path("description").asText("");
                }

                if (title.isBlank() || url.isBlank() || content.isBlank()) {
                    continue;
                }

                if (!isPublishedYesterday(publishedAt)) {
                    skippedOld++;
                    continue;
                }

                if (newsRepository.existsByUrl(url)) {
                    skippedDuplicate++;
                    continue;
                }

                String analysis =
                        geminiAiService.analyzeBankExamNews(title, content);

                String[] parts = analysis.split("\\R", 2);

                if (parts.length < 2 ||
                        !parts[0].trim().startsWith("CATEGORY:")) {
                    failed++;
                    continue;
                }

                String category = parts[0]
                        .replace("CATEGORY:", "")
                        .trim()
                        .toUpperCase();

                String summary = parts[1]
                        .replaceFirst("(?i)^\\s*SUMMARY\\s*:\\s*", "")
                        .trim();

                if ("NOT_RELEVANT".equals(category) ||
                        !isValidCategory(category) ||
                        summary.isBlank()) {
                    skippedIrrelevant++;
                    continue;
                }

                LocalDate publishedDate =
                        OffsetDateTime.parse(publishedAt)
                                .atZoneSameInstant(INDIA_ZONE)
                                .toLocalDate();

                News news = News.builder()
                        .title(title)
                        .content(content)
                        .summary(summary)
                        .source(source)
                        .category(category)
                        .publishedDate(publishedDate)
                        .url(url)
                        .build();

                newsRepository.save(news);
                saved++;

                System.out.println(
                        "Bank exam news saved: " + title +
                                " | Category: " + category);

            } catch (Exception e) {
                failed++;
                System.err.println(
                        "Bank exam article failed: " + e.getMessage());
            }
        }

        System.out.println("======= BANK EXAM NEWS REPORT =======");
        System.out.println("Saved: " + saved);
        System.out.println("Old articles skipped: " + skippedOld);
        System.out.println("Duplicates skipped: " + skippedDuplicate);
        System.out.println("Irrelevant articles skipped: " + skippedIrrelevant);
        System.out.println("Failed: " + failed);
        System.out.println("=====================================");

        return saved;
    }


    private boolean isPublishedYesterday(String publishedAt) {

        if (publishedAt == null || publishedAt.isBlank()) {
            return false;
        }

        LocalDate articleDate = OffsetDateTime
                .parse(publishedAt)
                .atZoneSameInstant(ZoneId.of("Asia/Kolkata"))
                .toLocalDate();

        LocalDate yesterday = LocalDate.now(
                ZoneId.of("Asia/Kolkata")
        ).minusDays(1);

        return articleDate.equals(yesterday);
    }


    private boolean isValidCategory(String category) {

        return switch (category) {
            case "BANKING_RBI",
                 "ECONOMY_FINANCE",
                 "GOVERNMENT_SCHEMES",
                 "NATIONAL_AFFAIRS",
                 "INTERNATIONAL_AFFAIRS",
                 "APPOINTMENTS",
                 "AWARDS",
                 "REPORTS_INDEXES",
                 "SCIENCE_TECHNOLOGY",
                 "INSURANCE",
                 "SPORTS" -> true;
            default -> false;
        };
    }
}
