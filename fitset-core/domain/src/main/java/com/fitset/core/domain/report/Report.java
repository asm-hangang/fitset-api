package com.fitset.core.domain.report;

import com.fitset.core.domain.common.BaseEntity;
import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.DomainEvents;

@Entity
@Table(
        name = "report",
        uniqueConstraints = @UniqueConstraint(columnNames = {"reporter_id", "target_type", "target_id"}))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Report extends BaseEntity {

    private static final int MAX_DETAIL_LENGTH = 500;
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

    public Report(
            UUID reporterId,
            ReportTargetType targetType,
            UUID targetId,
            UUID targetUserId,
            String targetNickname,
            @Nullable String targetTitle,
            @Nullable String targetContent,
            ReportReason reason,
            @Nullable String detail
    ) {
        if (reporterId.equals(targetUserId)) {
            throw new FitsetClientErrorException(ClientErrorCode.REPORT_SELF_NOT_ALLOWED);
        }
        verifyDetailLength(detail);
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

    private static void verifyDetailLength(@Nullable String detail) {
        if (detail != null && detail.length() > MAX_DETAIL_LENGTH) {
            throw new FitsetClientErrorException(ClientErrorCode.INVALID_REQUEST);
        }
    }

    public static Instant expiredBefore(Instant now) {
        return now.atZone(KST).minusYears(RETENTION_YEARS).toInstant();
    }

    @DomainEvents
    public List<Report> domainEvents() {
        return List.of(this);
    }

    public void verifyReceived() {
        if (status != ReportStatus.RECEIVED) {
            throw new FitsetClientErrorException(ClientErrorCode.REPORT_ALREADY_HANDLED);
        }
    }

    public void handle(ReportStatus status) {
        verifyReceived();
        if (status == ReportStatus.RECEIVED) {
            throw new FitsetClientErrorException(ClientErrorCode.INVALID_REQUEST);
        }
        this.status = status;
    }
}
