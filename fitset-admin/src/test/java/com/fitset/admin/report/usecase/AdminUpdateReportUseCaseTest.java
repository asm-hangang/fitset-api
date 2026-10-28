package com.fitset.admin.report.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.fitset.admin.fixture.report.ReportFixture;
import com.fitset.admin.fixture.social.FeedFixture;
import com.fitset.admin.social.service.FeedDeletionService;
import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.report.Report;
import com.fitset.core.domain.report.ReportStatus;
import com.fitset.core.domain.report.ReportTargetType;
import com.fitset.core.domain.report.repository.ReportRepository;
import com.fitset.core.domain.social.Feed;
import com.fitset.core.domain.social.FeedComment;
import com.fitset.core.domain.social.repository.FeedCommentRepository;
import com.fitset.core.domain.social.repository.FeedRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class AdminUpdateReportUseCaseTest {

    @Mock(answer = Answers.CALLS_REAL_METHODS) ReportRepository reportRepository;
    @Mock FeedRepository feedRepository;
    @Mock FeedCommentRepository feedCommentRepository;
    @Mock FeedDeletionService feedDeletionService;
    @InjectMocks AdminUpdateReportUseCase adminUpdateReportUseCase;

    private final UUID reporter = UUID.randomUUID();
    private final UUID anotherReporter = UUID.randomUUID();
    private final UUID targetUser = UUID.randomUUID();
    private final UUID targetId = UUID.randomUUID();

    private Report 신고(UUID reporterId, ReportTargetType targetType) {
        Report report = ReportFixture.report(reporterId, targetType, targetId, targetUser);
        ReflectionTestUtils.setField(report, "id", UUID.randomUUID());
        given(reportRepository.findById(report.getId())).willReturn(Optional.of(report));

        return report;
    }

    private void 같은_대상의_접수_신고가_있다(ReportTargetType targetType, List<Report> reports) {
        given(reportRepository.findAllByTargetTypeAndTargetIdAndStatus(targetType, targetId, ReportStatus.RECEIVED))
                .willReturn(reports);
    }

    private void 처리(Report report, ReportStatus status) {
        adminUpdateReportUseCase.execute(new AdminUpdateReportUseCase.Input(report.getId(), status));
    }

    @Nested
    class 관리자는_신고를_처리할_수_있다 {

        @Test
        void 존재하지_않는_신고면_REPORT_NOT_FOUND_예외() {
            UUID unknownId = UUID.randomUUID();
            given(reportRepository.findById(unknownId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> adminUpdateReportUseCase.execute(
                    new AdminUpdateReportUseCase.Input(unknownId, ReportStatus.RESOLVED)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.REPORT_NOT_FOUND);
        }

        @Test
        void 이미_처리된_신고면_REPORT_ALREADY_HANDLED_예외() {
            Report report = 신고(reporter, ReportTargetType.FEED);
            report.handle(ReportStatus.DISMISSED);

            assertThatThrownBy(() -> 처리(report, ReportStatus.RESOLVED))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.REPORT_ALREADY_HANDLED);
            verifyNoInteractions(feedDeletionService);
        }

        @Test
        void 접수_상태로_되돌리려_하면_INVALID_REQUEST_예외() {
            Report report = 신고(reporter, ReportTargetType.FEED);
            같은_대상의_접수_신고가_있다(ReportTargetType.FEED, List.of(report));

            assertThatThrownBy(() -> 처리(report, ReportStatus.RECEIVED))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.INVALID_REQUEST);
        }

        @Test
        void 같은_대상의_접수_신고를_모두_같은_상태로_바꾼다() {
            Report report = 신고(reporter, ReportTargetType.USER);
            Report sameTargetReport = ReportFixture.report(anotherReporter, ReportTargetType.USER, targetId, targetUser);
            같은_대상의_접수_신고가_있다(ReportTargetType.USER, List.of(report, sameTargetReport));

            처리(report, ReportStatus.DISMISSED);

            assertThat(report.getStatus()).isEqualTo(ReportStatus.DISMISSED);
            assertThat(sameTargetReport.getStatus()).isEqualTo(ReportStatus.DISMISSED);
        }

        @Test
        void 기각하면_대상을_삭제하지_않는다() {
            Report report = 신고(reporter, ReportTargetType.FEED);
            같은_대상의_접수_신고가_있다(ReportTargetType.FEED, List.of(report));

            처리(report, ReportStatus.DISMISSED);

            verifyNoInteractions(feedRepository, feedCommentRepository, feedDeletionService);
        }

        @Test
        void 피드_신고를_해결하면_피드를_삭제한다() {
            Report report = 신고(reporter, ReportTargetType.FEED);
            같은_대상의_접수_신고가_있다(ReportTargetType.FEED, List.of(report));
            Feed feed = FeedFixture.benchFeed(targetUser);
            given(feedRepository.findById(targetId)).willReturn(Optional.of(feed));

            처리(report, ReportStatus.RESOLVED);

            assertThat(report.getStatus()).isEqualTo(ReportStatus.RESOLVED);
            verify(feedDeletionService).deleteFeed(feed);
        }

        @Test
        void 피드_신고를_해결할_때_피드가_이미_없으면_상태만_바꾼다() {
            Report report = 신고(reporter, ReportTargetType.FEED);
            같은_대상의_접수_신고가_있다(ReportTargetType.FEED, List.of(report));
            given(feedRepository.findById(targetId)).willReturn(Optional.empty());

            처리(report, ReportStatus.RESOLVED);

            assertThat(report.getStatus()).isEqualTo(ReportStatus.RESOLVED);
            verify(feedDeletionService, never()).deleteFeed(any());
        }

        @Test
        void 댓글_신고를_해결하면_댓글을_삭제한다() {
            Report report = 신고(reporter, ReportTargetType.COMMENT);
            같은_대상의_접수_신고가_있다(ReportTargetType.COMMENT, List.of(report));
            FeedComment comment = new FeedComment(UUID.randomUUID(), targetUser, FeedFixture.COMMENT_CONTENT);
            given(feedCommentRepository.findById(targetId)).willReturn(Optional.of(comment));

            처리(report, ReportStatus.RESOLVED);

            verify(feedDeletionService).deleteComment(comment);
        }

        @Test
        void 사용자_신고를_해결하면_아무것도_삭제하지_않는다() {
            Report report = 신고(reporter, ReportTargetType.USER);
            같은_대상의_접수_신고가_있다(ReportTargetType.USER, List.of(report));

            처리(report, ReportStatus.RESOLVED);

            assertThat(report.getStatus()).isEqualTo(ReportStatus.RESOLVED);
            verifyNoInteractions(feedRepository, feedCommentRepository, feedDeletionService);
        }
    }
}
