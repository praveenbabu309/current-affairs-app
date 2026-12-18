
package com.currentaffairs.current_affairs_app.controller;

import com.currentaffairs.current_affairs_app.service.BankExamNewsService;
import com.currentaffairs.current_affairs_app.service.NewsService;
import com.currentaffairs.current_affairs_app.entity.News;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/news")
@Tag(name = "News", description = "Fetch and browse current-affairs news")
public class NewsController {

    private final NewsService newsService;

    private final BankExamNewsService bankExamNewsService;
    public NewsController(NewsService newsService, BankExamNewsService bankExamNewsService) {
        this.newsService = newsService;
        this.bankExamNewsService = bankExamNewsService;
    }

    @PostMapping("/fetch")
    @Operation(summary = "Fetch general news")
    public Map<String, Object> fetchNews() {

        int count = newsService.fetchAndSaveNews();

        return Map.of(
                "message", "News fetched successfully",
                "articlesSaved", count
        );
    }

    @PostMapping("/fetch/bank-exam")
    @Operation(summary = "Fetch and classify bank-exam news")
    public Map<String, Object> fetchBankExamNews() {

        int saved = bankExamNewsService.fetchAndSaveBankExamNews();

        return Map.of(
                "message", "Bank exam news fetched successfully",
                "articlesSaved", saved
        );
    }

    @GetMapping("/bank-exam/yesterday")
    @Operation(summary = "Get yesterday's bank-exam news")
    public List<News> getYesterdayBankExamNews() {
        return bankExamNewsService.getYesterdayNews();
    }

    @GetMapping("/bank-exam/today")
    @Operation(summary = "Get today's bank-exam news")
    public List<News> getTodayBankExamNews() {
        return bankExamNewsService.getTodayNews();
    }

    @GetMapping("/bank-exam/week")
    @Operation(summary = "Get bank-exam news from the last 7 days")
    public List<News> getBankExamNewsForLastWeek() {
        return bankExamNewsService.getNewsForLastDays(7);
    }

    @GetMapping("/bank-exam/month")
    @Operation(summary = "Get bank-exam news from the last 30 days")
    public List<News> getBankExamNewsForLastMonth() {
        return bankExamNewsService.getNewsForLastDays(30);
    }

    @GetMapping("/bank-exam/category/{category}")
    @Operation(summary = "Get bank-exam news by category")
    public List<News> getBankExamNewsByCategory(
            @PathVariable String category) {
        return bankExamNewsService.getNewsByCategory(category);
    }

    @GetMapping("/bank-exam/search")
    @Operation(summary = "Search bank-exam news")
    public List<News> searchBankExamNews(
            @RequestParam String keyword) {
        return bankExamNewsService.searchNews(keyword);
    }
}
