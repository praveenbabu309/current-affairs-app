
package com.currentaffairs.current_affairs_app.controller;

import com.currentaffairs.current_affairs_app.service.BankExamNewsService;
import com.currentaffairs.current_affairs_app.service.NewsService;
import org.springframework.web.bind.annotation.*;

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
}
