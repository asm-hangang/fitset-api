package com.fitset.admin.report.service;

import com.fitset.admin.auth.domain.AdminAccount;
import com.fitset.admin.auth.repository.AdminAccountRepository;
import com.fitset.admin.report.dto.ReportListResponse;
import com.fitset.admin.report.dto.UpdateReportRequest;
import com.fitset.core.report.domain.Report;
import com.fitset.core.report.domain.ReportStatus;
import com.fitset.core.report.repository.ReportRepository;
import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.FeedComment;
import com.fitset.core.social.domain.FeedReaction;
import com.fitset.core.social.event.CommentDeletingEvent;
import com.fitset.core.social.event.FeedChangedEvent;
import com.fitset.core.social.event.FeedDeletingEvent;
import com.fitset.core.social.event.FeedReactionChangedEvent;
import com.fitset.core.social.repository.FeedCommentLikeRepository;
import com.fitset.core.social.repository.FeedCommentRepository;
import com.fitset.core.social.repository.FeedLikeRepository;
import com.fitset.core.social.repository.FeedRepository;
import com.fitset.core.user.domain.UserProfile;
import com.fitset.core.user.repository.UserProfileRepository;
import com.fitset.global.common.PageQuery;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AdminReportService {

    private final ReportRepository reportRepository;
    private final AdminAccountRepository adminAccountRepository;
    private final UserProfileRepository userProfileRepository;
    private final FeedRepository feedRepository;
    private final FeedLikeRepository feedLikeRepository;
    private final FeedCommentRepository feedCommentRepository;
    private final FeedCommentLikeRepository feedCommentLikeRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional(readOnly = true)
    public ReportListResponse getReports(
            @Nullable ReportStatus status, @Nullable UUID targetUserId, PageQuery pageQuery) {
        Slice<Report> reports =
                reportRepository.findPageByStatusAndTargetUserId(status, targetUserId, pageQuery.toPageRequest());
        List<UserProfile> reporterProfiles = userProfileRepository.findAllByUserIdIn(reporterIdsOf(reports));
        List<AdminAccount> handlers = adminAccountRepository.findAllByIdIn(handlerIdsOf(reports));

        return ReportListResponse.of(reports, reporterProfiles, handlers);
    }

    @Transactional
    public void updateReport(UUID loginAdminId, UUID reportId, UpdateReportRequest request) {
        Report report = reportRepository.getById(reportId);
        report.verifyReceived();

        List<Report> sameTargetReports = reportRepository.findAllByTargetTypeAndTargetIdAndStatus(
                report.getTargetType(), report.getTargetId(), ReportStatus.RECEIVED);
        Instant now = Instant.now();
        sameTargetReports.forEach(
                sameTargetReport -> sameTargetReport.handle(request.status(), loginAdminId, request.memo(), now));

        if (request.status() == ReportStatus.RESOLVED) {
            deleteTargetOf(report);
        }
    }

    @Transactional
    public void purgeExpiredReports() {
        reportRepository.deleteAllByCreatedAtBefore(Report.expiredBefore(Instant.now()));
    }

    private void deleteTargetOf(Report report) {
        switch (report.getTargetType()) {
            case FEED -> feedRepository.findById(report.getTargetId()).ifPresent(this::removeFeed);
            case COMMENT -> feedCommentRepository.findById(report.getTargetId()).ifPresent(this::removeComment);
            case USER -> {}
        }
    }

    private void removeFeed(Feed feed) {
        eventPublisher.publishEvent(new FeedDeletingEvent(feed.getId()));
        feedCommentLikeRepository.deleteAllByFeedId(feed.getId());
        feedCommentRepository.deleteAllByFeedId(feed.getId());
        feedLikeRepository.deleteAllByFeedId(feed.getId());
        feedRepository.delete(feed);
        eventPublisher.publishEvent(FeedChangedEvent.of(feed.getId()));
    }

    private void removeComment(FeedComment comment) {
        feedCommentLikeRepository.deleteAllByCommentId(comment.getId());
        eventPublisher.publishEvent(new CommentDeletingEvent(comment.getId()));
        feedCommentRepository.delete(comment);
        eventPublisher.publishEvent(new FeedReactionChangedEvent(comment.getFeedId(), FeedReaction.COMMENT, -1));
    }

    private static List<UUID> reporterIdsOf(Slice<Report> reports) {
        return reports.getContent().stream().map(Report::getReporterId).toList();
    }

    private static List<UUID> handlerIdsOf(Slice<Report> reports) {
        return reports.getContent().stream()
                .map(Report::getHandledBy)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
    }
}
