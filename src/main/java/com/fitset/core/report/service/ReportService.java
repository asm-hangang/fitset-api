package com.fitset.core.report.service;

import com.fitset.core.exercise.domain.ExerciseMuscles;
import com.fitset.core.exercise.domain.MuscleCategory;
import com.fitset.core.exercise.repository.ExerciseMuscleRepository;
import com.fitset.core.exercise.repository.MuscleCategoryRepository;
import com.fitset.core.report.domain.Report;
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
import com.fitset.core.user.domain.UserProfile;
import com.fitset.core.user.repository.UserProfileRepository;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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

        Report report = buildReport(loginUserId, request);
        reportRepository.save(report);
        eventPublisher.publishEvent(new ReportCreatedEvent(report));
    }

    public void notifyReportCreated(Report report) {
        slackReportNotifier.notify(report);
    }

    private Report buildReport(UUID loginUserId, CreateReportRequest request) {
        return switch (request.targetType()) {
            case FEED -> reportOnFeed(loginUserId, request);
            case COMMENT -> reportOnComment(loginUserId, request);
            case USER -> reportOnUser(loginUserId, request);
        };
    }

    private Report reportOnFeed(UUID loginUserId, CreateReportRequest request) {
        Feed feed = feedRepository.getById(request.targetId());
        UserProfile author = userProfileRepository.getByUserId(feed.getUserId());
        String title = readFeedTitle(feed);

        return request.toReport(loginUserId, author, title, feed.getContent());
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

    private String readFeedTitle(Feed feed) {
        Workout workout = workoutRepository.getByIdAndDeletedAtIsNull(feed.getWorkoutId());
        Set<UUID> exerciseIds = workout.exerciseIds();
        ExerciseMuscles exerciseMuscles = new ExerciseMuscles(exerciseMuscleRepository.findByExerciseIdIn(exerciseIds));
        List<MuscleCategory> muscles = muscleCategoryRepository.findAllByExerciseIdIn(exerciseIds);

        return workout.title(exerciseMuscles, muscles);
    }
}
