package com.fitset.core.report.domain;

import com.fitset.global.common.BaseEntity;
import com.fitset.global.exception.FitsetClientErrorException;
import com.fitset.global.exception.code.ClientErrorCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.time.ZoneId;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.jspecify.annotations.Nullable;

@Entity
@Table(
        name = "report",
        uniqueConstraints = @UniqueConstraint(columnNames = {"reporter_id", "target_type", "target_id"}))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Report extends BaseEntity {

    private static final int MAX_TEXT_LENGTH = 500;
    private static final ZoneId KST = ZoneId.of("Asia/Seoul");
    private static final int RETENTION_YEARS = 1;

    @Column(name = "reporter_id", nullable = false)
    private UUID reporterId;

    @Enumerated(EnumType.STRING)
    @Column(name = "target_type", nullable = false)
    private ReportTargetType targetType;

    @Column(name = "target_id", nullable = false)
    private UUID targetId;

    @Column(name = "target_user_id", nullable = false)
    private UUID targetUserId;

    @Column(name = "target_nickname", nullable = false)
    private String targetNickname;

    @Column(name = "target_title")
    private @Nullable String targetTitle;

    @Column(name = "target_content", length = 500)
    private @Nullable String targetContent;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ReportReason reason;

    @Column(length = 500)
    private @Nullable String detail;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ReportStatus status;

    @Column(name = "handled_by")
    private @Nullable UUID handledBy;

    @Column(name = "handled_at")
    private @Nullable Instant handledAt;

    @Column(name = "handle_memo", length = MAX_TEXT_LENGTH)
    private @Nullable String handleMemo;

    public Report(
            UUID reporterId,
            ReportTargetType targetType,
            UUID targetId,
            UUID targetUserId,
            String targetNickname,
            @Nullable String targetTitle,
            @Nullable String targetContent,
            ReportReason reason,
            @Nullable String detail) {
        if (reporterId.equals(targetUserId)) {
            throw new FitsetClientErrorException(ClientErrorCode.REPORT_SELF_NOT_ALLOWED);
        }
        verifyTextLength(detail);
        this.reporterId = reporterId;
        this.targetType = targetType;
        this.targetId = targetId;
        this.targetUserId = targetUserId;
        this.targetNickname = targetNickname;
        this.targetTitle = targetTitle;
        this.targetContent = targetContent;
        this.reason = reason;
        this.detail = detail;
        this.status = ReportStatus.RECEIVED;
    }

    private static void verifyTextLength(@Nullable String text) {
        if (text != null && text.length() > MAX_TEXT_LENGTH) {
            throw new FitsetClientErrorException(ClientErrorCode.INVALID_REQUEST);
        }
    }

    public static Instant expiredBefore(Instant now) {
        return now.atZone(KST).minusYears(RETENTION_YEARS).toInstant();
    }

    public void verifyReceived() {
        if (status != ReportStatus.RECEIVED) {
            throw new FitsetClientErrorException(ClientErrorCode.REPORT_ALREADY_HANDLED);
        }
    }

    public void handle(ReportStatus status, UUID adminId, @Nullable String memo, Instant now) {
        verifyReceived();
        if (status == ReportStatus.RECEIVED) {
            throw new FitsetClientErrorException(ClientErrorCode.INVALID_REQUEST);
        }
        String trimmedMemo = memo == null || memo.isBlank() ? null : memo.strip();
        verifyTextLength(trimmedMemo);
        this.status = status;
        this.handledBy = adminId;
        this.handledAt = now;
        this.handleMemo = trimmedMemo;
    }
}
