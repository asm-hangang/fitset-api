package com.fitset.core.report.service;

import com.fitset.core.report.domain.Report;
import com.fitset.core.report.dto.CreateReportRequest;
import com.fitset.core.report.event.ReportCreatedEvent;
import com.fitset.core.report.infra.SlackReportNotifier;
import com.fitset.core.report.repository.ReportRepository;
import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.FeedComment;
import com.fitset.core.social.repository.FeedCommentRepository;
import com.fitset.core.social.repository.FeedRepository;
import com.fitset.core.user.domain.UserProfile;
import com.fitset.core.user.repository.UserProfileRepository;
import com.fitset.global.exception.FitsetClientErrorException;
import com.fitset.global.exception.code.ClientErrorCode;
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
        Feed feed = requireFeed(request.targetId());
        UserProfile author = requireUserProfile(feed.getUserId());

        return request.toReport(loginUserId, author, feed.getTitle(), feed.getContent());
    }

    private Report reportOnComment(UUID loginUserId, CreateReportRequest request) {
        FeedComment comment = requireFeedComment(request.targetId());
        UserProfile author = requireUserProfile(comment.getUserId());

        return request.toReport(loginUserId, author, null, comment.getContent());
    }

    private Report reportOnUser(UUID loginUserId, CreateReportRequest request) {
        UserProfile user = requireUserProfile(request.targetId());

        return request.toReport(loginUserId, user, null, null);
    }

    private UserProfile requireUserProfile(UUID userId) {
        return userProfileRepository
                .findByUserId(userId)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.USER_NOT_FOUND));
    }

    private Feed requireFeed(UUID id) {
        return feedRepository
                .findById(id)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.FEED_NOT_FOUND));
    }

    private FeedComment requireFeedComment(UUID id) {
        return feedCommentRepository
                .findById(id)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.COMMENT_NOT_FOUND));
    }
}
