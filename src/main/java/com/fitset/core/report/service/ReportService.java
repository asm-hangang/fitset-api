package com.fitset.core.report.service;

import com.fitset.core.report.domain.Report;
import com.fitset.core.report.dto.CreateReportRequest;
import com.fitset.core.report.event.ReportCreatedEvent;
import com.fitset.core.report.repository.ReportRepository;
import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.FeedComment;
import com.fitset.core.social.repository.FeedCommentRepository;
import com.fitset.core.social.repository.FeedRepository;
import com.fitset.core.social.service.FeedSummaryReader;
import com.fitset.core.user.domain.UserProfile;
import com.fitset.core.user.repository.UserProfileRepository;
import com.fitset.global.infra.slack.SlackReportNotifier;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ReportService {

    private final ReportRepository reportRepository;
    private final FeedCommentRepository feedCommentRepository;
    private final UserProfileRepository userProfileRepository;
    private final FeedRepository feedRepository;
    private final FeedSummaryReader feedSummaryReader;
    private final SlackReportNotifier slackReportNotifier;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional
    public void createReport(UUID loginUserId, CreateReportRequest request) {
        if (reportRepository.existsByReporterIdAndTargetTypeAndTargetId(
                loginUserId, request.targetType(), request.targetId())) {
            return;
        }

        Report report =
                switch (request.targetType()) {
                    case FEED -> reportOnFeed(loginUserId, request);
                    case COMMENT -> reportOnComment(loginUserId, request);
                    case USER -> reportOnUser(loginUserId, request);
                };

        reportRepository.save(report);
        eventPublisher.publishEvent(new ReportCreatedEvent(report));
    }

    public void notifyReportCreated(Report report) {
        slackReportNotifier.notify(report);
    }

    private Report reportOnFeed(UUID loginUserId, CreateReportRequest request) {
        Feed feed = feedRepository.getById(request.targetId());
        UserProfile author = userProfileRepository.getByUserId(feed.getUserId());

        String title = feedSummaryReader.read(feed).title();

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
}
