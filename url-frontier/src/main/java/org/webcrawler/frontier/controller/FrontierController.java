package org.webcrawler.frontier.controller;

import org.webcrawler.frontier.service.UrlFrontierService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/frontier")
public class FrontierController {

    private final UrlFrontierService frontierService;

    public FrontierController(UrlFrontierService frontierService) {
        this.frontierService = frontierService;
    }

    @GetMapping("/next")
    public ResponseEntity<List<String>> next(@RequestParam(defaultValue = "10") int count) {
        List<String> urls = frontierService.dequeue(count);
        return ResponseEntity.ok(urls);
    }

    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> stats() {
        return ResponseEntity.ok(Map.of(
                "service", "url-frontier",
                "queueSize", frontierService.getQueueSize()
        ));
    }
}
