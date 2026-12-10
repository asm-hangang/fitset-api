package com.fitset.admin.report.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.fitset.admin.auth.domain.AdminAccount;
import com.fitset.admin.auth.repository.AdminAccountRepository;
import com.fitset.admin.report.dto.ReportListResponse;
import com.fitset.admin.report.dto.UpdateReportRequest;
import com.fitset.core.report.domain.Report;
import com.fitset.core.report.domain.ReportStatus;
import com.fitset.core.report.domain.ReportTargetType;
import com.fitset.core.report.repository.ReportRepository;
import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.FeedComment;
import com.fitset.core.social.domain.FeedReaction;
import com.fitset.core.social.event.CommentDeletingEvent;
import com.fitset.core.social.event.FeedChangedEvent;
import com.fitset.core.social.event.FeedDeletingEvent;
import com.fitset.core.social.event.FeedReactionChangedEvent;
import com.fitset.core.social.repository.FeedCommentLikeRepository;
import com.fitset.core.social.repository.FeedCommentRepository;
import com.fitset.core.social.repository.FeedLikeRepository;
import com.fitset.core.social.repository.FeedRepository;
import com.fitset.core.user.repository.UserProfileRepository;
import com.fitset.fixture.auth.AdminAccountFixture;
import com.fitset.fixture.report.ReportFixture;
import com.fitset.fixture.social.FeedFixture;
import com.fitset.fixture.user.UserProfileFixture;
import com.fitset.global.common.PageQuery;
import com.fitset.global.exception.FitsetErrorResponseException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.SliceImpl;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@DisplayName("관리자 신고 서비스")
class AdminReportServiceTest {

    @Mock(answer = Answers.CALLS_REAL_METHODS)
    ReportRepository reportRepository;

    @Mock
    AdminAccountRepository adminAccountRepository;

    @Mock
    UserProfileRepository userProfileRepository;

    @Mock
    FeedRepository feedRepository;

    @Mock
    FeedCommentRepository feedCommentRepository;

    @Mock
    FeedLikeRepository feedLikeRepository;

    @Mock
    FeedCommentLikeRepository feedCommentLikeRepository;

    @Mock
    ApplicationEventPublisher eventPublisher;

    @InjectMocks
    AdminReportService adminReportService;

    private final UUID reporter = UUID.randomUUID();
    private final UUID anotherReporter = UUID.randomUUID();
    private final UUID targetUser = UUID.randomUUID();
    private final UUID targetId = UUID.randomUUID();
    private final UUID adminId = UUID.randomUUID();

    private Report reportOf(UUID reporterId, ReportTargetType targetType) {
        Report report = ReportFixture.report(reporterId, targetType, targetId, targetUser);
        ReflectionTestUtils.setField(report, "id", UUID.randomUUID());

        return report;
    }

    @Nested
    @DisplayName("신고 목록을 조회할 때")
    class GetReports {

        private void reportsExist(ReportStatus status, List<Report> reports, boolean hasNext) {
            given(reportRepository.findPageByStatusAndTargetUserId(eq(status), eq(null), any()))
                    .willReturn(new SliceImpl<>(reports, PageRequest.of(0, 20), hasNext));
        }

        @Test
        @DisplayName("신고가 없으면 빈 목록을 돌려준다")
        void returnsEmptyWhenNoReport() {
            reportsExist(ReportStatus.RESOLVED, List.of(), false);

            ReportListResponse response =
                    adminReportService.getReports(ReportStatus.RESOLVED, null, PageQuery.of(0, 20));

            assertThat(response.items()).isEmpty();
            assertThat(response.hasNext()).isFalse();
        }

        @Test
        @DisplayName("신고마다 신고자 닉네임이 붙고 다음 페이지 여부를 전달한다")
        void attachesReporterNicknameAndHasNext() {
            Report report = reportOf(reporter, ReportTargetType.FEED);
            reportsExist(ReportStatus.RECEIVED, List.of(report), true);
            given(userProfileRepository.findAllByUserIdIn(List.of(reporter)))
                    .willReturn(List.of(UserProfileFixture.profile(reporter, "신고자")));

            ReportListResponse response =
                    adminReportService.getReports(ReportStatus.RECEIVED, null, PageQuery.of(0, 20));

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
        @DisplayName("처리된 신고에는 처리한 관리자 이름이 붙는다")
        void attachesHandlerName() {
            Report report = reportOf(reporter, ReportTargetType.FEED);
            report.handle(ReportStatus.DISMISSED, adminId, "운동 후기", Instant.now());
            reportsExist(ReportStatus.DISMISSED, List.of(report), false);
            AdminAccount admin = AdminAccountFixture.admin();
            ReflectionTestUtils.setField(admin, "id", adminId);
            given(adminAccountRepository.findAllByIdIn(List.of(adminId))).willReturn(List.of(admin));

            ReportListResponse response =
                    adminReportService.getReports(ReportStatus.DISMISSED, null, PageQuery.of(0, 20));

            ReportListResponse.ReportResponse item = response.items().getFirst();
            assertThat(item.handlerName()).isEqualTo(AdminAccountFixture.NAME);
            assertThat(item.handleMemo()).isEqualTo("운동 후기");
            assertThat(item.handledAt()).isNotNull();
        }

        @Test
        @DisplayName("신고자 프로필이 없으면 닉네임은 비어 있다")
        void emptyNicknameWhenReporterProfileMissing() {
            Report report = reportOf(reporter, ReportTargetType.FEED);
            reportsExist(null, List.of(report), false);
            given(userProfileRepository.findAllByUserIdIn(List.of(reporter))).willReturn(List.of());

            ReportListResponse response = adminReportService.getReports(null, null, PageQuery.of(0, 20));

            assertThat(response.items().getFirst().reporterNickname()).isNull();
        }
    }

    @Nested
    @DisplayName("신고를 처리할 때")
    class UpdateReport {

        private Report receivedReport(UUID reporterId, ReportTargetType targetType) {
            Report report = reportOf(reporterId, targetType);
            given(reportRepository.findById(report.getId())).willReturn(Optional.of(report));

            return report;
        }

        private void receivedReportsOfSameTarget(ReportTargetType targetType, List<Report> reports) {
            given(reportRepository.findAllByTargetTypeAndTargetIdAndStatus(targetType, targetId, ReportStatus.RECEIVED))
                    .willReturn(reports);
        }

        private void handle(Report report, ReportStatus status) {
            adminReportService.updateReport(adminId, report.getId(), new UpdateReportRequest(status, null));
        }

        @Test
        @DisplayName("존재하지 않는 신고면 REPORT_NOT_FOUND 예외가 발생한다")
        void notFoundWhenMissing() {
            UUID unknownId = UUID.randomUUID();
            given(reportRepository.findById(unknownId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> adminReportService.updateReport(
                            adminId, unknownId, new UpdateReportRequest(ReportStatus.RESOLVED, null)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.REPORT_NOT_FOUND);
        }

        @Test
        @DisplayName("이미 처리된 신고면 REPORT_ALREADY_HANDLED 예외가 발생한다")
        void alreadyHandledWhenHandled() {
            Report report = receivedReport(reporter, ReportTargetType.FEED);
            report.handle(ReportStatus.DISMISSED, adminId, null, Instant.now());

            assertThatThrownBy(() -> handle(report, ReportStatus.RESOLVED))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.REPORT_ALREADY_HANDLED);
            verifyNoInteractions(feedRepository, feedCommentRepository);
        }

        @Test
        @DisplayName("접수 상태로 되돌리려 하면 INVALID_REQUEST 예외가 발생한다")
        void invalidRequestWhenRevertingToReceived() {
            Report report = receivedReport(reporter, ReportTargetType.FEED);
            receivedReportsOfSameTarget(ReportTargetType.FEED, List.of(report));

            assertThatThrownBy(() -> handle(report, ReportStatus.RECEIVED))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }

        @Test
        @DisplayName("같은 대상의 접수 신고를 모두 같은 상태·처리자·메모로 바꾼다")
        void updatesAllReceivedReportsOfSameTarget() {
            Report report = receivedReport(reporter, ReportTargetType.USER);
            Report sameTargetReport =
                    ReportFixture.report(anotherReporter, ReportTargetType.USER, targetId, targetUser);
            receivedReportsOfSameTarget(ReportTargetType.USER, List.of(report, sameTargetReport));

            adminReportService.updateReport(
                    adminId, report.getId(), new UpdateReportRequest(ReportStatus.DISMISSED, "운동 후기"));

            assertThat(report.getStatus()).isEqualTo(ReportStatus.DISMISSED);
            assertThat(sameTargetReport.getStatus()).isEqualTo(ReportStatus.DISMISSED);
            assertThat(sameTargetReport.getHandledBy()).isEqualTo(adminId);
            assertThat(sameTargetReport.getHandleMemo()).isEqualTo("운동 후기");
        }

        @Test
        @DisplayName("기각하면 대상을 삭제하지 않는다")
        void keepsTargetWhenDismissed() {
            Report report = receivedReport(reporter, ReportTargetType.FEED);
            receivedReportsOfSameTarget(ReportTargetType.FEED, List.of(report));

            handle(report, ReportStatus.DISMISSED);

            verifyNoInteractions(feedRepository, feedCommentRepository);
        }

        @Test
        @DisplayName("피드 신고를 해결하면 피드를 삭제한다")
        void deletesFeedWhenFeedReportResolved() {
            Report report = receivedReport(reporter, ReportTargetType.FEED);
            receivedReportsOfSameTarget(ReportTargetType.FEED, List.of(report));
            Feed feed = FeedFixture.benchFeed(FeedFixture.benchWorkout(targetUser));
            given(feedRepository.findById(targetId)).willReturn(Optional.of(feed));

            handle(report, ReportStatus.RESOLVED);

            assertThat(report.getStatus()).isEqualTo(ReportStatus.RESOLVED);
            InOrder order = inOrder(
                    eventPublisher,
                    feedCommentLikeRepository,
                    feedCommentRepository,
                    feedLikeRepository,
                    feedRepository);
            order.verify(eventPublisher).publishEvent(new FeedDeletingEvent(feed.getId()));
            order.verify(feedCommentLikeRepository).deleteAllByFeedId(feed.getId());
            order.verify(feedCommentRepository).deleteAllByFeedId(feed.getId());
            order.verify(feedLikeRepository).deleteAllByFeedId(feed.getId());
            order.verify(feedRepository).delete(feed);
            order.verify(eventPublisher).publishEvent(FeedChangedEvent.of(feed.getId()));
        }

        @Test
        @DisplayName("피드 신고를 해결할 때 피드가 이미 없으면 상태만 바꾼다")
        void updatesStatusOnlyWhenFeedAlreadyGone() {
            Report report = receivedReport(reporter, ReportTargetType.FEED);
            receivedReportsOfSameTarget(ReportTargetType.FEED, List.of(report));
            given(feedRepository.findById(targetId)).willReturn(Optional.empty());

            handle(report, ReportStatus.RESOLVED);

            assertThat(report.getStatus()).isEqualTo(ReportStatus.RESOLVED);
            verify(feedRepository, never()).delete(any());
        }

        @Test
        @DisplayName("댓글 신고를 해결하면 댓글을 삭제한다")
        void deletesCommentWhenCommentReportResolved() {
            Report report = receivedReport(reporter, ReportTargetType.COMMENT);
            receivedReportsOfSameTarget(ReportTargetType.COMMENT, List.of(report));
            FeedComment comment = new FeedComment(UUID.randomUUID(), targetUser, FeedFixture.COMMENT_CONTENT);
            given(feedCommentRepository.findById(targetId)).willReturn(Optional.of(comment));

            handle(report, ReportStatus.RESOLVED);

            InOrder order = inOrder(feedCommentLikeRepository, eventPublisher, feedCommentRepository);
            order.verify(feedCommentLikeRepository).deleteAllByCommentId(comment.getId());
            order.verify(eventPublisher).publishEvent(new CommentDeletingEvent(comment.getId()));
            order.verify(feedCommentRepository).delete(comment);
            order.verify(eventPublisher)
                    .publishEvent(new FeedReactionChangedEvent(comment.getFeedId(), FeedReaction.COMMENT, -1));
        }

        @Test
        @DisplayName("사용자 신고를 해결하면 아무것도 삭제하지 않는다")
        void deletesNothingWhenUserReportResolved() {
            Report report = receivedReport(reporter, ReportTargetType.USER);
            receivedReportsOfSameTarget(ReportTargetType.USER, List.of(report));

            handle(report, ReportStatus.RESOLVED);

            assertThat(report.getStatus()).isEqualTo(ReportStatus.RESOLVED);
            verifyNoInteractions(feedRepository, feedCommentRepository);
        }
    }

    @Nested
    @DisplayName("만료된 신고를 지울 때")
    class PurgeExpiredReports {

        @Test
        @DisplayName("접수 시각이 1년 전보다 이른 신고를 모두 지운다")
        void purgesReportsReceivedBeforeOneYear() {
            // when
            adminReportService.purgeExpiredReports();

            // then
            ArgumentCaptor<Instant> before = ArgumentCaptor.forClass(Instant.class);
            verify(reportRepository).deleteAllByCreatedAtBefore(before.capture());
            Instant oneYearAgo =
                    ZonedDateTime.now(ZoneId.of("Asia/Seoul")).minusYears(1).toInstant();
            assertThat(Duration.between(before.getValue(), oneYearAgo).abs()).isLessThan(Duration.ofMinutes(1));
        }
    }
}
