package com.fitset.admin.auth.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("관리자 접근 기록")
class AdminAccessLogTest {

    @Nested
    @DisplayName("기록을 만들 때")
    class Create {

        @Test
        @DisplayName("500자 이하면 그대로 남긴다")
        void keepsUriUpToFiveHundred() {
            String uri = "/api/v1/admin/users?page=" + "1".repeat(475);

            AdminAccessLog log = new AdminAccessLog(UUID.randomUUID(), "GET", uri, 200, "127.0.0.1");

            assertThat(log.getUri()).isEqualTo(uri);
        }

        @Test
        @DisplayName("500자를 넘으면 앞의 500자만 남긴다")
        void truncatesUriToFiveHundred() {
            String uri = "/api/v1/admin/users?page=" + "1".repeat(600);

            AdminAccessLog log = new AdminAccessLog(UUID.randomUUID(), "GET", uri, 200, "127.0.0.1");

            assertThat(log.getUri()).isEqualTo(uri.substring(0, 500));
        }
    }
}
