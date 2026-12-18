
package com.currentaffairs.current_affairs_app.controller;

import com.currentaffairs.current_affairs_app.service.BankExamNewsService;
import com.currentaffairs.current_affairs_app.service.NewsService;
import com.currentaffairs.current_affairs_app.entity.News;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/news")
public class NewsController {

    private final NewsService newsService;

    private final BankExamNewsService bankExamNewsService;
    public NewsController(NewsService newsService, BankExamNewsService bankExamNewsService) {
        this.newsService = newsService;
        this.bankExamNewsService = bankExamNewsService;
    }

    @PostMapping("/fetch")
    public Map<String, Object> fetchNews() {

        int count = newsService.fetchAndSaveNews();

        return Map.of(
                "message", "News fetched successfully",
                "articlesSaved", count
        );
    }
    @PostMapping("/fetch/bank-exam")
    public Map<String, Object> fetchBankExamNews() {

        int saved = bankExamNewsService.fetchAndSaveBankExamNews();

        return Map.of(
                "message", "Bank exam news fetched successfully",
                "articlesSaved", saved
        );
    }

    @GetMapping("/bank-exam/yesterday")
    public List<News> getYesterdayBankExamNews() {
        return bankExamNewsService.getYesterdayNews();
    }

    @GetMapping("/bank-exam/today")
    public List<News> getTodayBankExamNews() {
        return bankExamNewsService.getTodayNews();
    }

    @GetMapping("/bank-exam/week")
    public List<News> getBankExamNewsForLastWeek() {
        return bankExamNewsService.getNewsForLastDays(7);
    }

    @GetMapping("/bank-exam/month")
    public List<News> getBankExamNewsForLastMonth() {
        return bankExamNewsService.getNewsForLastDays(30);
    }

    @GetMapping("/bank-exam/category/{category}")
    public List<News> getBankExamNewsByCategory(
            @PathVariable String category) {
        return bankExamNewsService.getNewsByCategory(category);
    }

    @GetMapping("/bank-exam/search")
    public List<News> searchBankExamNews(
            @RequestParam String keyword) {
        return bankExamNewsService.searchNews(keyword);
    }
}
