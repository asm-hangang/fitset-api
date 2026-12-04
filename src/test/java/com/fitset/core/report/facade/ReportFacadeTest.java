package com.fitset.core.report.facade;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.core.exercise.domain.ExerciseMuscles;
import com.fitset.core.exercise.domain.MuscleCategory;
import com.fitset.core.exercise.service.ExerciseService;
import com.fitset.core.report.domain.Report;
import com.fitset.core.report.domain.ReportReason;
import com.fitset.core.report.domain.ReportStatus;
import com.fitset.core.report.domain.ReportTargetType;
import com.fitset.core.report.dto.CreateReportRequest;
import com.fitset.core.report.service.ReportService;
import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.FeedComment;
import com.fitset.core.social.service.CommentService;
import com.fitset.core.social.service.FeedService;
import com.fitset.core.training.domain.Workout;
import com.fitset.core.training.service.WorkoutService;
import com.fitset.core.user.service.ProfileService;
import com.fitset.fixture.exercise.ExerciseFixture;
import com.fitset.fixture.exercise.MuscleCategoryFixture;
import com.fitset.fixture.social.FeedFixture;
import com.fitset.fixture.user.UserProfileFixture;
import com.fitset.global.exception.FitsetClientErrorException;
import com.fitset.global.exception.FitsetErrorResponseException;
import com.fitset.global.exception.code.ClientErrorCode;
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

@ExtendWith(MockitoExtension.class)
@DisplayName("신고 파사드")
class ReportFacadeTest {

    private static final String DETAIL = "광고 링크를 반복해서 올립니다";

    @Mock
    ReportService reportService;

    @Mock
    FeedService feedService;

    @Mock
    CommentService commentService;

    @Mock
    ProfileService profileService;

    @Mock
    WorkoutService workoutService;

    @Mock
    ExerciseService exerciseService;

    @InjectMocks
    ReportFacade reportFacade;

    private final UUID reporter = UUID.randomUUID();
    private final UUID author = UUID.randomUUID();
    private final UUID targetId = UUID.randomUUID();

    private void report(ReportTargetType targetType) {
        reportFacade.createReport(reporter, new CreateReportRequest(targetType, targetId, ReportReason.SPAM, DETAIL));
    }

    private void notReportedYet(ReportTargetType targetType) {
        given(reportService.exists(reporter, targetType, targetId)).willReturn(false);
    }

    private Report savedReport() {
        ArgumentCaptor<Report> captor = ArgumentCaptor.forClass(Report.class);
        verify(reportService).save(captor.capture());

        return captor.getValue();
    }

    @Nested
    @DisplayName("피드를 신고할 때")
    class CreateFeedReport {

        @Test
        @DisplayName("이미 신고한 피드면 다시 저장하지 않는다")
        void doesNotSaveWhenAlreadyReported() {
            given(reportService.exists(reporter, ReportTargetType.FEED, targetId))
                    .willReturn(true);

            report(ReportTargetType.FEED);

            verify(reportService, never()).save(any());
        }

        @Test
        @DisplayName("존재하지 않는 피드면 FEED_NOT_FOUND 예외가 발생한다")
        void feedNotFoundWhenMissing() {
            notReportedYet(ReportTargetType.FEED);
            willThrow(new FitsetClientErrorException(ClientErrorCode.FEED_NOT_FOUND))
                    .given(feedService)
                    .getById(targetId);

            assertThatThrownBy(() -> report(ReportTargetType.FEED))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.FEED_NOT_FOUND);
        }

        @Test
        @DisplayName("피드 제목과 내용을 담아 접수 상태로 저장한다")
        void savesAsReceivedWithFeedTitleAndContent() {
            notReportedYet(ReportTargetType.FEED);
            Workout workout = FeedFixture.benchWorkout(author);
            Feed feed = FeedFixture.benchFeed(workout);
            UUID exerciseId = workout.exerciseIds().iterator().next();
            MuscleCategory chest = MuscleCategoryFixture.chestEntity(UUID.randomUUID());
            MuscleCategory triceps = MuscleCategoryFixture.tricepsEntity(UUID.randomUUID());
            ExerciseMuscles exerciseMuscles =
                    new ExerciseMuscles(ExerciseFixture.benchPressMuscles(exerciseId, chest.getId(), triceps.getId()));

            given(feedService.getById(targetId)).willReturn(feed);
            given(profileService.getByUserId(author)).willReturn(UserProfileFixture.profile(author, "작성자"));
            given(workoutService.getWorkoutById(workout.getId())).willReturn(workout);
            given(exerciseService.getExerciseMusclesByExerciseIds(workout.exerciseIds()))
                    .willReturn(exerciseMuscles);
            given(exerciseService.getMusclesByExerciseIds(workout.exerciseIds()))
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
        @DisplayName("댓글 내용을 담고 제목 없이 저장한다")
        void savesCommentContentWithoutTitle() {
            notReportedYet(ReportTargetType.COMMENT);
            given(commentService.getById(targetId))
                    .willReturn(new FeedComment(UUID.randomUUID(), author, FeedFixture.COMMENT_CONTENT));
            given(profileService.getByUserId(author)).willReturn(UserProfileFixture.profile(author));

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
        @DisplayName("자기 자신을 신고하면 REPORT_SELF_NOT_ALLOWED 예외가 발생한다")
        void selfNotAllowedWhenReportingSelf() {
            given(reportService.exists(reporter, ReportTargetType.USER, reporter))
                    .willReturn(false);
            given(profileService.getByUserId(reporter)).willReturn(UserProfileFixture.profile(reporter));

            assertThatThrownBy(() -> reportFacade.createReport(
                            reporter,
                            new CreateReportRequest(ReportTargetType.USER, reporter, ReportReason.SPAM, null)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.REPORT_SELF_NOT_ALLOWED);
            verify(reportService, never()).save(any());
        }

        @Test
        @DisplayName("제목과 내용 없이 대상 사용자 정보만 담아 저장한다")
        void savesTargetUserOnlyWithoutTitleAndContent() {
            notReportedYet(ReportTargetType.USER);
            given(profileService.getByUserId(targetId)).willReturn(UserProfileFixture.profile(targetId, "대상자"));

            report(ReportTargetType.USER);

            Report saved = savedReport();
            assertThat(saved.getTargetType()).isEqualTo(ReportTargetType.USER);
            assertThat(saved.getTargetUserId()).isEqualTo(targetId);
            assertThat(saved.getTargetNickname()).isEqualTo("대상자");
            assertThat(saved.getTargetTitle()).isNull();
            assertThat(saved.getTargetContent()).isNull();
        }
    }
}
