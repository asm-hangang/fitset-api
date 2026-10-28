package com.fitset.admin.auth.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

import com.fitset.core.domain.auth.admin.AdminAccessLog;
import com.fitset.core.domain.auth.admin.AdminAccessLogRepository;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RecordAdminAccessUseCaseTest {

    @Mock AdminAccessLogRepository adminAccessLogRepository;
    @InjectMocks RecordAdminAccessUseCase recordAdminAccessUseCase;

    @Nested
    class 관리자가_개인정보를_조회한_기록을_남긴다 {

        @Test
        void 관리자_메서드_경로_상태_접속_IP_를_저장한다() {
            // given
            UUID adminId = UUID.randomUUID();

            // when
            recordAdminAccessUseCase.execute(new RecordAdminAccessUseCase.Input(
                    adminId, "GET", "/api/v1/admin/users?keyword=kim", 200, "203.0.113.7"));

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
        void 경로가_500자를_넘으면_잘라서_저장한다() {
            // given
            String longUri = "/api/v1/admin/users?keyword=" + "a".repeat(600);

            // when
            recordAdminAccessUseCase.execute(new RecordAdminAccessUseCase.Input(
                    UUID.randomUUID(), "GET", longUri, 200, "203.0.113.7"));

            // then
            ArgumentCaptor<AdminAccessLog> saved = ArgumentCaptor.forClass(AdminAccessLog.class);
            verify(adminAccessLogRepository).save(saved.capture());
            assertThat(saved.getValue().getUri()).hasSize(500);
        }
    }
}
