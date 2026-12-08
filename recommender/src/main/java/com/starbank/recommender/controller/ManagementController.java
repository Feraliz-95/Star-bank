package com.starbank.recommender.controller;

import com.github.benmanes.caffeine.cache.Cache;
import org.springframework.boot.info.BuildProperties;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/management")
public class ManagementController {

    private final Cache<String, Integer> userOfCache;
    private final Cache<String, Integer> sumByTypeCache;
    private final BuildProperties buildProperties;

    public ManagementController(Cache<String, Integer> userOfCache,
                                Cache<String, Integer> sumByTypeCache,
                                BuildProperties buildProperties) {
        this.userOfCache = userOfCache;
        this.sumByTypeCache = sumByTypeCache;
        this.buildProperties = buildProperties;
    }

    @PostMapping("/clear-caches")
    public ResponseEntity<Void> clearCaches() {
        userOfCache.invalidateAll();
        sumByTypeCache.invalidateAll();
        return ResponseEntity.ok().build();
    }

    @GetMapping("/info")
    public ResponseEntity<Map<String, String>> info() {
        return ResponseEntity.ok(Map.of(
                "name", "recommender",
                "version", buildProperties.getVersion()));
    }
}