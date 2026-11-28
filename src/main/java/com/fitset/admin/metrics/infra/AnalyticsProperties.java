package com.fitset.admin.metrics.infra;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "fitset.analytics")
public record AnalyticsProperties(String projectId, String eventsTable, String crashlyticsTable) {}
