package com.fitset.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.domain.report.Report;
import com.fitset.domain.report.ReportTargetType;
import com.fitset.fixture.report.ReportFixture;
import java.nio.ByteBuffer;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

@DisplayName("내부 주기 작업 기능")
class InternalAcceptanceTest extends AcceptanceTestSupport {

    @Autowired
    JdbcTemplate jdbcTemplate;

    @Test
    @DisplayName("만료된 신고를 지우면 204 이고 보관 기간이 지난 신고만 지워진다")
    void purgeExpiredReports() throws Exception {
        // given
        Report expired = reportRepository.saveAndFlush(
                ReportFixture.report(UUID.randomUUID(), ReportTargetType.USER, UUID.randomUUID(), UUID.randomUUID()));
        Report kept = reportRepository.saveAndFlush(
                ReportFixture.report(UUID.randomUUID(), ReportTargetType.USER, UUID.randomUUID(), UUID.randomUUID()));
        jdbcTemplate.update("update report set created_at = ? where id = ?",
                Timestamp.from(Report.expiredBefore(Instant.now()).minus(1, ChronoUnit.DAYS)),
                uuidBytesOf(expired.getId()));

        // when
        mockMvc.perform(delete("/internal/v1/expired-reports"))
                .andExpect(status().isNoContent());

        // then
        assertThat(reportRepository.findAll()).extracting(Report::getId).containsExactly(kept.getId());
    }

    private static byte[] uuidBytesOf(UUID id) {
        return ByteBuffer.allocate(16)
                .putLong(id.getMostSignificantBits())
                .putLong(id.getLeastSignificantBits())
                .array();
    }
}
