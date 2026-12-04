package com.fitset.admin.report.facade;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.fitset.admin.auth.domain.AdminAccount;
import com.fitset.admin.auth.service.AdminAuthService;
import com.fitset.admin.report.dto.ReportListResponse;
import com.fitset.admin.report.dto.UpdateReportRequest;
import com.fitset.admin.report.service.AdminReportService;
import com.fitset.core.report.domain.Report;
import com.fitset.core.report.domain.ReportStatus;
import com.fitset.core.report.domain.ReportTargetType;
import com.fitset.core.social.service.CommentService;
import com.fitset.core.social.service.FeedService;
import com.fitset.core.user.service.ProfileService;
import com.fitset.fixture.auth.AdminAccountFixture;
import com.fitset.fixture.report.ReportFixture;
import com.fitset.fixture.user.UserProfileFixture;
import com.fitset.global.common.PageQuery;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.SliceImpl;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@DisplayName("관리자 신고 파사드")
class AdminReportFacadeTest {

    @Mock
    AdminReportService adminReportService;

    @Mock
    AdminAuthService adminAuthService;

    @Mock
    ProfileService profileService;

    @Mock
    FeedService feedService;

    @Mock
    CommentService commentService;

    @InjectMocks
    AdminReportFacade adminReportFacade;

    private final UUID reporter = UUID.randomUUID();
    private final UUID targetUser = UUID.randomUUID();
    private final UUID targetId = UUID.randomUUID();
    private final UUID adminId = UUID.randomUUID();

    private Report reportOf(ReportTargetType targetType) {
        Report report = ReportFixture.report(reporter, targetType, targetId, targetUser);
        ReflectionTestUtils.setField(report, "id", UUID.randomUUID());

        return report;
    }

    @Nested
    @DisplayName("신고 목록을 조회할 때")
    class GetReports {

        private void reportsExist(ReportStatus status, List<Report> reports, boolean hasNext) {
            given(adminReportService.getReportPage(eq(status), eq(null), any()))
                    .willReturn(new SliceImpl<>(reports, PageRequest.of(0, 20), hasNext));
        }

        @Test
        @DisplayName("신고마다 신고자 닉네임과 처리 관리자 이름을 붙인다")
        void attachesReporterNicknameAndHandlerName() {
            Report report = reportOf(ReportTargetType.FEED);
            report.handle(ReportStatus.DISMISSED, adminId, "운동 후기", Instant.now());
            reportsExist(ReportStatus.DISMISSED, List.of(report), true);
            AdminAccount admin = AdminAccountFixture.admin();
            ReflectionTestUtils.setField(admin, "id", adminId);
            given(profileService.getProfilesByUserIds(List.of(reporter)))
                    .willReturn(List.of(UserProfileFixture.profile(reporter, "신고자")));
            given(adminAuthService.getAdminsByIds(List.of(adminId))).willReturn(List.of(admin));

            ReportListResponse response =
                    adminReportFacade.getReports(ReportStatus.DISMISSED, null, PageQuery.of(0, 20));

            ReportListResponse.ReportResponse item = response.items().getFirst();
            assertThat(item.reporterNickname()).isEqualTo("신고자");
            assertThat(item.handlerName()).isEqualTo(AdminAccountFixture.NAME);
            assertThat(response.hasNext()).isTrue();
        }
    }

    @Nested
    @DisplayName("신고를 처리할 때")
    class UpdateReport {

        @Test
        @DisplayName("기각하면 대상을 삭제하지 않는다")
        void keepsTargetWhenDismissed() {
            Report report = reportOf(ReportTargetType.FEED);
            UpdateReportRequest request = new UpdateReportRequest(ReportStatus.DISMISSED, null);
            given(adminReportService.handleReport(adminId, report.getId(), request))
                    .willReturn(report);

            adminReportFacade.updateReport(adminId, report.getId(), request);

            verifyNoInteractions(feedService, commentService);
        }

        @Test
        @DisplayName("피드 신고를 해결하면 피드를 삭제한다")
        void deletesFeedWhenFeedReportResolved() {
            Report report = reportOf(ReportTargetType.FEED);
            UpdateReportRequest request = new UpdateReportRequest(ReportStatus.RESOLVED, null);
            given(adminReportService.handleReport(adminId, report.getId(), request))
                    .willReturn(report);

            adminReportFacade.updateReport(adminId, report.getId(), request);

            verify(feedService).deleteFeedIfPresent(targetId);
            verifyNoInteractions(commentService);
        }

        @Test
        @DisplayName("댓글 신고를 해결하면 댓글을 삭제한다")
        void deletesCommentWhenCommentReportResolved() {
            Report report = reportOf(ReportTargetType.COMMENT);
            UpdateReportRequest request = new UpdateReportRequest(ReportStatus.RESOLVED, null);
            given(adminReportService.handleReport(adminId, report.getId(), request))
                    .willReturn(report);

            adminReportFacade.updateReport(adminId, report.getId(), request);

            verify(commentService).deleteCommentIfPresent(targetId);
            verifyNoInteractions(feedService);
        }

        @Test
        @DisplayName("사용자 신고를 해결하면 콘텐츠를 삭제하지 않는다")
        void deletesNothingWhenUserReportResolved() {
            Report report = reportOf(ReportTargetType.USER);
            UpdateReportRequest request = new UpdateReportRequest(ReportStatus.RESOLVED, null);
            given(adminReportService.handleReport(adminId, report.getId(), request))
                    .willReturn(report);

            adminReportFacade.updateReport(adminId, report.getId(), request);

            verifyNoInteractions(feedService, commentService);
        }
    }
}
