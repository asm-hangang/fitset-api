package com.fitset.core.report.facade;

import com.fitset.core.exercise.domain.ExerciseMuscles;
import com.fitset.core.exercise.domain.MuscleCategory;
import com.fitset.core.exercise.service.ExerciseService;
import com.fitset.core.report.domain.Report;
import com.fitset.core.report.dto.CreateReportRequest;
import com.fitset.core.report.service.ReportService;
import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.FeedComment;
import com.fitset.core.social.service.CommentService;
import com.fitset.core.social.service.FeedService;
import com.fitset.core.training.domain.Workout;
import com.fitset.core.training.service.WorkoutService;
import com.fitset.core.user.domain.UserProfile;
import com.fitset.core.user.service.ProfileService;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class ReportFacade {

    private final ReportService reportService;
    private final FeedService feedService;
    private final CommentService commentService;
    private final ProfileService profileService;
    private final WorkoutService workoutService;
    private final ExerciseService exerciseService;

    @Transactional
    public void createReport(UUID loginUserId, CreateReportRequest request) {
        if (reportService.exists(loginUserId, request.targetType(), request.targetId())) {
            return;
        }

        Report report = buildReport(loginUserId, request);
        reportService.save(report);
    }

    private Report buildReport(UUID loginUserId, CreateReportRequest request) {
        return switch (request.targetType()) {
            case FEED -> reportOnFeed(loginUserId, request);
            case COMMENT -> reportOnComment(loginUserId, request);
            case USER -> reportOnUser(loginUserId, request);
        };
    }

    private Report reportOnFeed(UUID loginUserId, CreateReportRequest request) {
        Feed feed = feedService.getById(request.targetId());
        UserProfile author = profileService.getByUserId(feed.getUserId());
        String title = readFeedTitle(feed);

        return request.toReport(loginUserId, author, title, feed.getContent());
    }

    private Report reportOnComment(UUID loginUserId, CreateReportRequest request) {
        FeedComment comment = commentService.getById(request.targetId());
        UserProfile author = profileService.getByUserId(comment.getUserId());

        return request.toReport(loginUserId, author, null, comment.getContent());
    }

    private Report reportOnUser(UUID loginUserId, CreateReportRequest request) {
        UserProfile user = profileService.getByUserId(request.targetId());

        return request.toReport(loginUserId, user, null, null);
    }

    private String readFeedTitle(Feed feed) {
        Workout workout = workoutService.getWorkoutById(feed.getWorkoutId());
        Set<UUID> exerciseIds = workout.exerciseIds();
        ExerciseMuscles exerciseMuscles = exerciseService.getExerciseMusclesByExerciseIds(exerciseIds);
        List<MuscleCategory> muscles = exerciseService.getMusclesByExerciseIds(exerciseIds);

        return workout.title(exerciseMuscles, muscles);
    }
}
