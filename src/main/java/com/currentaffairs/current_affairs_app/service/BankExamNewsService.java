
package com.currentaffairs.current_affairs_app.service;

import com.currentaffairs.current_affairs_app.ai.GeminiAiService;
import com.currentaffairs.current_affairs_app.entity.News;
import com.currentaffairs.current_affairs_app.repository.NewsRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import tools.jackson.databind.JsonNode;

import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@Service
public class BankExamNewsService {

    private static final ZoneId INDIA_ZONE =
            ZoneId.of("Asia/Kolkata");
    private static final int PAGE_SIZE = 50;
    private static final int MAX_PAGES = 2;
    private static final List<String> BANK_EXAM_CATEGORIES = List.of(
            "BANKING_RBI",
            "ECONOMY_FINANCE",
            "GOVERNMENT_SCHEMES",
            "NATIONAL_AFFAIRS",
            "INTERNATIONAL_AFFAIRS",
            "APPOINTMENTS",
            "AWARDS",
            "REPORTS_INDEXES",
            "SCIENCE_TECHNOLOGY",
            "INSURANCE",
            "SPORTS"
    );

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
        LocalDate yesterday = today.minusDays(1);
        Instant from = yesterday.atStartOfDay(INDIA_ZONE).toInstant();
        Instant to = today.plusDays(1).atStartOfDay(INDIA_ZONE)
                .toInstant().minusNanos(1);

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

        List<News> newsList = new ArrayList<>();
        Set<String> processedUrls = new HashSet<>();
        int saved = 0;
        int totalResults = 0;
        int totalReceived = 0;
        int skippedOld = 0;
        int skippedDuplicate = 0;
        int skippedInvalid = 0;
        int skippedIrrelevant = 0;
        int failed = 0;

        for (int page = 1; page <= MAX_PAGES; page++) {
            int currentPage = page;
            JsonNode response = restClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/everything")
                            .queryParam("q", "India OR Indian")
                            .queryParam("language", "en")
                            .queryParam("domains", domains)
                            .queryParam("from", from.toString())
                            .queryParam("to", to.toString())
                            .queryParam("sortBy", "publishedAt")
                            .queryParam("pageSize", PAGE_SIZE)
                            .queryParam("page", currentPage)
                            .build())
                    .header("X-Api-Key", apiKey)
                    .retrieve()
                    .body(JsonNode.class);

            if (response == null ||
                    !"ok".equals(response.path("status").asText())) {
                throw new RuntimeException(
                        "Failed to fetch bank exam news from NewsAPI, page: "
                                + currentPage);
            }

            totalResults = response.path("totalResults").asInt();
            JsonNode articles = response.path("articles");
            if (!articles.isArray()) {
                throw new RuntimeException(
                        "NewsAPI returned an invalid articles list, page: "
                                + currentPage);
            }
            if (articles.isEmpty()) {
                break;
            }

            totalReceived += articles.size();
            for (JsonNode article : articles) {

                String title = article.path("title").asText("");
                String url = article.path("url").asText("");
                String source = article.path("source")
                        .path("name").asText("Unknown");
                String publishedAt = article.path("publishedAt").asText("");
                if (title.isBlank() || url.isBlank() || publishedAt.isBlank()) {
                    skippedInvalid++;
                    continue;
                }

                LocalDate publishedDate;
                try {
                    publishedDate = OffsetDateTime.parse(publishedAt)
                            .atZoneSameInstant(INDIA_ZONE)
                            .toLocalDate();
                } catch (DateTimeParseException e) {
                    skippedInvalid++;
                    continue;
                }

                if (publishedDate.isBefore(yesterday) ||
                        publishedDate.isAfter(today)) {
                    skippedOld++;
                    continue;
                }

                if (!processedUrls.add(url) ||
                        newsRepository.existsByUrl(url)) {
                    skippedDuplicate++;
                    continue;
                }

                String description = article.path("description").asText("");
                String newsApiContent = article.path("content").asText("");
                String content = description.isBlank()
                        ? newsApiContent
                        : description;
                if (content.isBlank()) {
                    content = title;
                }

                try {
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

                    News news = News.builder()
                            .title(title)
                            .content(content)
                            .summary(summary)
                            .source(source)
                            .category(category)
                            .publishedDate(publishedDate)
                            .url(url)
                            .build();

                    newsList.add(news);
                    saved++;
                } catch (Exception e) {
                    failed++;
                    System.err.println(
                            "Bank exam article failed: " + title + " | "
                                    + e.getMessage());
                }
            }

            if (page * PAGE_SIZE >= totalResults ||
                    articles.size() < PAGE_SIZE) {
                break;
            }
        }

        if (!newsList.isEmpty()) {
            saved = newsRepository.saveAll(newsList).size();
        }

        System.out.println("======= BANK EXAM NEWS REPORT =======");
        System.out.println("Total API results: " + totalResults);
        System.out.println("Total received: " + totalReceived);
        System.out.println("Saved: " + saved);
        System.out.println("Old articles skipped: " + skippedOld);
        System.out.println("Duplicates skipped: " + skippedDuplicate);
        System.out.println("Invalid articles skipped: " + skippedInvalid);
        System.out.println("Irrelevant articles skipped: " + skippedIrrelevant);
        System.out.println("Failed: " + failed);
        System.out.println("=====================================");

        return saved;
    }

    public List<News> getYesterdayNews() {
        LocalDate yesterday = LocalDate.now(INDIA_ZONE).minusDays(1);
        return newsRepository.findBankExamNewsBetween(
                BANK_EXAM_CATEGORIES, yesterday, yesterday);
    }

    public List<News> getTodayNews() {
        LocalDate today = LocalDate.now(INDIA_ZONE);
        return newsRepository.findBankExamNewsBetween(
                BANK_EXAM_CATEGORIES, today, today);
    }

    public List<News> getNewsForLastDays(int days) {
        LocalDate today = LocalDate.now(INDIA_ZONE);
        return newsRepository.findBankExamNewsBetween(
                BANK_EXAM_CATEGORIES, today.minusDays(days - 1L), today);
    }

    public List<News> getNewsByCategory(String category) {
        String normalizedCategory = category.trim().toUpperCase();
        if (!BANK_EXAM_CATEGORIES.contains(normalizedCategory)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Unsupported bank exam category: " + category);
        }
        return newsRepository.findBankExamNewsByCategory(
                BANK_EXAM_CATEGORIES, normalizedCategory);
    }

    public List<News> searchNews(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Search keyword must not be blank");
        }
        return newsRepository.searchBankExamNews(
                BANK_EXAM_CATEGORIES, keyword.trim());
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
