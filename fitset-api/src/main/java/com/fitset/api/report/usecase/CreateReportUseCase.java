package com.fitset.api.report.usecase;

import com.fitset.core.domain.exercise.ExerciseMuscle;
import com.fitset.core.domain.exercise.MuscleCategory;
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
import java.util.List;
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
    }

    public void execute(Input input) {
        if (reportRepository.existsByReporterIdAndTargetTypeAndTargetId(
                input.loginUserId(), input.targetType(), input.targetId())) {
            return;
        }

        Report report = switch (input.targetType()) {
            case FEED -> {
                Feed feed = feedRepository.getById(input.targetId());
                UserProfile author = userProfileRepository.getByUserId(feed.getUserId());
                Workout workout = workoutRepository.getByIdAndDeletedAtIsNull(feed.getWorkoutId());
                List<ExerciseMuscle> exerciseMuscles =
                        exerciseMuscleRepository.findByExerciseIdIn(workout.exerciseIds());
                List<MuscleCategory> muscles = muscleCategoryRepository.findAllByExerciseIdIn(workout.exerciseIds());
                String title = workout.title(exerciseMuscles, muscles);
                yield new Report(input.loginUserId(), input.targetType(), input.targetId(), author.getUserId(),
                        author.getNickname(), title, feed.getContent(), input.reason(), input.detail());
            }
            case COMMENT -> {
                FeedComment comment = feedCommentRepository.getById(input.targetId());
                UserProfile author = userProfileRepository.getByUserId(comment.getUserId());
                yield new Report(input.loginUserId(), input.targetType(), input.targetId(), author.getUserId(),
                        author.getNickname(), null, comment.getContent(), input.reason(), input.detail());
            }
            case USER -> {
                UserProfile user = userProfileRepository.getByUserId(input.targetId());
                yield new Report(input.loginUserId(), input.targetType(), input.targetId(), user.getUserId(),
                        user.getNickname(), null, null, input.reason(), input.detail());
            }
        };

        reportRepository.save(report);
    }
}
