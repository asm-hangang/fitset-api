package com.fitset.domain.report;

import com.fitset.api.dto.CreateReportRequest;
import com.fitset.domain.exercise.ExerciseMuscleRepository;
import com.fitset.domain.exercise.ExerciseMuscles;
import com.fitset.domain.exercise.muscle.MuscleCategory;
import com.fitset.domain.exercise.muscle.MuscleCategoryRepository;
import com.fitset.domain.social.comment.FeedComment;
import com.fitset.domain.social.comment.FeedCommentRepository;
import com.fitset.domain.social.feed.domain.Feed;
import com.fitset.domain.social.feed.repository.FeedRepository;
import com.fitset.domain.training.workout.domain.Workout;
import com.fitset.domain.training.workout.repository.WorkoutRepository;
import com.fitset.domain.user.profile.UserProfile;
import com.fitset.domain.user.profile.UserProfileRepository;
import com.fitset.global.infra.slack.SlackReportNotifier;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionalEventListener;

@Service
@RequiredArgsConstructor
public class ReportService {

    private final ReportRepository reportRepository;
    private final FeedRepository feedRepository;
    private final FeedCommentRepository feedCommentRepository;
    private final UserProfileRepository userProfileRepository;
    private final WorkoutRepository workoutRepository;
    private final ExerciseMuscleRepository exerciseMuscleRepository;
    private final MuscleCategoryRepository muscleCategoryRepository;
    private final SlackReportNotifier slackReportNotifier;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public void createReport(UUID loginUserId, CreateReportRequest request) {
        if (reportRepository.existsByReporterIdAndTargetTypeAndTargetId(
                loginUserId, request.targetType(), request.targetId())) {
            return;
        }

        Report report = switch (request.targetType()) {
            case FEED -> reportOnFeed(loginUserId, request);
            case COMMENT -> reportOnComment(loginUserId, request);
            case USER -> reportOnUser(loginUserId, request);
        };

        reportRepository.save(report);
        eventPublisher.publishEvent(new ReportCreatedEvent(report));
    }

    @TransactionalEventListener
    public void notifyReportCreated(ReportCreatedEvent event) {
        slackReportNotifier.notify(event.report());
    }

    private Report reportOnFeed(UUID loginUserId, CreateReportRequest request) {
        Feed feed = feedRepository.getById(request.targetId());
        UserProfile author = userProfileRepository.getByUserId(feed.getUserId());
        Workout workout = workoutRepository.getByIdAndDeletedAtIsNull(feed.getWorkoutId());
        String title = getTitle(workout);

        return request.toReport(loginUserId, author, title, feed.getContent());
    }

    private String getTitle(Workout workout) {
        ExerciseMuscles exerciseMuscles = exerciseMuscleRepository.findByExerciseIdIn(workout.exerciseIds());
        List<MuscleCategory> muscles = muscleCategoryRepository.findAllByExerciseIdIn(workout.exerciseIds());
        return workout.title(exerciseMuscles, muscles);
    }

    private Report reportOnComment(UUID loginUserId, CreateReportRequest request) {
        FeedComment comment = feedCommentRepository.getById(request.targetId());
        UserProfile author = userProfileRepository.getByUserId(comment.getUserId());

        return request.toReport(loginUserId, author, null, comment.getContent());
    }

    private Report reportOnUser(UUID loginUserId, CreateReportRequest request) {
        UserProfile user = userProfileRepository.getByUserId(request.targetId());

        return request.toReport(loginUserId, user, null, null);
    }
}
