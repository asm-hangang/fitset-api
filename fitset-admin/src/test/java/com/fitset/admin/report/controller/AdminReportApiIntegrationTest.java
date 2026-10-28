package com.fitset.admin.report.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.admin.ApiIntegrationTestSupport;
import com.fitset.core.domain.fixture.auth.AdminAccountFixture;
import com.fitset.core.domain.fixture.report.ReportFixture;
import com.fitset.core.domain.fixture.social.FeedFixture;
import com.fitset.core.domain.fixture.user.UserFixture;
import com.fitset.core.domain.fixture.user.UserProfileFixture;
import com.fitset.core.domain.report.Report;
import com.fitset.core.domain.report.ReportStatus;
import com.fitset.core.domain.report.ReportTargetType;
import com.fitset.core.domain.social.comment.FeedComment;
import com.fitset.core.domain.social.comment.FeedCommentLike;
import com.fitset.core.domain.social.feed.Feed;
import com.fitset.core.domain.social.feed.FeedLike;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

class AdminReportApiIntegrationTest extends ApiIntegrationTestSupport {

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
                        {"status":"%s"}""".formatted(status)));
    }

    private Report findReport(UUID reportId) {
        em.flush();
        em.clear();
        return em.find(Report.class, reportId);
    }

    @Nested
    class 관리자는_신고_목록을_조회할_수_있다 {

        @Test
        void 상태로_거르면_그_상태의_신고만_최신순으로_200() throws Exception {
            // given
            UUID feedId = saveBenchFeed(author);
            UUID handled = reportRepository.save(ReportFixture.report(reporter, ReportTargetType.USER, author, author)).getId();
            updateReport(handled, "DISMISSED");
            UUID received = reportRepository.save(ReportFixture.report(reporter, ReportTargetType.FEED, feedId, author)).getId();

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
        void 상태를_주지_않으면_전체를_200() throws Exception {
            // given
            UUID handled = reportRepository.save(ReportFixture.report(reporter, ReportTargetType.USER, author, author)).getId();
            updateReport(handled, "DISMISSED");
            reportRepository.save(ReportFixture.report(otherReporter, ReportTargetType.USER, author, author));

            // when & then
            mockMvc.perform(get("/api/v1/admin/reports")
                            .header(HttpHeaders.AUTHORIZATION, adminBearer(adminId)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.items.length()").value(2));
        }

        @Test
        void 앱_사용자_토큰이면_401_UNAUTHORIZED() throws Exception {
            mockMvc.perform(get("/api/v1/admin/reports")
                            .header(HttpHeaders.AUTHORIZATION, bearer(reporter)))
                    .andExpect(status().isUnauthorized());
        }
    }

    @Nested
    class 관리자는_신고를_처리할_수_있다 {

        @Test
        void 피드_신고를_조치하면_204_피드가_지워지고_같은_피드의_다른_신고도_조치된다() throws Exception {
            // given
            UUID feedId = saveBenchFeed(author);
            UUID commentId = feedCommentRepository.save(new FeedComment(feedId, reporter, FeedFixture.COMMENT_CONTENT)).getId();
            feedLikeRepository.save(new FeedLike(feedId, reporter));
            UUID reportId = reportRepository.save(ReportFixture.report(reporter, ReportTargetType.FEED, feedId, author)).getId();
            UUID sameTargetReportId = reportRepository.save(ReportFixture.report(otherReporter, ReportTargetType.FEED, feedId, author)).getId();

            // when
            updateReport(reportId, "RESOLVED").andExpect(status().isNoContent());

            // then
            assertThat(findReport(reportId).getStatus()).isEqualTo(ReportStatus.RESOLVED);
            assertThat(findReport(sameTargetReportId).getStatus()).isEqualTo(ReportStatus.RESOLVED);
            assertThat(em.find(Feed.class, feedId)).isNull();
            assertThat(em.find(FeedComment.class, commentId)).isNull();
        }

        @Test
        void 댓글_신고를_조치하면_204_댓글만_지워진다() throws Exception {
            // given
            UUID feedId = saveBenchFeed(reporter);
            UUID commentId = feedCommentRepository.save(new FeedComment(feedId, author, FeedFixture.COMMENT_CONTENT)).getId();
            feedCommentLikeRepository.save(new FeedCommentLike(feedCommentRepository.getById(commentId), reporter));
            UUID reportId = reportRepository.save(ReportFixture.report(reporter, ReportTargetType.COMMENT, commentId, author)).getId();

            // when
            updateReport(reportId, "RESOLVED").andExpect(status().isNoContent());

            // then
            assertThat(em.find(FeedComment.class, commentId)).isNull();
            assertThat(em.find(Feed.class, feedId)).isNotNull();
        }

        @Test
        void 기각하면_204_대상은_남는다() throws Exception {
            // given
            UUID feedId = saveBenchFeed(author);
            UUID reportId = reportRepository.save(ReportFixture.report(reporter, ReportTargetType.FEED, feedId, author)).getId();

            // when
            updateReport(reportId, "DISMISSED").andExpect(status().isNoContent());

            // then
            assertThat(findReport(reportId).getStatus()).isEqualTo(ReportStatus.DISMISSED);
            assertThat(em.find(Feed.class, feedId)).isNotNull();
        }

        @Test
        void 대상이_이미_지워졌어도_조치하면_204() throws Exception {
            // given
            UUID reportId = reportRepository.save(ReportFixture.report(reporter, ReportTargetType.FEED, UUID.randomUUID(), author)).getId();

            // when
            updateReport(reportId, "RESOLVED").andExpect(status().isNoContent());

            // then
            assertThat(findReport(reportId).getStatus()).isEqualTo(ReportStatus.RESOLVED);
        }

        @Test
        void 이미_처리된_신고면_409_REPORT_ALREADY_HANDLED() throws Exception {
            // given
            UUID reportId = reportRepository.save(ReportFixture.report(reporter, ReportTargetType.USER, author, author)).getId();
            updateReport(reportId, "DISMISSED");

            // when & then
            updateReport(reportId, "RESOLVED")
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.code").value("REPORT_ALREADY_HANDLED"));
        }

        @Test
        void 없는_신고면_404_REPORT_NOT_FOUND() throws Exception {
            updateReport(UUID.randomUUID(), "RESOLVED")
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("REPORT_NOT_FOUND"));
        }
    }
}
