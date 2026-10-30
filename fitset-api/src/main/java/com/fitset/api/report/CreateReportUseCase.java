package com.fitset.api.report;

import com.fitset.core.domain.exercise.ExerciseMuscles;
import com.fitset.core.domain.exercise.ExerciseMuscleRepository;
import com.fitset.core.domain.exercise.muscle.MuscleCategory;
import com.fitset.core.domain.exercise.muscle.MuscleCategoryRepository;
import com.fitset.core.domain.report.Report;
import com.fitset.core.domain.report.ReportReason;
import com.fitset.core.domain.report.ReportRepository;
import com.fitset.core.domain.report.ReportTargetType;
import com.fitset.core.domain.social.comment.FeedComment;
import com.fitset.core.domain.social.comment.FeedCommentRepository;
import com.fitset.core.domain.social.feed.Feed;
import com.fitset.core.domain.social.feed.FeedRepository;
import com.fitset.core.domain.user.profile.UserProfile;
import com.fitset.core.domain.user.profile.UserProfileRepository;
import com.fitset.core.domain.workout.Workout;
import com.fitset.core.domain.workout.WorkoutRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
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
            @Nullable String detail
    ) {
    }

    @Transactional
    public void execute(Input input) {
        if (reportRepository.existsByReporterIdAndTargetTypeAndTargetId(
                input.loginUserId(), input.targetType(), input.targetId())) {
            return;
        }

        Report report = switch (input.targetType()) {
            case FEED -> reportOnFeed(input);
            case COMMENT -> reportOnComment(input);
            case USER -> reportOnUser(input);
        };

        reportRepository.save(report);
    }

    private Report reportOnFeed(Input input) {
        Feed feed = feedRepository.getById(input.targetId());
        UserProfile author = userProfileRepository.getByUserId(feed.getUserId());
        Workout workout = workoutRepository.getByIdAndDeletedAtIsNull(feed.getWorkoutId());
        String title = getTitle(workout);

        return new Report(input.loginUserId(), input.targetType(), input.targetId(), author.getUserId(),
                author.getNickname(), title, feed.getContent(), input.reason(), input.detail());
    }

    private String getTitle(Workout workout) {
        ExerciseMuscles exerciseMuscles = exerciseMuscleRepository.findByExerciseIdIn(workout.exerciseIds());
        List<MuscleCategory> muscles = muscleCategoryRepository.findAllByExerciseIdIn(workout.exerciseIds());
        return workout.title(exerciseMuscles, muscles);
    }

    private Report reportOnComment(Input input) {
        FeedComment comment = feedCommentRepository.getById(input.targetId());
        UserProfile author = userProfileRepository.getByUserId(comment.getUserId());

        return new Report(input.loginUserId(), input.targetType(), input.targetId(), author.getUserId(),
                author.getNickname(), null, comment.getContent(), input.reason(), input.detail());
    }

    private Report reportOnUser(Input input) {
        UserProfile user = userProfileRepository.getByUserId(input.targetId());

        return new Report(input.loginUserId(), input.targetType(), input.targetId(), user.getUserId(),
                user.getNickname(), null, null, input.reason(), input.detail());
    }
}
