package com.fitset._config;

import io.micrometer.core.instrument.Meter;
import io.micrometer.core.instrument.config.MeterFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class MetricsConfig {

    private static final String HTTP_SERVER_REQUESTS = "http.server.requests";
    private static final String ACTUATOR_PREFIX = "/actuator";

    @Bean
    public MeterFilter actuatorRequestsExcluded() {
        return MeterFilter.deny(MetricsConfig::isActuatorRequest);
    }

    private static boolean isActuatorRequest(Meter.Id id) {
        if (!HTTP_SERVER_REQUESTS.equals(id.getName())) {
            return false;
        }
        String uri = id.getTag("uri");
        return uri != null && uri.startsWith(ACTUATOR_PREFIX);
    }
}
