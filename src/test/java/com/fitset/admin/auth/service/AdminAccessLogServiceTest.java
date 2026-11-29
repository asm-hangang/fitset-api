package com.fitset.admin.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.fitset.admin.auth.domain.AdminAccessLog;
import com.fitset.admin.auth.domain.AdminAccount;
import com.fitset.admin.auth.dto.AccessLogListResponse;
import com.fitset.admin.auth.repository.AdminAccessLogRepository;
import com.fitset.admin.auth.repository.AdminAccountRepository;
import com.fitset.fixture.auth.AdminAccountFixture;
import com.fitset.global.common.PageQuery;
import com.fitset.global.exception.FitsetErrorResponseException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.SliceImpl;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@DisplayName("관리자 접근 기록 서비스")
class AdminAccessLogServiceTest {

    @Mock
    AdminAccessLogRepository adminAccessLogRepository;

    @Mock
    AdminAccountRepository adminAccountRepository;

    @InjectMocks
    AdminAccessLogService adminAccessLogService;

    @Nested
    @DisplayName("접속기록 목록을 조회할 때")
    class GetAccessLogs {

        private final UUID adminId = UUID.randomUUID();
        private final LocalDate from = LocalDate.parse("2026-11-01");
        private final LocalDate to = LocalDate.parse("2026-11-30");

        private AdminAccessLog accessLogOf(UUID adminId) {
            AdminAccessLog accessLog = new AdminAccessLog(adminId, "GET", "/api/v1/admin/users/1", 200, "203.0.113.7");
            ReflectionTestUtils.setField(accessLog, "id", UUID.randomUUID());
            ReflectionTestUtils.setField(accessLog, "createdAt", Instant.parse("2026-11-12T03:00:00Z"));

            return accessLog;
        }

        private AdminAccount admin() {
            AdminAccount admin = AdminAccountFixture.admin();
            ReflectionTestUtils.setField(admin, "id", adminId);

            return admin;
        }

        @Test
        @DisplayName("기간을 KST 자정으로 끊어 조회하고 관리자 아이디와 이름을 붙인다")
        void queriesKstPeriodAndAttachesAdmin() {
            // given
            AdminAccessLog accessLog = accessLogOf(adminId);
            given(adminAccessLogRepository.findPageInPeriod(
                            eq(adminId),
                            eq(Instant.parse("2026-10-31T15:00:00Z")),
                            eq(Instant.parse("2026-11-30T15:00:00Z")),
                            any()))
                    .willReturn(new SliceImpl<>(List.of(accessLog), PageRequest.of(0, 50), true));
            given(adminAccountRepository.findAllByIdIn(List.of(adminId))).willReturn(List.of(admin()));

            // when
            AccessLogListResponse response =
                    adminAccessLogService.getAccessLogs(adminId, from, to, PageQuery.of(0, 50));

            // then
            AccessLogListResponse.AccessLogResponse item = response.items().getFirst();
            assertThat(item.id()).isEqualTo(accessLog.getId());
            assertThat(item.adminLoginId()).isEqualTo(AdminAccountFixture.LOGIN_ID);
            assertThat(item.adminName()).isEqualTo(AdminAccountFixture.NAME);
            assertThat(item.uri()).isEqualTo("/api/v1/admin/users/1");
            assertThat(item.ipAddress()).isEqualTo("203.0.113.7");
            assertThat(response.hasNext()).isTrue();
        }

        @Test
        @DisplayName("관리자 계정이 지워졌으면 아이디와 이름은 비어 있다")
        void emptyAdminWhenAccountDeleted() {
            // given
            given(adminAccessLogRepository.findPageInPeriod(eq(null), any(), any(), any()))
                    .willReturn(new SliceImpl<>(List.of(accessLogOf(adminId)), PageRequest.of(0, 50), false));
            given(adminAccountRepository.findAllByIdIn(List.of(adminId))).willReturn(List.of());

            // when
            AccessLogListResponse response = adminAccessLogService.getAccessLogs(null, from, to, PageQuery.of(0, 50));

            // then
            assertThat(response.items().getFirst().adminLoginId()).isNull();
            assertThat(response.items().getFirst().adminName()).isNull();
        }

        @Test
        @DisplayName("시작일이 끝날보다 늦으면 조회하지 않고 INVALID_REQUEST 예외가 발생한다")
        void invalidWhenFromAfterTo() {
            assertThatThrownBy(() -> adminAccessLogService.getAccessLogs(null, to, from, PageQuery.of(0, 50)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
            verifyNoInteractions(adminAccessLogRepository);
        }
    }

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
