
package com.currentaffairs.current_affairs_app.service;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ArticleContentExtractor {

    private static final int TIMEOUT_MS = 10000;
    private static final int MAX_CONTENT_LENGTH = 20000;

    public String extractFullContent(String url) {

        if (url == null || url.isBlank()) {
            return "";
        }

        try {
            Document document = Jsoup.connect(url)
                    .userAgent("Mozilla/5.0 (compatible; CurrentAffairsBot/1.0)")
                    .timeout(TIMEOUT_MS)
                    .followRedirects(true)
                    .get();

            // Remove elements that are not part of the article.
            document.select(
                    "script, style, nav, header, footer, aside, " +
                            "form, iframe, noscript, .advertisement, .ads, " +
                            ".social-share, .related-articles"
            ).remove();

            // Try common article-body selectors.
            List<String> selectors = List.of(
                    "article",
                    "[itemprop=articleBody]",
                    ".article-content",
                    ".story-content",
                    ".article-body",
                    ".story-body",
                    "main"
            );

            for (String selector : selectors) {

                Element article = document.selectFirst(selector);

                if (article != null) {
                    String content = extractParagraphs(article);

                    if (content.length() >= 300) {
                        return limitContent(content);
                    }
                }
            }

            // Fallback: extract paragraphs from the page.
            String fallback = extractParagraphs(document.body());

            return limitContent(fallback);

        } catch (Exception exception) {

            System.err.println(
                    "Unable to extract article content: " + url
            );

            System.err.println(exception.getMessage());

            return "";
        }
    }

    private String extractParagraphs(Element element) {

        if (element == null) {
            return "";
        }

        Elements paragraphs = element.select("p");

        StringBuilder content = new StringBuilder();

        for (Element paragraph : paragraphs) {

            String text = paragraph.text().trim();

            if (text.length() > 40) {
                content.append(text).append("\n\n");
            }
        }

        return content.toString().trim();
    }

    private String limitContent(String content) {

        if (content == null) {
            return "";
        }

        content = content.trim();

        if (content.length() > MAX_CONTENT_LENGTH) {
            return content.substring(0, MAX_CONTENT_LENGTH);
        }
        System.err.println(
                "content: " + content
        );
        return content;
    }
}
