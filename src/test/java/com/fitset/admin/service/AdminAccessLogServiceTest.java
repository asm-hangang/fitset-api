package com.fitset.admin.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

import com.fitset.admin.domain.AdminAccessLog;
import com.fitset.admin.repository.AdminAccessLogRepository;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("관리자 접근 기록 서비스")
class AdminAccessLogServiceTest {

    @Mock AdminAccessLogRepository adminAccessLogRepository;
    @InjectMocks AdminAccessLogService adminAccessLogService;

    @Nested
    @DisplayName("접근 기록을 남길 때")
    class Record {

        @Test
        @DisplayName("관리자·메서드·경로·상태·접속 IP 를 저장한다")
        void savesAdminMethodPathStatusAndIp() {
            // given
            UUID adminId = UUID.randomUUID();

            // when
            adminAccessLogService.record(adminId, "GET", "/api/v1/admin/users?keyword=kim", 200, "203.0.113.7");

            // then
            ArgumentCaptor<AdminAccessLog> saved = ArgumentCaptor.forClass(AdminAccessLog.class);
            verify(adminAccessLogRepository).save(saved.capture());
            assertThat(saved.getValue().getAdminId()).isEqualTo(adminId);
            assertThat(saved.getValue().getMethod()).isEqualTo("GET");
            assertThat(saved.getValue().getUri()).isEqualTo("/api/v1/admin/users?keyword=kim");
            assertThat(saved.getValue().getStatus()).isEqualTo(200);
            assertThat(saved.getValue().getIpAddress()).isEqualTo("203.0.113.7");
        }

        @Test
        @DisplayName("경로가 500자를 넘으면 잘라서 저장한다")
        void truncatesPathOverFiveHundred() {
            // given
            String longUri = "/api/v1/admin/users?keyword=" + "a".repeat(600);

            // when
            adminAccessLogService.record(UUID.randomUUID(), "GET", longUri, 200, "203.0.113.7");

            // then
            ArgumentCaptor<AdminAccessLog> saved = ArgumentCaptor.forClass(AdminAccessLog.class);
            verify(adminAccessLogRepository).save(saved.capture());
            assertThat(saved.getValue().getUri()).hasSize(500);
        }
    }
}
