
package com.currentaffairs.current_affairs_app.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "news")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class News {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 500)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String content;

    @Column(columnDefinition = "TEXT")
    private String summary;

    private String source;

    private String category;

    private LocalDate publishedDate;

    private LocalDateTime createdAt;

    @Column(unique = true, length = 1000)
    private String url;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
