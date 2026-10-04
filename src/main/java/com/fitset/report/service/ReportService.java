package com.fitset.report.service;

import com.fitset._common.dto.PageQuery;
import com.fitset._common.dto.PaginationResponse;
import com.fitset._common.exception.custom.FitsetClientErrorException;
import com.fitset._common.exception.errorcode.ClientErrorCode;
import com.fitset.admin.dto.AdminReportResponse;
import com.fitset.admin.dto.UpdateReportRequest;
import com.fitset.notification.repository.NotificationRepository;
import com.fitset.report.client.SlackReportNotifier;
import com.fitset.report.domain.Report;
import com.fitset.report.domain.ReportStatus;
import com.fitset.report.dto.CreateReportRequest;
import com.fitset.report.repository.ReportRepository;
import com.fitset.exercise.repository.ExerciseMuscleRepository;
import com.fitset.exercise.repository.MuscleRepository;
import com.fitset.social.domain.Feed;
import com.fitset.social.domain.FeedComment;
import com.fitset.social.repository.FeedCommentLikeRepository;
import com.fitset.social.repository.FeedCommentRepository;
import com.fitset.social.repository.FeedLikeRepository;
import com.fitset.social.repository.FeedRepository;
import com.fitset.user.domain.UserProfile;
import com.fitset.user.repository.UserProfileRepository;
import com.fitset.workout.domain.Workout;
import com.fitset.workout.repository.WorkoutRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class ReportService {

    private final ReportRepository reportRepository;
    private final FeedRepository feedRepository;
    private final FeedCommentRepository feedCommentRepository;
    private final FeedCommentLikeRepository feedCommentLikeRepository;
    private final FeedLikeRepository feedLikeRepository;
    private final NotificationRepository notificationRepository;
    private final UserProfileRepository userProfileRepository;
    private final WorkoutRepository workoutRepository;
    private final ExerciseMuscleRepository exerciseMuscleRepository;
    private final MuscleRepository muscleRepository;
    private final SlackReportNotifier slackReportNotifier;

    @Transactional(readOnly = true)
    public PaginationResponse<AdminReportResponse> getReports(ReportStatus status, int page, int limit) {
        Slice<Report> found = reportRepository.findPageByStatus(status, PageQuery.of(page, limit).toPageRequest());

        return new PaginationResponse<>(
                AdminReportResponse.ofAll(
                        found.getContent(),
                        userProfileRepository.findAllByUserIdIn(
                                found.getContent().stream().map(Report::getReporterId).toList())),
                found.hasNext());
    }

    public void createReport(UUID loginUserId, CreateReportRequest request) {
        if (reportRepository.existsByReporterIdAndTargetTypeAndTargetId(
                loginUserId, request.targetType(), request.targetId())) {
            return;
        }

        Report report = switch (request.targetType()) {
            case FEED -> {
                Feed feed = feedRepository.findById(request.targetId())
                        .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.FEED_NOT_FOUND));
                UserProfile author = userProfileRepository.findByUserId(feed.getUserId())
                        .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.USER_NOT_FOUND));
                Workout workout = workoutRepository.findById(feed.getWorkoutId())
                        .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.WORKOUT_NOT_FOUND));
                String title = workout.title(
                        exerciseMuscleRepository.findByExerciseIdIn(workout.exerciseIds()),
                        muscleRepository.findAllByExerciseIdIn(workout.exerciseIds()));
                yield request.toReport(loginUserId, author, title, feed.getContent());
            }
            case COMMENT -> {
                FeedComment comment = feedCommentRepository.findById(request.targetId())
                        .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.COMMENT_NOT_FOUND));
                UserProfile author = userProfileRepository.findByUserId(comment.getUserId())
                        .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.USER_NOT_FOUND));
                yield request.toReport(loginUserId, author, null, comment.getContent());
            }
            case USER -> {
                UserProfile user = userProfileRepository.findByUserId(request.targetId())
                        .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.USER_NOT_FOUND));
                yield request.toReport(loginUserId, user, null, null);
            }
        };

        reportRepository.save(report);
        slackReportNotifier.notify(report);
    }

    public void updateReport(UUID reportId, UpdateReportRequest request) {
        Report report = reportRepository.findById(reportId)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.REPORT_NOT_FOUND));
        report.verifyReceived();

        reportRepository.findAllByTargetTypeAndTargetIdAndStatus(
                        report.getTargetType(), report.getTargetId(), ReportStatus.RECEIVED)
                .forEach(sameTargetReport -> sameTargetReport.handle(request.status()));
        if (request.status() != ReportStatus.RESOLVED) {
            return;
        }

        switch (report.getTargetType()) {
            case FEED -> feedRepository.findById(report.getTargetId()).ifPresent(feed -> {
                notificationRepository.deleteAllByFeedId(feed.getId());
                feedCommentLikeRepository.deleteAllByFeedId(feed.getId());
                feedCommentRepository.deleteAllByFeedId(feed.getId());
                feedLikeRepository.deleteAllByFeedId(feed.getId());
                feedRepository.delete(feed);
            });
            case COMMENT -> feedCommentRepository.findById(report.getTargetId()).ifPresent(comment -> {
                feedCommentLikeRepository.deleteAllByCommentId(comment.getId());
                notificationRepository.deleteAllByCommentId(comment.getId());
                feedCommentRepository.delete(comment);
            });
            case USER -> {
            }
        }
    }
}
