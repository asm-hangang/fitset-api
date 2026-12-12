package com.fitset.admin.report.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.admin.support.AcceptanceTestSupport;
import com.fitset.core.report.domain.Report;
import com.fitset.core.report.domain.ReportStatus;
import com.fitset.core.report.domain.ReportTargetType;
import com.fitset.core.social.domain.Feed;
import com.fitset.core.social.domain.FeedComment;
import com.fitset.core.social.domain.FeedCommentLike;
import com.fitset.core.social.domain.FeedLike;
import com.fitset.fixture.auth.AdminAccountFixture;
import com.fitset.fixture.report.ReportFixture;
import com.fitset.fixture.social.FeedFixture;
import com.fitset.fixture.user.UserFixture;
import com.fitset.fixture.user.UserProfileFixture;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

@DisplayName("관리자 신고 관련 기능")
class AdminReportAcceptanceTest extends AcceptanceTestSupport {

    private UUID adminId;
    private UUID reporter;
    private UUID otherReporter;
    private UUID author;

    @BeforeEach
    void setUp() {
        adminId = adminAccountRepository.save(AdminAccountFixture.admin()).getId();
        reporter = userRepository.save(UserFixture.userEntity()).getId();
        otherReporter = userRepository.save(UserFixture.userEntity()).getId();
        author = userRepository.save(UserFixture.userEntity()).getId();
        userProfileRepository.save(UserProfileFixture.profile(reporter, "김진호"));
        userProfileRepository.save(UserProfileFixture.profile(otherReporter, "박서준"));
        userProfileRepository.save(UserProfileFixture.profile(author, "이주한"));
    }

    private ResultActions updateReport(UUID reportId, String status) throws Exception {
        return mockMvc.perform(patch("/api/v1/admin/reports/{reportId}", reportId)
                .header(HttpHeaders.AUTHORIZATION, adminBearer(adminId))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"status":"%s","memo":"운동 후기라 기각"}""".formatted(status)));
    }

    private Report findReport(UUID reportId) {
        em.flush();
        em.clear();
        return em.find(Report.class, reportId);
    }

    @Test
    @DisplayName("상태로 거르면 그 상태의 신고만 최신순으로 200 을 응답한다")
    void getReportsByStatus() throws Exception {
        // given
        UUID feedId = saveBenchFeed(author);
        UUID handled = reportRepository
                .save(ReportFixture.report(reporter, ReportTargetType.USER, author, author))
                .getId();
        updateReport(handled, "DISMISSED");
        UUID received = reportRepository
                .save(ReportFixture.report(reporter, ReportTargetType.FEED, feedId, author))
                .getId();

        // when & then
        mockMvc.perform(get("/api/v1/admin/reports")
                        .param("status", "RECEIVED")
                        .header(HttpHeaders.AUTHORIZATION, adminBearer(adminId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].id").value(received.toString()))
                .andExpect(jsonPath("$.items[0].reporterNickname").value("김진호"))
                .andExpect(jsonPath("$.items[0].targetType").value("FEED"))
                .andExpect(jsonPath("$.hasNext").value(false));
    }

    @Test
    @DisplayName("상태를 주지 않으면 전체를 200 으로 응답한다")
    void getReportsWithoutStatus() throws Exception {
        // given
        UUID handled = reportRepository
                .save(ReportFixture.report(reporter, ReportTargetType.USER, author, author))
                .getId();
        updateReport(handled, "DISMISSED");
        reportRepository.save(ReportFixture.report(otherReporter, ReportTargetType.USER, author, author));

        // when & then
        mockMvc.perform(get("/api/v1/admin/reports").header(HttpHeaders.AUTHORIZATION, adminBearer(adminId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(2));
    }

    @Test
    @DisplayName("대상 사용자로 거르면 그 사람이 받은 신고만 200 으로 응답한다")
    void getReportsOfTargetUser() throws Exception {
        // given
        UUID onAuthor = reportRepository
                .save(ReportFixture.report(reporter, ReportTargetType.USER, author, author))
                .getId();
        reportRepository.save(ReportFixture.report(reporter, ReportTargetType.USER, otherReporter, otherReporter));

        // when & then
        mockMvc.perform(get("/api/v1/admin/reports")
                        .param("targetUserId", author.toString())
                        .header(HttpHeaders.AUTHORIZATION, adminBearer(adminId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].id").value(onAuthor.toString()));
    }

    @Test
    @DisplayName("앱 사용자 토큰이면 401 UNAUTHORIZED 를 응답한다")
    void unauthorizedWithUserToken() throws Exception {
        mockMvc.perform(get("/api/v1/admin/reports").header(HttpHeaders.AUTHORIZATION, bearer(reporter)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("피드 신고를 조치하면 204 이고 피드가 지워지고 같은 피드의 다른 신고도 조치된다")
    void resolveFeedReport() throws Exception {
        // given
        UUID feedId = saveBenchFeed(author);
        UUID commentId = feedCommentRepository
                .save(new FeedComment(feedId, reporter, FeedFixture.COMMENT_CONTENT))
                .getId();
        feedLikeRepository.save(new FeedLike(feedId, reporter));
        UUID reportId = reportRepository
                .save(ReportFixture.report(reporter, ReportTargetType.FEED, feedId, author))
                .getId();
        UUID sameTargetReportId = reportRepository
                .save(ReportFixture.report(otherReporter, ReportTargetType.FEED, feedId, author))
                .getId();

        // when
        updateReport(reportId, "RESOLVED").andExpect(status().isNoContent());

        // then
        assertThat(findReport(reportId).getStatus()).isEqualTo(ReportStatus.RESOLVED);
        assertThat(findReport(sameTargetReportId).getStatus()).isEqualTo(ReportStatus.RESOLVED);
        assertThat(em.find(Feed.class, feedId)).isNull();
        assertThat(em.find(FeedComment.class, commentId)).isNull();
    }

    @Test
    @DisplayName("댓글 신고를 조치하면 204 이고 댓글만 지워진다")
    void resolveCommentReport() throws Exception {
        // given
        UUID feedId = saveBenchFeed(reporter);
        UUID commentId = feedCommentRepository
                .save(new FeedComment(feedId, author, FeedFixture.COMMENT_CONTENT))
                .getId();
        feedCommentLikeRepository.save(
                new FeedCommentLike(feedCommentRepository.findById(commentId).orElseThrow(), reporter));
        UUID reportId = reportRepository
                .save(ReportFixture.report(reporter, ReportTargetType.COMMENT, commentId, author))
                .getId();

        // when
        updateReport(reportId, "RESOLVED").andExpect(status().isNoContent());

        // then
        assertThat(em.find(FeedComment.class, commentId)).isNull();
        assertThat(em.find(Feed.class, feedId)).isNotNull();
    }

    @Test
    @DisplayName("기각하면 204 이고 대상은 남고 처리자·메모가 목록에 보인다")
    void dismissReport() throws Exception {
        // given
        UUID feedId = saveBenchFeed(author);
        UUID reportId = reportRepository
                .save(ReportFixture.report(reporter, ReportTargetType.FEED, feedId, author))
                .getId();

        // when
        updateReport(reportId, "DISMISSED").andExpect(status().isNoContent());

        // then
        assertThat(findReport(reportId).getStatus()).isEqualTo(ReportStatus.DISMISSED);
        assertThat(em.find(Feed.class, feedId)).isNotNull();
        mockMvc.perform(get("/api/v1/admin/reports")
                        .param("status", "DISMISSED")
                        .header(HttpHeaders.AUTHORIZATION, adminBearer(adminId)))
                .andExpect(jsonPath("$.items[0].handlerName").value(AdminAccountFixture.NAME))
                .andExpect(jsonPath("$.items[0].handleMemo").value("운동 후기라 기각"))
                .andExpect(jsonPath("$.items[0].handledAt").isNotEmpty());
    }

    @Test
    @DisplayName("대상이 이미 지워졌어도 조치하면 204 를 응답한다")
    void resolveReportOfDeletedTarget() throws Exception {
        // given
        UUID reportId = reportRepository
                .save(ReportFixture.report(reporter, ReportTargetType.FEED, UUID.randomUUID(), author))
                .getId();

        // when
        updateReport(reportId, "RESOLVED").andExpect(status().isNoContent());

        // then
        assertThat(findReport(reportId).getStatus()).isEqualTo(ReportStatus.RESOLVED);
    }
}
