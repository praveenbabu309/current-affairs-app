package com.currentaffairs.current_affairs_app;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class CurrentAffairsAppApplication {

	public static void main(String[] args) {
		SpringApplication.run(CurrentAffairsAppApplication.class, args);
	}

}
