package com.tejaswi.portfolio_api;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import java.lang.management.ManagementFactory;
import java.util.Map;

@RestController
public class StatusController {

    @GetMapping("/api/status")
    public Map<String, Object> status() {
        long uptimeMillis = ManagementFactory.getRuntimeMXBean().getUptime();
        return Map.of(
            "status", "operational",
            "uptimeSeconds", uptimeMillis / 1000,
            "javaVersion", System.getProperty("java.version"),
            "service", "portfolio-api"
        );
    }
}