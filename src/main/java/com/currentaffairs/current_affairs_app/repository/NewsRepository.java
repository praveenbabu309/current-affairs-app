
package com.currentaffairs.current_affairs_app.repository;

import com.currentaffairs.current_affairs_app.entity.News;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface NewsRepository extends JpaRepository<News, Long> {

    boolean existsByUrl(String url);

    @Query("""
            SELECT n FROM News n
            WHERE UPPER(n.category) IN :categories
              AND n.publishedDate BETWEEN :startDate AND :endDate
            ORDER BY n.publishedDate DESC
            """)
    List<News> findBankExamNewsBetween(
            @Param("categories") List<String> categories,
            @Param("startDate") LocalDate startDate,
            @Param("endDate") LocalDate endDate);

    @Query("""
            SELECT n FROM News n
            WHERE UPPER(n.category) IN :categories
              AND UPPER(n.category) = UPPER(:category)
            ORDER BY n.publishedDate DESC
            """)
    List<News> findBankExamNewsByCategory(
            @Param("categories") List<String> categories,
            @Param("category") String category);

    @Query("""
            SELECT n FROM News n
            WHERE UPPER(n.category) IN :categories
              AND (
                  LOWER(n.title) LIKE LOWER(CONCAT('%', :keyword, '%'))
                  OR LOWER(n.content) LIKE LOWER(CONCAT('%', :keyword, '%'))
                  OR LOWER(n.summary) LIKE LOWER(CONCAT('%', :keyword, '%'))
              )
            ORDER BY n.publishedDate DESC
            """)
    List<News> searchBankExamNews(
            @Param("categories") List<String> categories,
            @Param("keyword") String keyword);

}
