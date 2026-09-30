package com.fitset.report.service;

import com.fitset._common.exception.custom.FitsetClientErrorException;
import com.fitset._common.exception.errorcode.ClientErrorCode;
import com.fitset.report.client.SlackReportNotifier;
import com.fitset.report.domain.Report;
import com.fitset.report.dto.CreateReportRequest;
import com.fitset.report.repository.ReportRepository;
import com.fitset.social.domain.Feed;
import com.fitset.social.domain.FeedComment;
import com.fitset.social.repository.FeedCommentRepository;
import com.fitset.social.repository.FeedRepository;
import com.fitset.user.domain.UserProfile;
import com.fitset.user.repository.UserProfileRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class ReportService {

    private final ReportRepository reportRepository;
    private final FeedRepository feedRepository;
    private final FeedCommentRepository feedCommentRepository;
    private final UserProfileRepository userProfileRepository;
    private final SlackReportNotifier slackReportNotifier;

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
                yield request.toReport(loginUserId, author, feed.getTitle(), feed.getContent());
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
}
