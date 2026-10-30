package com.fitset.admin.report;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.fitset.admin.report.dto.ReportListResponse;
import com.fitset.admin.report.dto.UpdateReportRequest;
import com.fitset.admin.social.service.FeedDeletionService;
import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.fixture.report.ReportFixture;
import com.fitset.core.domain.fixture.social.FeedFixture;
import com.fitset.core.domain.fixture.user.UserProfileFixture;
import com.fitset.core.domain.report.Report;
import com.fitset.core.domain.report.ReportRepository;
import com.fitset.core.domain.report.ReportStatus;
import com.fitset.core.domain.report.ReportTargetType;
import com.fitset.core.domain.social.comment.FeedComment;
import com.fitset.core.domain.social.comment.FeedCommentRepository;
import com.fitset.core.domain.social.feed.Feed;
import com.fitset.core.domain.social.feed.FeedRepository;
import com.fitset.core.domain.user.profile.UserProfileRepository;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.SliceImpl;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class AdminReportServiceTest {

    @Mock(answer = Answers.CALLS_REAL_METHODS) ReportRepository reportRepository;
    @Mock UserProfileRepository userProfileRepository;
    @Mock FeedRepository feedRepository;
    @Mock FeedCommentRepository feedCommentRepository;
    @Mock FeedDeletionService feedDeletionService;
    @InjectMocks AdminReportService adminReportService;

    private final UUID reporter = UUID.randomUUID();
    private final UUID anotherReporter = UUID.randomUUID();
    private final UUID targetUser = UUID.randomUUID();
    private final UUID targetId = UUID.randomUUID();

    private Report 신고(UUID reporterId, ReportTargetType targetType) {
        Report report = ReportFixture.report(reporterId, targetType, targetId, targetUser);
        ReflectionTestUtils.setField(report, "id", UUID.randomUUID());

        return report;
    }

    @Nested
    class 관리자는_신고_목록을_상태별로_볼_수_있다 {

        private void 신고가_있다(ReportStatus status, List<Report> reports, boolean hasNext) {
            given(reportRepository.findPageByStatus(eq(status), any()))
                    .willReturn(new SliceImpl<>(reports, PageRequest.of(0, 20), hasNext));
        }

        @Test
        void 신고가_없으면_빈_목록이다() {
            신고가_있다(ReportStatus.RESOLVED, List.of(), false);

            ReportListResponse response = adminReportService.getReports(ReportStatus.RESOLVED, 0, 20);

            assertThat(response.items()).isEmpty();
            assertThat(response.hasNext()).isFalse();
        }

        @Test
        void 신고마다_신고자_닉네임이_붙고_다음_페이지_여부를_전달한다() {
            Report report = 신고(reporter, ReportTargetType.FEED);
            신고가_있다(ReportStatus.RECEIVED, List.of(report), true);
            given(userProfileRepository.findAllByUserIdIn(List.of(reporter)))
                    .willReturn(List.of(UserProfileFixture.profile(reporter, "신고자")));

            ReportListResponse response = adminReportService.getReports(ReportStatus.RECEIVED, 0, 20);

            ReportListResponse.ReportResponse item = response.items().getFirst();
            assertThat(item.id()).isEqualTo(report.getId());
            assertThat(item.reporterId()).isEqualTo(reporter);
            assertThat(item.reporterNickname()).isEqualTo("신고자");
            assertThat(item.targetType()).isEqualTo(ReportTargetType.FEED);
            assertThat(item.targetUserId()).isEqualTo(targetUser);
            assertThat(item.targetNickname()).isEqualTo(report.getTargetNickname());
            assertThat(item.status()).isEqualTo(ReportStatus.RECEIVED);
            assertThat(response.hasNext()).isTrue();
        }

        @Test
        void 신고자_프로필이_없으면_닉네임은_비어_있다() {
            Report report = 신고(reporter, ReportTargetType.FEED);
            신고가_있다(null, List.of(report), false);
            given(userProfileRepository.findAllByUserIdIn(List.of(reporter))).willReturn(List.of());

            ReportListResponse response = adminReportService.getReports(null, 0, 20);

            assertThat(response.items().getFirst().reporterNickname()).isNull();
        }
    }

    @Nested
    class 관리자는_신고를_처리할_수_있다 {

        private Report 접수된_신고(UUID reporterId, ReportTargetType targetType) {
            Report report = 신고(reporterId, targetType);
            given(reportRepository.findById(report.getId())).willReturn(Optional.of(report));

            return report;
        }

        private void 같은_대상의_접수_신고가_있다(ReportTargetType targetType, List<Report> reports) {
            given(reportRepository.findAllByTargetTypeAndTargetIdAndStatus(targetType, targetId, ReportStatus.RECEIVED))
                    .willReturn(reports);
        }

        private void 처리(Report report, ReportStatus status) {
            adminReportService.updateReport(report.getId(), new UpdateReportRequest(status));
        }

        @Test
        void 존재하지_않는_신고면_REPORT_NOT_FOUND_예외() {
            UUID unknownId = UUID.randomUUID();
            given(reportRepository.findById(unknownId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> adminReportService.updateReport(
                    unknownId, new UpdateReportRequest(ReportStatus.RESOLVED)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.REPORT_NOT_FOUND);
        }

        @Test
        void 이미_처리된_신고면_REPORT_ALREADY_HANDLED_예외() {
            Report report = 접수된_신고(reporter, ReportTargetType.FEED);
            report.handle(ReportStatus.DISMISSED);

            assertThatThrownBy(() -> 처리(report, ReportStatus.RESOLVED))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.REPORT_ALREADY_HANDLED);
            verifyNoInteractions(feedDeletionService);
        }

        @Test
        void 접수_상태로_되돌리려_하면_INVALID_REQUEST_예외() {
            Report report = 접수된_신고(reporter, ReportTargetType.FEED);
            같은_대상의_접수_신고가_있다(ReportTargetType.FEED, List.of(report));

            assertThatThrownBy(() -> 처리(report, ReportStatus.RECEIVED))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }

        @Test
        void 같은_대상의_접수_신고를_모두_같은_상태로_바꾼다() {
            Report report = 접수된_신고(reporter, ReportTargetType.USER);
            Report sameTargetReport = ReportFixture.report(anotherReporter, ReportTargetType.USER, targetId, targetUser);
            같은_대상의_접수_신고가_있다(ReportTargetType.USER, List.of(report, sameTargetReport));

            처리(report, ReportStatus.DISMISSED);

            assertThat(report.getStatus()).isEqualTo(ReportStatus.DISMISSED);
            assertThat(sameTargetReport.getStatus()).isEqualTo(ReportStatus.DISMISSED);
        }

        @Test
        void 기각하면_대상을_삭제하지_않는다() {
            Report report = 접수된_신고(reporter, ReportTargetType.FEED);
            같은_대상의_접수_신고가_있다(ReportTargetType.FEED, List.of(report));

            처리(report, ReportStatus.DISMISSED);

            verifyNoInteractions(feedRepository, feedCommentRepository, feedDeletionService);
        }

        @Test
        void 피드_신고를_해결하면_피드를_삭제한다() {
            Report report = 접수된_신고(reporter, ReportTargetType.FEED);
            같은_대상의_접수_신고가_있다(ReportTargetType.FEED, List.of(report));
            Feed feed = FeedFixture.benchFeed(targetUser);
            given(feedRepository.findById(targetId)).willReturn(Optional.of(feed));

            처리(report, ReportStatus.RESOLVED);

            assertThat(report.getStatus()).isEqualTo(ReportStatus.RESOLVED);
            verify(feedDeletionService).deleteFeed(feed);
        }

        @Test
        void 피드_신고를_해결할_때_피드가_이미_없으면_상태만_바꾼다() {
            Report report = 접수된_신고(reporter, ReportTargetType.FEED);
            같은_대상의_접수_신고가_있다(ReportTargetType.FEED, List.of(report));
            given(feedRepository.findById(targetId)).willReturn(Optional.empty());

            처리(report, ReportStatus.RESOLVED);

            assertThat(report.getStatus()).isEqualTo(ReportStatus.RESOLVED);
            verify(feedDeletionService, never()).deleteFeed(any());
        }

        @Test
        void 댓글_신고를_해결하면_댓글을_삭제한다() {
            Report report = 접수된_신고(reporter, ReportTargetType.COMMENT);
            같은_대상의_접수_신고가_있다(ReportTargetType.COMMENT, List.of(report));
            FeedComment comment = new FeedComment(UUID.randomUUID(), targetUser, FeedFixture.COMMENT_CONTENT);
            given(feedCommentRepository.findById(targetId)).willReturn(Optional.of(comment));

            처리(report, ReportStatus.RESOLVED);

            verify(feedDeletionService).deleteComment(comment);
        }

        @Test
        void 사용자_신고를_해결하면_아무것도_삭제하지_않는다() {
            Report report = 접수된_신고(reporter, ReportTargetType.USER);
            같은_대상의_접수_신고가_있다(ReportTargetType.USER, List.of(report));

            처리(report, ReportStatus.RESOLVED);

            assertThat(report.getStatus()).isEqualTo(ReportStatus.RESOLVED);
            verifyNoInteractions(feedRepository, feedCommentRepository, feedDeletionService);
        }
    }

    @Nested
    class 신고_기록은_접수_1년이_지나면_지운다 {

        @Test
        void 접수_시각이_1년_전보다_이른_신고를_모두_지운다() {
            // when
            adminReportService.purgeExpiredReports();

            // then
            ArgumentCaptor<Instant> before = ArgumentCaptor.forClass(Instant.class);
            verify(reportRepository).deleteAllByCreatedAtBefore(before.capture());
            Instant oneYearAgo = ZonedDateTime.now(ZoneId.of("Asia/Seoul")).minusYears(1).toInstant();
            assertThat(Duration.between(before.getValue(), oneYearAgo).abs()).isLessThan(Duration.ofMinutes(1));
        }
    }
}
