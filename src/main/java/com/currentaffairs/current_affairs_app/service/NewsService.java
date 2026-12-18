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

@Service
public class NewsService {

    private static final ZoneId INDIA_ZONE = ZoneId.of("Asia/Kolkata");
    private static final int PAGE_SIZE = 5;
    private static final int MAX_PAGES = 1;
    private final GeminiAiService geminiAiService;
    private final NewsRepository newsRepository;
    private final RestClient restClient;
    private final String apiKey;

    public NewsService(
            GeminiAiService geminiAiService,
            NewsRepository newsRepository,
            @Value("${news.api.url}") String apiUrl,
            @Value("${news.api.key}") String apiKey) {

        this.geminiAiService = geminiAiService;
        this.newsRepository = newsRepository;
        this.restClient = RestClient.builder()
                .baseUrl(apiUrl)
                .build();
        this.apiKey = apiKey;
    }

    public int fetchAndSaveNews() {
        return fetchAndSaveNewsArticles().size();
    }

    public List<News> fetchAndSaveNewsArticles() {

        String indianNewsDomains = String.join(",",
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

        LocalDate today = LocalDate.now(INDIA_ZONE);
        LocalDate yesterday = today.minusDays(1);

        // Yesterday 00:00 IST to end of today IST
        Instant from = yesterday
                .atStartOfDay(INDIA_ZONE)
                .toInstant();

        Instant to = today.plusDays(1)
                .atStartOfDay(INDIA_ZONE)
                .toInstant()
                .minusNanos(1);

        System.out.println("========== NEWS FETCH START ==========");
        System.out.println("From UTC: " + from);
        System.out.println("To UTC: " + to);

        List<News> newsList = new ArrayList<>();
        Set<String> processedUrls = new HashSet<>();

        int totalReceived = 0;
        int skippedOld = 0;
        int skippedDuplicate = 0;
        int skippedInvalid = 0;
        int accepted = 0;

        int page = 1;
        int totalResults = 0;

        while (page <= MAX_PAGES) {

            final int currentPage = page;

            JsonNode response = restClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/everything")
                            .queryParam("q", "India OR Indian")
                            .queryParam("language", "en")
                            .queryParam("domains", indianNewsDomains)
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
                        "Failed to fetch news from NewsAPI, page: " + page
                );
            }

            totalResults = response.path("totalResults").asInt();
            JsonNode articles = response.path("articles");

            if (!articles.isArray() || articles.isEmpty()) {
                break;
            }

            System.out.println(
                    "Fetching page: " + page +
                            " | Articles: " + articles.size() +
                            " | Total available: " + totalResults
            );

            totalReceived += articles.size();

            for (JsonNode article : articles) {

                String title = article.path("title").asText("");
                String url = article.path("url").asText("");
                String publishedAt = article.path("publishedAt").asText("");

                // Validate required fields
                if (title.isBlank() ||
                        url.isBlank() ||
                        publishedAt.isBlank()) {

                    skippedInvalid++;
                    continue;
                }

                LocalDate publishedDate;

                try {
                    publishedDate = OffsetDateTime
                            .parse(publishedAt)
                            .atZoneSameInstant(INDIA_ZONE)
                            .toLocalDate();

                } catch (DateTimeParseException e) {

                    skippedInvalid++;

                    System.out.println(
                            "Skipping invalid date: " + title
                    );

                    continue;
                }

                // Accept yesterday and today
                if (publishedDate.isBefore(yesterday) ||
                        publishedDate.isAfter(today)) {

                    skippedOld++;

                    System.out.println(
                            "Skipping outside date range: " +
                                    title +
                                    " | Published IST: " + publishedDate
                    );

                    continue;
                }

                // Avoid duplicate articles
                if (processedUrls.contains(url) ||
                        newsRepository.existsByUrl(url)) {

                    skippedDuplicate++;

                    System.out.println(
                            "Skipping duplicate: " + title
                    );

                    continue;
                }

                processedUrls.add(url);

                String source = article.path("source")
                        .path("name")
                        .asText("Unknown");

                String description = article.path("description")
                        .asText("");

                String newsApiContent = article.path("content")
                        .asText("");

                // Prefer description, fallback to NewsAPI content
                String content = description.isBlank()
                        ? newsApiContent
                        : description;

                if (content.isBlank()) {
                    content = title;
                }

                String summary = "";

                try {

                    summary = geminiAiService
                            .summarizeNews(title, content);

                    System.out.println(
                            "AI summary generated: " + title
                    );

                } catch (Exception e) {

                    System.err.println(
                            "AI summary failed: " +
                                    title +
                                    " | " + e.getMessage()
                    );
                }

                News news = News.builder()
                        .title(title)
                        .url(url)
                        .content(content)
                        .summary(summary)
                        .source(source)
                        .category("general")
                        .publishedDate(publishedDate)
                        .build();

                newsList.add(news);
                accepted++;

                System.out.println(
                        "Accepted: " +
                                title +
                                " | Published IST: " + publishedDate
                );
            }

            // Stop when all available results have been fetched
            if (page * PAGE_SIZE >= totalResults ||
                    articles.size() < PAGE_SIZE) {
                break;
            }

            page++;
        }

        // Save all accepted news
        if (!newsList.isEmpty()) {
            newsList = newsRepository.saveAll(newsList);
        }

        System.out.println();
        System.out.println("========== FETCH REPORT ==========");
        System.out.println("Total API results: " + totalResults);
        System.out.println("Total received: " + totalReceived);
        System.out.println("Skipped outside date range: " + skippedOld);
        System.out.println("Skipped duplicates: " + skippedDuplicate);
        System.out.println("Skipped invalid: " + skippedInvalid);
        System.out.println("Accepted: " + accepted);
        System.out.println("Saved: " + newsList.size());
        System.out.println("==================================");

        return newsList;
    }
}