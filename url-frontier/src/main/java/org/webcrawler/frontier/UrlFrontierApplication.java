package org.webcrawler.frontier;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class UrlFrontierApplication {

    public static void main(String[] args) {
        SpringApplication.run(UrlFrontierApplication.class, args);
    }
}
