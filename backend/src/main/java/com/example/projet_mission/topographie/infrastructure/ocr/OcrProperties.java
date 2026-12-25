package com.example.projet_mission.topographie.infrastructure.ocr;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "topographie.ocr")
public record OcrProperties(String url, Duration connectTimeout, Duration readTimeout) {

    public OcrProperties {
        if (url == null || url.isBlank()) {
            url = "http://localhost:8000";
        }
        if (connectTimeout == null) {
            connectTimeout = Duration.ofSeconds(3);
        }
        if (readTimeout == null) {
            // L'OCR cellule par cellule peut être long sur CPU : large marge.
            readTimeout = Duration.ofSeconds(120);
        }
    }
}
