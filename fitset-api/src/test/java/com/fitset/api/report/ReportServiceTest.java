package com.fitset.api.report;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.api.fixture.social.FeedFixture;
import com.fitset.api.fixture.workout.WorkoutFixture;
import com.fitset.api.report.dto.CreateReportRequest;
import com.fitset.api.workout.dto.CreateWorkoutRequest;
import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.exercise.ExerciseMuscleRepository;
import com.fitset.core.domain.exercise.ExerciseMuscles;
import com.fitset.core.domain.exercise.muscle.MuscleCategoryRepository;
import com.fitset.core.domain.fixture.report.ReportFixture;
import com.fitset.core.domain.fixture.user.UserProfileFixture;
import com.fitset.core.domain.report.Report;
import com.fitset.core.domain.report.ReportReason;
import com.fitset.core.domain.report.ReportRepository;
import com.fitset.core.domain.report.ReportStatus;
import com.fitset.core.domain.report.ReportTargetType;
import com.fitset.core.domain.social.comment.FeedComment;
import com.fitset.core.domain.social.comment.FeedCommentRepository;
import com.fitset.core.domain.social.feed.Feed;
import com.fitset.core.domain.social.feed.FeedRepository;
import com.fitset.core.domain.user.profile.UserProfileRepository;
import com.fitset.core.domain.workout.Workout;
import com.fitset.core.domain.workout.WorkoutRepository;
import com.fitset.core.infra.slack.SlackReportNotifier;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class ReportServiceTest {

    private static final String DETAIL = "광고 링크를 반복해서 올립니다";

    @Mock ReportRepository reportRepository;
    @Mock(answer = Answers.CALLS_REAL_METHODS) FeedRepository feedRepository;
    @Mock(answer = Answers.CALLS_REAL_METHODS) FeedCommentRepository feedCommentRepository;
    @Mock(answer = Answers.CALLS_REAL_METHODS) UserProfileRepository userProfileRepository;
    @Mock(answer = Answers.CALLS_REAL_METHODS) WorkoutRepository workoutRepository;
    @Mock ExerciseMuscleRepository exerciseMuscleRepository;
    @Mock MuscleCategoryRepository muscleCategoryRepository;
    @Mock SlackReportNotifier slackReportNotifier;
    @InjectMocks ReportService reportService;

    private final UUID reporter = UUID.randomUUID();
    private final UUID author = UUID.randomUUID();
    private final UUID targetId = UUID.randomUUID();

    @BeforeEach
    void 종목_근육_매핑은_기본으로_비어_있다() {
        lenient().when(exerciseMuscleRepository.findByExerciseIdIn(any())).thenReturn(new ExerciseMuscles(List.of()));
    }

    private void 신고(ReportTargetType targetType) {
        reportService.createReport(reporter, new CreateReportRequest(targetType, targetId, ReportReason.SPAM, DETAIL));
    }

    private void 처음_신고한다(ReportTargetType targetType) {
        given(reportRepository.existsByReporterIdAndTargetTypeAndTargetId(reporter, targetType, targetId)).willReturn(false);
    }

    private Report 저장된_신고() {
        ArgumentCaptor<Report> captor = ArgumentCaptor.forClass(Report.class);
        verify(reportRepository).save(captor.capture());

        return captor.getValue();
    }

    @Nested
    class 사용자는_피드를_신고할_수_있다 {

        private Feed 피드가_있다() {
            CreateWorkoutRequest workoutRequest = WorkoutFixture.benchWorkoutRequest(UUID.randomUUID(), UUID.randomUUID());
            Workout workout = WorkoutFixture.toWorkout(author, workoutRequest);
            ReflectionTestUtils.setField(workout, "id", UUID.randomUUID());
            Feed feed = workoutRequest.toFeed(workout);
            given(feedRepository.findById(targetId)).willReturn(Optional.of(feed));
            given(workoutRepository.findByIdAndDeletedAtIsNull(workout.getId())).willReturn(Optional.of(workout));

            return feed;
        }

        @Test
        void 이미_신고한_피드면_다시_저장하지_않는다() {
            given(reportRepository.existsByReporterIdAndTargetTypeAndTargetId(reporter, ReportTargetType.FEED, targetId))
                    .willReturn(true);

            신고(ReportTargetType.FEED);

            verify(reportRepository, never()).save(any());
        }

        @Test
        void 존재하지_않는_피드면_FEED_NOT_FOUND_예외() {
            처음_신고한다(ReportTargetType.FEED);
            given(feedRepository.findById(targetId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> 신고(ReportTargetType.FEED))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.FEED_NOT_FOUND);
        }

        @Test
        void 피드_작성자_프로필이_없으면_USER_NOT_FOUND_예외() {
            처음_신고한다(ReportTargetType.FEED);
            given(feedRepository.findById(targetId)).willReturn(Optional.of(FeedFixture.benchFeed(author)));
            given(userProfileRepository.findByUserId(author)).willReturn(Optional.empty());

            assertThatThrownBy(() -> 신고(ReportTargetType.FEED))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.USER_NOT_FOUND);
        }

        @Test
        void 피드의_운동_기록이_없으면_WORKOUT_NOT_FOUND_예외() {
            처음_신고한다(ReportTargetType.FEED);
            Feed feed = FeedFixture.benchFeed(author);
            given(feedRepository.findById(targetId)).willReturn(Optional.of(feed));
            given(userProfileRepository.findByUserId(author)).willReturn(Optional.of(UserProfileFixture.profile(author)));
            given(workoutRepository.findByIdAndDeletedAtIsNull(feed.getWorkoutId())).willReturn(Optional.empty());

            assertThatThrownBy(() -> 신고(ReportTargetType.FEED))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.WORKOUT_NOT_FOUND);
        }

        @Test
        void 피드_제목과_내용을_담아_접수_상태로_저장한다() {
            처음_신고한다(ReportTargetType.FEED);
            Feed feed = 피드가_있다();
            given(userProfileRepository.findByUserId(author))
                    .willReturn(Optional.of(UserProfileFixture.profile(author, "작성자")));

            신고(ReportTargetType.FEED);

            Report saved = 저장된_신고();
            assertThat(saved.getReporterId()).isEqualTo(reporter);
            assertThat(saved.getTargetType()).isEqualTo(ReportTargetType.FEED);
            assertThat(saved.getTargetId()).isEqualTo(targetId);
            assertThat(saved.getTargetUserId()).isEqualTo(author);
            assertThat(saved.getTargetNickname()).isEqualTo("작성자");
            assertThat(saved.getTargetTitle()).isEqualTo("금요일 저녁 운동");
            assertThat(saved.getTargetContent()).isEqualTo(feed.getContent());
            assertThat(saved.getReason()).isEqualTo(ReportReason.SPAM);
            assertThat(saved.getDetail()).isEqualTo(DETAIL);
            assertThat(saved.getStatus()).isEqualTo(ReportStatus.RECEIVED);
        }
    }

    @Nested
    class 사용자는_댓글을_신고할_수_있다 {

        @Test
        void 존재하지_않는_댓글이면_COMMENT_NOT_FOUND_예외() {
            처음_신고한다(ReportTargetType.COMMENT);
            given(feedCommentRepository.findById(targetId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> 신고(ReportTargetType.COMMENT))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.COMMENT_NOT_FOUND);
        }

        @Test
        void 댓글_내용을_담고_제목_없이_저장한다() {
            처음_신고한다(ReportTargetType.COMMENT);
            given(feedCommentRepository.findById(targetId))
                    .willReturn(Optional.of(new FeedComment(UUID.randomUUID(), author, FeedFixture.COMMENT_CONTENT)));
            given(userProfileRepository.findByUserId(author)).willReturn(Optional.of(UserProfileFixture.profile(author)));

            신고(ReportTargetType.COMMENT);

            Report saved = 저장된_신고();
            assertThat(saved.getTargetType()).isEqualTo(ReportTargetType.COMMENT);
            assertThat(saved.getTargetUserId()).isEqualTo(author);
            assertThat(saved.getTargetTitle()).isNull();
            assertThat(saved.getTargetContent()).isEqualTo(FeedFixture.COMMENT_CONTENT);
        }
    }

    @Nested
    class 사용자는_다른_사용자를_신고할_수_있다 {

        @Test
        void 존재하지_않는_사용자면_USER_NOT_FOUND_예외() {
            처음_신고한다(ReportTargetType.USER);
            given(userProfileRepository.findByUserId(targetId)).willReturn(Optional.empty());

            assertThatThrownBy(() -> 신고(ReportTargetType.USER))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.USER_NOT_FOUND);
        }

        @Test
        void 자기_자신을_신고하면_REPORT_SELF_NOT_ALLOWED_예외() {
            given(reportRepository.existsByReporterIdAndTargetTypeAndTargetId(reporter, ReportTargetType.USER, reporter))
                    .willReturn(false);
            given(userProfileRepository.findByUserId(reporter)).willReturn(Optional.of(UserProfileFixture.profile(reporter)));

            assertThatThrownBy(() -> reportService.createReport(
                    reporter, new CreateReportRequest(ReportTargetType.USER, reporter, ReportReason.SPAM, null)))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.REPORT_SELF_NOT_ALLOWED);
            verify(reportRepository, never()).save(any());
        }

        @Test
        void 제목과_내용_없이_대상_사용자_정보만_담아_저장한다() {
            처음_신고한다(ReportTargetType.USER);
            given(userProfileRepository.findByUserId(targetId))
                    .willReturn(Optional.of(UserProfileFixture.profile(targetId, "대상자")));

            신고(ReportTargetType.USER);

            Report saved = 저장된_신고();
            assertThat(saved.getTargetType()).isEqualTo(ReportTargetType.USER);
            assertThat(saved.getTargetUserId()).isEqualTo(targetId);
            assertThat(saved.getTargetNickname()).isEqualTo("대상자");
            assertThat(saved.getTargetTitle()).isNull();
            assertThat(saved.getTargetContent()).isNull();
        }
    }

    @Nested
    class 운영진은_신고가_접수되면_슬랙으로_알림을_받는다 {

        @Test
        void 접수된_신고를_슬랙_웹훅으로_보낸다() {
            Report report = ReportFixture.commentReport(UUID.randomUUID(), UUID.randomUUID());

            reportService.notifyReportCreated(report);

            verify(slackReportNotifier).notify(report);
        }
    }
}
