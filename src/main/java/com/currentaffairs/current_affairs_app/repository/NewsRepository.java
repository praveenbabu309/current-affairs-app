
package com.currentaffairs.current_affairs_app.repository;

import com.currentaffairs.current_affairs_app.entity.News;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NewsRepository extends JpaRepository<News, Long> {

    boolean existsByUrl(String url);

}
