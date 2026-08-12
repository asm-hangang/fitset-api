package com.fitset.common.config;

import io.micrometer.core.instrument.Meter;
import io.micrometer.core.instrument.config.MeterFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class MetricsConfig {

    private static final String HTTP_SERVER_REQUESTS = "http.server.requests";
    private static final String ACTUATOR_PREFIX = "/actuator";

    /**
     * 액추에이터 요청은 응답시간 통계에서 제외한다. 수집기가 60초마다 호출하는 스크레이프와
     * ALB 헬스체크가 실사용 트래픽 분포를 왜곡하고, 히스토그램 버킷까지 붙어 시리즈만 늘린다.
     */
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
