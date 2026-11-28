package com.example.backend_service.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.judge")
public record JudgeProperties(
        String gccBinary,
        String gppBinary,
        int compileTimeoutMs,
        int maxConcurrentWorkers,
        int maxOutputBytes,
        int maxSourceBytes
) {
    public JudgeProperties {
        if (gccBinary == null || gccBinary.isBlank()) gccBinary = "gcc";
        if (gppBinary == null || gppBinary.isBlank()) gppBinary = "g++";
        if (compileTimeoutMs <= 0) compileTimeoutMs = 10_000;
        if (maxConcurrentWorkers <= 0) maxConcurrentWorkers = 4;
        if (maxOutputBytes <= 0) maxOutputBytes = 262_144;
        if (maxSourceBytes <= 0) maxSourceBytes = 65_536;
    }
}
