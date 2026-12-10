package com.fitset.core.report.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.fitset.core.exercise.domain.ExerciseMuscles;
import com.fitset.core.exercise.domain.MuscleCategory;
import com.fitset.core.exercise.repository.ExerciseMuscleRepository;
import com.fitset.core.exercise.repository.MuscleCategoryRepository;
import com.fitset.core.report.domain.Report;
import com.fitset.core.report.domain.ReportReason;
import com.fitset.core.report.domain.ReportStatus;
import com.fitset.core.report.domain.ReportTargetType;
import com.fitset.core.report.dto.CreateReportRequest;
import com.fitset.core.report.event.ReportCreatedEvent;
import com.fitset.core.report.infra.SlackReportNotifier;
import com.fitset.core.report.repository.ReportRepository;
import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.FeedComment;
import com.fitset.core.social.repository.FeedCommentRepository;
import com.fitset.core.social.repository.FeedRepository;
import com.fitset.core.training.domain.Workout;
import com.fitset.core.training.repository.WorkoutRepository;
import com.fitset.core.user.repository.UserProfileRepository;
import com.fitset.fixture.exercise.ExerciseFixture;
import com.fitset.fixture.exercise.MuscleCategoryFixture;
import com.fitset.fixture.report.ReportFixture;
import com.fitset.fixture.social.FeedFixture;
import com.fitset.fixture.user.UserProfileFixture;
import com.fitset.global.exception.FitsetErrorResponseException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

@ExtendWith(MockitoExtension.class)
@DisplayName("신고 서비스")
class ReportServiceTest {

    private static final String DETAIL = "광고 링크를 반복해서 올립니다";

    @Mock
    ReportRepository reportRepository;

    @Mock(answer = Answers.CALLS_REAL_METHODS)
    FeedRepository feedRepository;

    @Mock(answer = Answers.CALLS_REAL_METHODS)
    WorkoutRepository workoutRepository;

    @Mock
    ExerciseMuscleRepository exerciseMuscleRepository;

    @Mock
    MuscleCategoryRepository muscleCategoryRepository;

    @Mock(answer = Answers.CALLS_REAL_METHODS)
    FeedCommentRepository feedCommentRepository;

    @Mock(answer = Answers.CALLS_REAL_METHODS)
    UserProfileRepository userProfileRepository;

    @Mock
    SlackReportNotifier slackReportNotifier;

    @Mock
    ApplicationEventPublisher eventPublisher;

    @InjectMocks
    ReportService reportService;

    private final UUID reporter = UUID.randomUUID();
    private final UUID author = UUID.randomUUID();
    private final UUID targetId = UUID.randomUUID();

    private void report(ReportTargetType targetType) {
        reportService.createReport(reporter, new CreateReportRequest(targetType, targetId, ReportReason.SPAM, DETAIL));
    }

    private void notReportedYet(ReportTargetType targetType) {
        given(reportRepository.existsByReporterIdAndTargetTypeAndTargetId(reporter, targetType, targetId))
                .willReturn(false);
    }

    private Report savedReport() {
        ArgumentCaptor<Report> captor = ArgumentCaptor.forClass(Report.class);
        verify(reportRepository).save(captor.capture());
        verify(eventPublisher).publishEvent(new ReportCreatedEvent(captor.getValue()));

        return captor.getValue();
    }

    @Nested
    @DisplayName("피드를 신고할 때")
    class CreateFeedReport {

        private final Workout workout = FeedFixture.benchWorkout(author);

        private Feed feedExists() {
            Feed feed = FeedFixture.benchFeed(workout);
            given(feedRepository.findById(targetId)).willReturn(Optional.of(feed));
            lenient()
                    .when(workoutRepository.findByIdAndDeletedAtIsNull(workout.getId()))
                    .thenReturn(Optional.of(workout));

            return feed;
        }

        @Test
        @DisplayName("이미 신고한 피드면 다시 저장하지 않는다")
        void doesNotSaveWhenAlreadyReported() {
            given(reportRepository.existsByReporterIdAndTargetTypeAndTargetId(
                            reporter, ReportTargetType.FEED, targetId))
                    .willReturn(true);

            report(ReportTargetType.FEED);

            verify(reportRepository, never()).save(any());
            verifyNoInteractions(eventPublisher);
        }

        @Test
        @DisplayName("존재하지 않는 피드면 FEED_NOT_FOUND 예외가 발생한다")
        void feedNotFoundWhenMissing() {
            notReportedYet(ReportTargetType.FEED);
            given(feedRepository.findById(targetId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> report(ReportTargetType.FEED))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.FEED_NOT_FOUND);
        }

        @Test
        @DisplayName("피드 작성자 프로필이 없으면 USER_NOT_FOUND 예외가 발생한다")
        void userNotFoundWhenAuthorProfileMissing() {
            notReportedYet(ReportTargetType.FEED);
            feedExists();
            given(userProfileRepository.findByUserId(author)).willReturn(Optional.empty());

            assertThatThrownBy(() -> report(ReportTargetType.FEED))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.USER_NOT_FOUND);
        }

        @Test
        @DisplayName("피드 제목과 내용을 담아 접수 상태로 저장한다")
        void savesAsReceivedWithFeedTitleAndContent() {
            notReportedYet(ReportTargetType.FEED);
            Feed feed = feedExists();
            UUID exerciseId = workout.exerciseIds().iterator().next();
            MuscleCategory chest = MuscleCategoryFixture.chestEntity(UUID.randomUUID());
            MuscleCategory triceps = MuscleCategoryFixture.tricepsEntity(UUID.randomUUID());
            ExerciseMuscles exerciseMuscles =
                    new ExerciseMuscles(ExerciseFixture.benchPressMuscles(exerciseId, chest.getId(), triceps.getId()));
            given(userProfileRepository.findByUserId(author))
                    .willReturn(Optional.of(UserProfileFixture.profile(author, "작성자")));
            given(exerciseMuscleRepository.findByExerciseIdIn(workout.exerciseIds()))
                    .willReturn(exerciseMuscles.values());
            given(muscleCategoryRepository.findAllByExerciseIdIn(workout.exerciseIds()))
                    .willReturn(List.of(chest, triceps));

            report(ReportTargetType.FEED);

            Report saved = savedReport();
            assertThat(saved.getReporterId()).isEqualTo(reporter);
            assertThat(saved.getTargetType()).isEqualTo(ReportTargetType.FEED);
            assertThat(saved.getTargetId()).isEqualTo(targetId);
            assertThat(saved.getTargetUserId()).isEqualTo(author);
            assertThat(saved.getTargetNickname()).isEqualTo("작성자");
            assertThat(saved.getTargetTitle()).isEqualTo(workout.title(exerciseMuscles, List.of(chest, triceps)));
            assertThat(saved.getTargetContent()).isEqualTo(feed.getContent());
            assertThat(saved.getReason()).isEqualTo(ReportReason.SPAM);
            assertThat(saved.getDetail()).isEqualTo(DETAIL);
            assertThat(saved.getStatus()).isEqualTo(ReportStatus.RECEIVED);
        }
    }

    @Nested
    @DisplayName("댓글을 신고할 때")
    class CreateCommentReport {

        @Test
        @DisplayName("존재하지 않는 댓글이면 COMMENT_NOT_FOUND 예외가 발생한다")
        void commentNotFoundWhenMissing() {
            notReportedYet(ReportTargetType.COMMENT);
            given(feedCommentRepository.findById(targetId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> report(ReportTargetType.COMMENT))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.COMMENT_NOT_FOUND);
        }

        @Test
        @DisplayName("댓글 내용을 담고 제목 없이 저장한다")
        void savesCommentContentWithoutTitle() {
            notReportedYet(ReportTargetType.COMMENT);
            given(feedCommentRepository.findById(targetId))
                    .willReturn(Optional.of(new FeedComment(UUID.randomUUID(), author, FeedFixture.COMMENT_CONTENT)));
            given(userProfileRepository.findByUserId(author))
                    .willReturn(Optional.of(UserProfileFixture.profile(author)));

            report(ReportTargetType.COMMENT);

            Report saved = savedReport();
            assertThat(saved.getTargetType()).isEqualTo(ReportTargetType.COMMENT);
            assertThat(saved.getTargetUserId()).isEqualTo(author);
            assertThat(saved.getTargetTitle()).isNull();
            assertThat(saved.getTargetContent()).isEqualTo(FeedFixture.COMMENT_CONTENT);
        }
    }

    @Nested
    @DisplayName("다른 사용자를 신고할 때")
    class CreateUserReport {

        @Test
        @DisplayName("존재하지 않는 사용자면 USER_NOT_FOUND 예외가 발생한다")
        void userNotFoundWhenMissing() {
            notReportedYet(ReportTargetType.USER);
            given(userProfileRepository.findByUserId(targetId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> report(ReportTargetType.USER))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.USER_NOT_FOUND);
        }

        @Test
        @DisplayName("자기 자신을 신고하면 REPORT_SELF_NOT_ALLOWED 예외가 발생한다")
        void selfNotAllowedWhenReportingSelf() {
            given(reportRepository.existsByReporterIdAndTargetTypeAndTargetId(
                            reporter, ReportTargetType.USER, reporter))
                    .willReturn(false);
            given(userProfileRepository.findByUserId(reporter))
                    .willReturn(Optional.of(UserProfileFixture.profile(reporter)));

            assertThatThrownBy(() -> reportService.createReport(
                            reporter,
                            new CreateReportRequest(ReportTargetType.USER, reporter, ReportReason.SPAM, null)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.REPORT_SELF_NOT_ALLOWED);
            verify(reportRepository, never()).save(any());
            verifyNoInteractions(eventPublisher);
        }

        @Test
        @DisplayName("제목과 내용 없이 대상 사용자 정보만 담아 저장한다")
        void savesTargetUserOnlyWithoutTitleAndContent() {
            notReportedYet(ReportTargetType.USER);
            given(userProfileRepository.findByUserId(targetId))
                    .willReturn(Optional.of(UserProfileFixture.profile(targetId, "대상자")));

            report(ReportTargetType.USER);

            Report saved = savedReport();
            assertThat(saved.getTargetType()).isEqualTo(ReportTargetType.USER);
            assertThat(saved.getTargetUserId()).isEqualTo(targetId);
            assertThat(saved.getTargetNickname()).isEqualTo("대상자");
            assertThat(saved.getTargetTitle()).isNull();
            assertThat(saved.getTargetContent()).isNull();
        }
    }

    @Nested
    @DisplayName("신고 접수를 알릴 때")
    class NotifyReportCreated {

        @Test
        @DisplayName("접수된 신고를 슬랙 웹훅으로 보낸다")
        void sendsReportToSlackWebhook() {
            Report report = ReportFixture.commentReport(UUID.randomUUID(), UUID.randomUUID());

            reportService.notifyReportCreated(report);

            verify(slackReportNotifier).notify(report);
        }
    }
}
