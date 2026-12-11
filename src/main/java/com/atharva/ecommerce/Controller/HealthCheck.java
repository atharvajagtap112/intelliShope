package com.atharva.ecommerce.Controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;

// Same trick as the DB check: the uptime monitor hits /health, and this pings the
// Hugging Face Space so it doesn't fall asleep and time out the next image search.
// ponytail: always reports UP - a sleeping Space must never make Render think the
// backend is dead and restart it. The request reaching HF is what keeps it awake.
@Component("clip")
public class HealthCheck implements HealthIndicator {

    private final RestTemplate restTemplate;
    private final String baseUrl;

    public HealthCheck(@Value("${clip.service.url}") String baseUrl) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(5));
        factory.setReadTimeout(Duration.ofSeconds(5));   // don't let a cold Space stall /health
        this.restTemplate = new RestTemplate(factory);
        this.baseUrl = baseUrl.replaceAll("/+$", "");
    }

    @Override
    public Health health() {
        try {
            restTemplate.getForEntity(baseUrl + "/", String.class);
            return Health.up().withDetail("space", "awake").build();
        } catch (Exception e) {
            return Health.up().withDetail("space", "waking: " + e.getClass().getSimpleName()).build();
        }
    }
}
