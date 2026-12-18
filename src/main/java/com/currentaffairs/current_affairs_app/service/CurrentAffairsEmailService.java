package com.currentaffairs.current_affairs_app.service;

import com.currentaffairs.current_affairs_app.entity.News;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
@ConditionalOnProperty(name = "app.email.enabled", havingValue = "true")
public class CurrentAffairsEmailService {

    private static final ZoneId INDIA_ZONE = ZoneId.of("Asia/Kolkata");
    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("d MMM yyyy");

    private final JavaMailSender mailSender;
    private final String recipient;
    private final String sender;

    public CurrentAffairsEmailService(
            JavaMailSender mailSender,
            @Value("${app.email.recipient:}") String recipient,
            @Value("${app.email.from:}") String sender,
            @Value("${spring.mail.host:}") String mailHost) {
        if (recipient.isBlank()) {
            throw new IllegalStateException(
                    "app.email.recipient must be configured when daily email is enabled");
        }
        if (sender.isBlank()) {
            throw new IllegalStateException(
                    "app.email.from must be configured when daily email is enabled");
        }
        if (mailHost.isBlank()) {
            throw new IllegalStateException(
                    "spring.mail.host must be configured when daily email is enabled");
        }

        this.mailSender = mailSender;
        this.recipient = recipient;
        this.sender = sender;
    }

    public void sendCurrentAffairsDigest(List<News> articles) throws MessagingException {
        LocalDate today = LocalDate.now(INDIA_ZONE);

        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper =
                new MimeMessageHelper(message, true, StandardCharsets.UTF_8.name());
        helper.setFrom(sender);
        helper.setTo(recipient);
        helper.setSubject("Daily Current Affairs - " + DATE_FORMAT.format(today));
        helper.setText(buildPlainTextDigest(today, articles), buildHtmlDigest(today, articles));
        mailSender.send(message);
        System.out.println(
                "Email sent for user : " + recipient + "articles: "+articles.size()
        );
    }

    private String buildPlainTextDigest(LocalDate date, List<News> articles) {
        StringBuilder content = new StringBuilder("Daily Current Affairs - ")
                .append(DATE_FORMAT.format(date))
                .append("\n\n");

        if (articles.isEmpty()) {
            return content.append("Your daily briefing is ready, but no new articles were fetched today.")
                    .toString();
        }

        for (int i = 0; i < articles.size(); i++) {
            News article = articles.get(i);
            content.append(i + 1)
                    .append(". ")
                    .append(article.getTitle())
                    .append("\n   Summary: ")
                    .append(article.getSummary() == null || article.getSummary().isBlank()
                            ? "Summary unavailable."
                            : article.getSummary())
                    .append("\n");
            if (isSafeHttpUrl(article.getUrl())) {
                content.append("   Read more: ").append(article.getUrl()).append("\n");
            }
            content.append("\n");
        }

        return content.toString().stripTrailing();
    }

    private String buildHtmlDigest(LocalDate date, List<News> articles) {
        String formattedDate = escapeHtml(DATE_FORMAT.format(date));
        StringBuilder html = new StringBuilder("""
                <!doctype html>
                <html>
                <body style="margin:0;padding:24px 12px;background-color:#f1f5f9;font-family:Arial,Helvetica,sans-serif;color:#172033;">
                  <table role="presentation" width="100%%" cellspacing="0" cellpadding="0" border="0">
                    <tr><td align="center">
                      <table role="presentation" width="600" cellspacing="0" cellpadding="0" border="0" style="width:100%%;max-width:600px;background:#ffffff;border-radius:12px;overflow:hidden;">
                        <tr><td style="padding:32px 36px;background:#123b63;color:#ffffff;">
                         <h1 style="margin:10px 0 6px;font-size:26px;line-height:1.25;color:#ffffff;">Hi Mrs.Praveen</h1>
                          <div style="font-size:12px;letter-spacing:2px;text-transform:uppercase;color:#b9d8f5;">Your daily briefing</div>
                          <h2 style="margin:10px 0 6px;font-size:26px;line-height:1.25;color:#ffffff;">Current Affairs</h1>
                          <div style="font-size:15px;color:#d9e8f5;">%s</div>
                        </td></tr>
                        <tr><td style="padding:24px 36px 8px;">
                """.formatted(formattedDate));

        if (articles.isEmpty()) {
            html.append("""
                    <p style="margin:0 0 24px;padding:18px;background:#f8fafc;border:1px solid #e2e8f0;border-radius:8px;color:#475569;line-height:1.6;">
                      Your daily briefing is ready, but no new articles were fetched today.
                    </p>
                    """);
        } else {
            html.append("<p style=\"margin:0 0 18px;color:#64748b;font-size:14px;\">")
                    .append(articles.size())
                    .append(articles.size() == 1 ? " new story" : " new stories")
                    .append(" in today’s briefing</p>");

            for (int i = 0; i < articles.size(); i++) {
                News article = articles.get(i);
                html.append("""
                        <table role="presentation" width="100%%" cellspacing="0" cellpadding="0" border="0" style="margin:0 0 16px;border:1px solid #e2e8f0;border-radius:9px;">
                          <tr><td style="padding:20px 22px;">
                            <div style="margin-bottom:8px;color:#2563eb;font-size:12px;font-weight:bold;letter-spacing:1px;text-transform:uppercase;">STORY %d</div>
                            <h2 style="margin:0 0 10px;font-size:18px;line-height:1.45;color:#172033;">%s</h2>
                            <p style="margin:0;color:#475569;font-size:14px;line-height:1.7;">%s</p>
                        """.formatted(
                        i + 1,
                        escapeHtml(article.getTitle()),
                        escapeHtml(summaryOrFallback(article.getSummary()))
                                .replace("\r\n", "\n")
                                .replace("\r", "\n")
                                .replace("\n", "<br>")));

                if (article.getSource() != null && !article.getSource().isBlank()) {
                    html.append("<div style=\"margin-top:14px;color:#94a3b8;font-size:12px;\">")
                            .append(escapeHtml(article.getSource()))
                            .append("</div>");
                }
                if (isSafeHttpUrl(article.getUrl())) {
                    html.append("<div style=\"margin-top:14px;\"><a href=\"")
                            .append(escapeHtml(article.getUrl()))
                            .append("\" style=\"color:#2563eb;font-size:13px;font-weight:bold;text-decoration:none;\">Read full story &rarr;</a></div>");
                }
                html.append("</td></tr></table>");
            }
        }

        html.append("""
                        </td></tr>
                        <tr><td style="padding:18px 36px 26px;border-top:1px solid #e2e8f0;color:#94a3b8;font-size:12px;line-height:1.6;">
                         Since you're preparing for bank exams, this email is intended to support your preparation. Make sure to utilize it effectively.
                        </td></tr>
                      </table>
                    </td></tr>
                  </table>
                </body>
                </html>
                """);
        return html.toString();
    }

    private String summaryOrFallback(String summary) {
        return summary == null || summary.isBlank() ? "Summary unavailable." : summary;
    }

    private boolean isSafeHttpUrl(String value) {
        if (value == null || value.isBlank()) {
            return false;
        }
        try {
            String scheme = URI.create(value).getScheme();
            return "http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private String escapeHtml(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
