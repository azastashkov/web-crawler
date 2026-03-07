package com.webcrawler.downloader;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class HtmlDownloaderApplication {

    public static void main(String[] args) {
        SpringApplication.run(HtmlDownloaderApplication.class, args);
    }
}
