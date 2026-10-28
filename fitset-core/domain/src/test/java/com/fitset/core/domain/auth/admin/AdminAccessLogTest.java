package com.fitset.core.domain.auth.admin;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class AdminAccessLogTest {

    @Nested
    class 관리자_접근_기록은_URI_를_500자까지_남긴다 {

        @Test
        void 오백자_이하면_그대로_남긴다() {
            String uri = "/api/v1/admin/users?page=" + "1".repeat(475);

            AdminAccessLog log = new AdminAccessLog(UUID.randomUUID(), "GET", uri, 200, "127.0.0.1");

            assertThat(log.getUri()).isEqualTo(uri);
        }

        @Test
        void 오백자를_넘으면_앞의_500자만_남긴다() {
            String uri = "/api/v1/admin/users?page=" + "1".repeat(600);

            AdminAccessLog log = new AdminAccessLog(UUID.randomUUID(), "GET", uri, 200, "127.0.0.1");

            assertThat(log.getUri()).isEqualTo(uri.substring(0, 500));
        }
    }
}
