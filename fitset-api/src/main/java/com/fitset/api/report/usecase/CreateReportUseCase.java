package com.fitset.api.report.usecase;

import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.exercise.repository.ExerciseMuscleRepository;
import com.fitset.core.domain.exercise.repository.MuscleCategoryRepository;
import com.fitset.core.domain.report.Report;
import com.fitset.core.domain.report.ReportReason;
import com.fitset.core.domain.report.ReportTargetType;
import com.fitset.core.domain.report.repository.ReportRepository;
import com.fitset.core.domain.social.Feed;
import com.fitset.core.domain.social.FeedComment;
import com.fitset.core.domain.social.repository.FeedCommentRepository;
import com.fitset.core.domain.social.repository.FeedRepository;
import com.fitset.core.domain.user.UserProfile;
import com.fitset.core.domain.user.repository.UserProfileRepository;
import com.fitset.core.domain.workout.Workout;
import com.fitset.core.domain.workout.repository.WorkoutRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional
public class CreateReportUseCase {

    private final ReportRepository reportRepository;
    private final FeedRepository feedRepository;
    private final FeedCommentRepository feedCommentRepository;
    private final UserProfileRepository userProfileRepository;
    private final WorkoutRepository workoutRepository;
    private final ExerciseMuscleRepository exerciseMuscleRepository;
    private final MuscleCategoryRepository muscleCategoryRepository;

    public record Input(
            UUID loginUserId,
            ReportTargetType targetType,
            UUID targetId,
            ReportReason reason,
            String detail
    ) {

        Report toReport(UserProfile targetUser, String targetTitle, String targetContent) {
            return new Report(loginUserId, targetType, targetId, targetUser.getUserId(), targetUser.getNickname(),
                    targetTitle, targetContent, reason, detail);
        }
    }

    public void execute(Input input) {
        if (reportRepository.existsByReporterIdAndTargetTypeAndTargetId(
                input.loginUserId(), input.targetType(), input.targetId())) {
            return;
        }

        Report report = switch (input.targetType()) {
            case FEED -> {
                Feed feed = feedRepository.findById(input.targetId())
                        .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.FEED_NOT_FOUND));
                UserProfile author = userProfileRepository.findByUserId(feed.getUserId())
                        .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.USER_NOT_FOUND));
                Workout workout = workoutRepository.findById(feed.getWorkoutId())
                        .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.WORKOUT_NOT_FOUND));
                String title = workout.title(
                        exerciseMuscleRepository.findByExerciseIdIn(workout.exerciseIds()),
                        muscleCategoryRepository.findAllByExerciseIdIn(workout.exerciseIds()));
                yield input.toReport(author, title, feed.getContent());
            }
            case COMMENT -> {
                FeedComment comment = feedCommentRepository.findById(input.targetId())
                        .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.COMMENT_NOT_FOUND));
                UserProfile author = userProfileRepository.findByUserId(comment.getUserId())
                        .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.USER_NOT_FOUND));
                yield input.toReport(author, null, comment.getContent());
            }
            case USER -> {
                UserProfile user = userProfileRepository.findByUserId(input.targetId())
                        .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.USER_NOT_FOUND));
                yield input.toReport(user, null, null);
            }
        };

        reportRepository.save(report);
    }
}
