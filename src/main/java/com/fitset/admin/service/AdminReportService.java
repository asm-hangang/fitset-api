package com.fitset.admin.service;

import com.fitset.admin.domain.AdminAccount;
import com.fitset.admin.dto.ReportListResponse;
import com.fitset.admin.dto.UpdateReportRequest;
import com.fitset.admin.repository.AdminAccountRepository;
import com.fitset.domain.report.Report;
import com.fitset.domain.report.ReportRepository;
import com.fitset.domain.report.ReportStatus;
import com.fitset.domain.social.comment.CommentDeletingEvent;
import com.fitset.domain.social.comment.FeedComment;
import com.fitset.domain.social.comment.FeedCommentLikeRepository;
import com.fitset.domain.social.comment.FeedCommentRepository;
import com.fitset.domain.social.feed.domain.Feed;
import com.fitset.domain.social.feed.domain.FeedChangedEvent;
import com.fitset.domain.social.feed.domain.FeedDeletingEvent;
import com.fitset.domain.social.feed.domain.FeedReaction;
import com.fitset.domain.social.feed.domain.FeedReactionChangedEvent;
import com.fitset.domain.social.feed.repository.FeedLikeRepository;
import com.fitset.domain.social.feed.repository.FeedRepository;
import com.fitset.domain.user.profile.UserProfile;
import com.fitset.domain.user.profile.UserProfileRepository;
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
    private final FeedCommentRepository feedCommentRepository;
    private final FeedLikeRepository feedLikeRepository;
    private final FeedCommentLikeRepository feedCommentLikeRepository;
    private final ApplicationEventPublisher eventPublisher;

    @Transactional(readOnly = true)
    public ReportListResponse getReports(
            @Nullable ReportStatus status,
            @Nullable UUID targetUserId,
            PageQuery pageQuery
    ) {
        Slice<Report> reports =
                reportRepository.findPageByStatusAndTargetUserId(status, targetUserId, pageQuery.toPageRequest());

        List<UUID> reporterIds = reports.getContent().stream().map(Report::getReporterId).toList();
        List<UserProfile> reporterProfiles = userProfileRepository.findAllByUserIdIn(reporterIds);

        List<UUID> handlerIds = reports.getContent().stream()
                .map(Report::getHandledBy)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        List<AdminAccount> handlers = adminAccountRepository.findAllByIdIn(handlerIds);

        return ReportListResponse.of(reports, reporterProfiles, handlers);
    }

    @Transactional
    public void updateReport(UUID loginAdminId, UUID reportId, UpdateReportRequest request) {
        Report report = reportRepository.getById(reportId);
        report.verifyReceived();

        List<Report> sameTargetReports = reportRepository.findAllByTargetTypeAndTargetIdAndStatus(
                report.getTargetType(), report.getTargetId(), ReportStatus.RECEIVED);

        Instant now = Instant.now();
        sameTargetReports.forEach(sameTargetReport ->
                sameTargetReport.handle(request.status(), loginAdminId, request.memo(), now));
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
            case FEED -> feedRepository.findById(report.getTargetId()).ifPresent(this::deleteFeed);
            case COMMENT -> feedCommentRepository.findById(report.getTargetId())
                    .ifPresent(this::deleteComment);
            case USER -> {
            }
        }
    }

    private void deleteFeed(Feed feed) {
        eventPublisher.publishEvent(new FeedDeletingEvent(feed.getId()));
        feedCommentLikeRepository.deleteAllByFeedId(feed.getId());
        feedCommentRepository.deleteAllByFeedId(feed.getId());
        feedLikeRepository.deleteAllByFeedId(feed.getId());
        feedRepository.delete(feed);
        eventPublisher.publishEvent(FeedChangedEvent.of(feed.getId()));
    }

    private void deleteComment(FeedComment comment) {
        feedCommentLikeRepository.deleteAllByCommentId(comment.getId());
        eventPublisher.publishEvent(new CommentDeletingEvent(comment.getId()));
        feedCommentRepository.delete(comment);
        eventPublisher.publishEvent(new FeedReactionChangedEvent(comment.getFeedId(), FeedReaction.COMMENT, -1));
    }
}
