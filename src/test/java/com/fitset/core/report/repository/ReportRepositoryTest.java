package com.fitset.core.report.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.core.report.domain.Report;
import com.fitset.core.report.domain.ReportStatus;
import com.fitset.core.report.domain.ReportTargetType;
import com.fitset.core.support.RepositoryTestSupport;
import com.fitset.fixture.report.ReportFixture;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;

@DisplayName("신고 리포지토리")
class ReportRepositoryTest extends RepositoryTestSupport {

    private final UUID feedId = UUID.randomUUID();

    private UUID reportOf(UUID targetId, ReportTargetType targetType, ReportStatus status) {
        return reportRepository
                .save(ReportFixture.report(UUID.randomUUID(), targetType, targetId, UUID.randomUUID(), status))
                .getId();
    }

    @Nested
    @DisplayName("상태·대상 사용자로 신고 페이지를 조회할 때")
    class FindPageByStatusAndTargetUserId {

        @Test
        @DisplayName("상태를 고르지 않으면 모두 최신순으로 준다")
        void returnsAllLatestFirstWhenNoStatus() {
            UUID older = reportOf(feedId, ReportTargetType.FEED, ReportStatus.RECEIVED);
            UUID newer = reportOf(feedId, ReportTargetType.FEED, ReportStatus.RESOLVED);

            assertThat(reportRepository
                            .findPageByStatusAndTargetUserId(null, null, PageRequest.of(0, 20))
                            .getContent())
                    .extracting(Report::getId)
                    .containsExactly(newer, older);
        }

        @Test
        @DisplayName("상태를 고르면 그 상태만 준다")
        void returnsOnlySelectedStatus() {
            UUID received = reportOf(feedId, ReportTargetType.FEED, ReportStatus.RECEIVED);
            reportOf(feedId, ReportTargetType.FEED, ReportStatus.DISMISSED);

            assertThat(reportRepository
                            .findPageByStatusAndTargetUserId(ReportStatus.RECEIVED, null, PageRequest.of(0, 20))
                            .getContent())
                    .extracting(Report::getId)
                    .containsExactly(received);
        }

        @Test
        @DisplayName("대상 사용자를 고르면 그 사람이 받은 신고만 준다")
        void returnsOnlyReportsOnSelectedTargetUser() {
            UUID targetUserId = UUID.randomUUID();
            UUID onTarget = reportRepository
                    .save(ReportFixture.report(UUID.randomUUID(), ReportTargetType.USER, targetUserId, targetUserId))
                    .getId();
            reportOf(feedId, ReportTargetType.FEED, ReportStatus.RECEIVED);

            assertThat(reportRepository
                            .findPageByStatusAndTargetUserId(null, targetUserId, PageRequest.of(0, 20))
                            .getContent())
                    .extracting(Report::getId)
                    .containsExactly(onTarget);
        }
    }

    @Nested
    @DisplayName("같은 대상의 같은 상태 신고를 모을 때")
    class FindAllByTargetAndStatus {

        @Test
        @DisplayName("대상 종류·대상·상태가 모두 같아야 모인다")
        void matchesOnlyWhenTypeTargetAndStatusEqual() {
            UUID matched = reportOf(feedId, ReportTargetType.FEED, ReportStatus.RECEIVED);
            reportOf(feedId, ReportTargetType.FEED, ReportStatus.RESOLVED);
            reportOf(feedId, ReportTargetType.COMMENT, ReportStatus.RECEIVED);
            reportOf(UUID.randomUUID(), ReportTargetType.FEED, ReportStatus.RECEIVED);

            assertThat(reportRepository.findAllByTargetTypeAndTargetIdAndStatus(
                            ReportTargetType.FEED, feedId, ReportStatus.RECEIVED))
                    .extracting(Report::getId)
                    .containsExactly(matched);
        }
    }
}
