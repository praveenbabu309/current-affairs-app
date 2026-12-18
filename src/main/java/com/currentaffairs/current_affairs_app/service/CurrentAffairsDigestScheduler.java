package com.currentaffairs.current_affairs_app.service;

import com.currentaffairs.current_affairs_app.entity.News;
import jakarta.mail.MessagingException;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@ConditionalOnProperty(name = "app.email.enabled", havingValue = "true")
public class CurrentAffairsDigestScheduler {

    private final NewsService newsService;
    private final CurrentAffairsEmailService emailService;

    public CurrentAffairsDigestScheduler(
            NewsService newsService,
            CurrentAffairsEmailService emailService) {
        this.newsService = newsService;
        this.emailService = emailService;
    }

   // @Scheduled(cron = "0 0 8 * * *", zone = "Asia/Kolkata")
   //@Scheduled(cron = "0 */2 * * * *", zone = "Asia/Kolkata")
    public void sendDailyDigest() throws MessagingException {
        List<News> newlyFetchedArticles = newsService.fetchAndSaveNewsArticles();
        if (!newlyFetchedArticles.isEmpty()) {
            emailService.sendCurrentAffairsDigest(newlyFetchedArticles);
        }
    }
}
