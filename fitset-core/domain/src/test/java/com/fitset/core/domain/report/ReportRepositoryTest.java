package com.fitset.core.domain.report;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.core.domain.RepositoryTestSupport;
import com.fitset.core.domain.fixture.report.ReportPersister;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;

class ReportRepositoryTest extends RepositoryTestSupport {

    @Autowired
    ReportRepository reportRepository;

    private final UUID feedId = UUID.randomUUID();

    private UUID 신고(UUID targetId, ReportTargetType targetType, ReportStatus status) {
        return ReportPersister.persistReport(em, UUID.randomUUID(), targetType, targetId, UUID.randomUUID(), status);
    }

    @Nested
    class 관리자는_처리_상태로_신고를_거른다 {

        @Test
        void 상태를_고르지_않으면_모두_최신순으로_준다() {
            UUID older = 신고(feedId, ReportTargetType.FEED, ReportStatus.RECEIVED);
            UUID newer = 신고(feedId, ReportTargetType.FEED, ReportStatus.RESOLVED);

            assertThat(reportRepository.findPageByStatus(null, PageRequest.of(0, 20)).getContent())
                    .extracting(Report::getId)
                    .containsExactly(newer, older);
        }

        @Test
        void 상태를_고르면_그_상태만_준다() {
            UUID received = 신고(feedId, ReportTargetType.FEED, ReportStatus.RECEIVED);
            신고(feedId, ReportTargetType.FEED, ReportStatus.DISMISSED);

            assertThat(reportRepository.findPageByStatus(ReportStatus.RECEIVED, PageRequest.of(0, 20)).getContent())
                    .extracting(Report::getId)
                    .containsExactly(received);
        }
    }

    @Nested
    class 같은_대상의_같은_상태_신고를_모은다 {

        @Test
        void 대상_종류_대상_상태가_모두_같아야_모인다() {
            UUID matched = 신고(feedId, ReportTargetType.FEED, ReportStatus.RECEIVED);
            신고(feedId, ReportTargetType.FEED, ReportStatus.RESOLVED);
            신고(feedId, ReportTargetType.COMMENT, ReportStatus.RECEIVED);
            신고(UUID.randomUUID(), ReportTargetType.FEED, ReportStatus.RECEIVED);

            assertThat(reportRepository.findAllByTargetTypeAndTargetIdAndStatus(
                    ReportTargetType.FEED, feedId, ReportStatus.RECEIVED))
                    .extracting(Report::getId)
                    .containsExactly(matched);
        }
    }
}
