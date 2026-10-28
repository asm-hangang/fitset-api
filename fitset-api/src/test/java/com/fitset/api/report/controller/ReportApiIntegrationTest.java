package com.fitset.api.report.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.api.ApiIntegrationTestSupport;
import com.fitset.api.fixture.social.FeedFixture;
import com.fitset.core.domain.fixture.user.UserFixture;
import com.fitset.core.domain.fixture.user.UserProfileFixture;
import com.fitset.core.domain.report.Report;
import com.fitset.core.domain.report.ReportReason;
import com.fitset.core.domain.report.ReportStatus;
import com.fitset.core.domain.report.ReportTargetType;
import com.fitset.core.domain.social.comment.FeedComment;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.test.web.servlet.ResultActions;

@RecordApplicationEvents
class ReportApiIntegrationTest extends ApiIntegrationTestSupport {

    private UUID me;
    private UUID target;

    @BeforeEach
    void setUpUsers() {
        me = userRepository.save(UserFixture.userEntity()).getId();
        target = userRepository.save(UserFixture.userEntity()).getId();
        userProfileRepository.save(UserProfileFixture.profile(me, "김진호"));
        userProfileRepository.save(UserProfileFixture.profile(target, "이주한"));
    }

    private ResultActions report(String targetType, UUID targetId) throws Exception {
        return mockMvc.perform(post("/api/v1/reports")
                .header(HttpHeaders.AUTHORIZATION, bearer(me))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "targetType": "%s",
                          "targetId": "%s",
                          "reason": "OTHER",
                          "detail": "불쾌한 표현"
                        }""".formatted(targetType, targetId)));
    }

    private List<Report> reports() {
        em.flush();
        em.clear();
        return em.createQuery("select r from Report r", Report.class).getResultList();
    }

    @Nested
    class 사용자는_피드_글을_신고할_수_있다 {

        @Test
        void 신고하면_204이고_글_제목과_작성자_닉네임이_접수_상태로_남는다() throws Exception {
            // given
            UUID feedId = saveBenchFeed(target);

            // when
            report("FEED", feedId).andExpect(status().isNoContent());

            // then
            assertThat(reports())
                    .singleElement()
                    .satisfies(report -> {
                        assertThat(report.getReporterId()).isEqualTo(me);
                        assertThat(report.getTargetType()).isEqualTo(ReportTargetType.FEED);
                        assertThat(report.getTargetId()).isEqualTo(feedId);
                        assertThat(report.getTargetUserId()).isEqualTo(target);
                        assertThat(report.getTargetNickname()).isEqualTo("이주한");
                        assertThat(report.getTargetTitle()).isNotBlank();
                        assertThat(report.getReason()).isEqualTo(ReportReason.OTHER);
                        assertThat(report.getDetail()).isEqualTo("불쾌한 표현");
                        assertThat(report.getStatus()).isEqualTo(ReportStatus.RECEIVED);
                    });
        }

        @Test
        void 같은_글을_또_신고하면_204이고_한_건만_남는다() throws Exception {
            // given
            UUID feedId = saveBenchFeed(target);
            report("FEED", feedId).andExpect(status().isNoContent());

            // when
            report("FEED", feedId).andExpect(status().isNoContent());

            // then
            assertThat(reports()).hasSize(1);
        }

        @Test
        void 내_글이면_400_REPORT_SELF_NOT_ALLOWED() throws Exception {
            UUID feedId = saveBenchFeed(me);

            report("FEED", feedId)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("REPORT_SELF_NOT_ALLOWED"));
        }

        @Test
        void 없는_글이면_404_FEED_NOT_FOUND() throws Exception {
            report("FEED", UUID.randomUUID())
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("FEED_NOT_FOUND"));
        }
    }

    @Nested
    class 사용자는_댓글을_신고할_수_있다 {

        @Test
        void 신고하면_204이고_댓글_본문과_작성자_닉네임이_남는다() throws Exception {
            // given
            UUID feedId = saveBenchFeed(me);
            UUID commentId = feedCommentRepository.save(new FeedComment(feedId, target, FeedFixture.COMMENT_CONTENT)).getId();

            // when
            report("COMMENT", commentId).andExpect(status().isNoContent());

            // then
            assertThat(reports())
                    .singleElement()
                    .satisfies(report -> {
                        assertThat(report.getTargetId()).isEqualTo(commentId);
                        assertThat(report.getTargetUserId()).isEqualTo(target);
                        assertThat(report.getTargetNickname()).isEqualTo("이주한");
                        assertThat(report.getTargetContent()).isEqualTo(FeedFixture.commentRequest().content());
                    });
        }

        @Test
        void 내_댓글이면_400_REPORT_SELF_NOT_ALLOWED() throws Exception {
            UUID feedId = saveBenchFeed(target);
            UUID commentId = feedCommentRepository.save(new FeedComment(feedId, me, FeedFixture.COMMENT_CONTENT)).getId();

            report("COMMENT", commentId)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("REPORT_SELF_NOT_ALLOWED"));
        }

        @Test
        void 없는_댓글이면_404_COMMENT_NOT_FOUND() throws Exception {
            report("COMMENT", UUID.randomUUID())
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("COMMENT_NOT_FOUND"));
        }
    }

    @Nested
    class 사용자는_다른_사용자를_신고할_수_있다 {

        @Test
        void 신고하면_204이고_닉네임이_남는다() throws Exception {
            report("USER", target).andExpect(status().isNoContent());

            assertThat(reports())
                    .singleElement()
                    .satisfies(report -> {
                        assertThat(report.getTargetUserId()).isEqualTo(target);
                        assertThat(report.getTargetNickname()).isEqualTo("이주한");
                    });
        }

        @Test
        void 자기_자신이면_400_REPORT_SELF_NOT_ALLOWED() throws Exception {
            report("USER", me)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("REPORT_SELF_NOT_ALLOWED"));
        }

        @Test
        void 없는_사용자면_404_USER_NOT_FOUND() throws Exception {
            report("USER", UUID.randomUUID())
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("USER_NOT_FOUND"));
        }

        @Test
        void 대상_종류가_잘못되면_400_INVALID_REQUEST() throws Exception {
            report("WORKOUT", target)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        }
    }

    @Nested
    class 신고가_접수되면_운영자_슬랙_알림_대상으로_발행된다 {

        @Test
        void 신고하면_접수된_신고가_발행된다(ApplicationEvents events) throws Exception {
            // given
            UUID feedId = saveBenchFeed(target);

            // when
            report("FEED", feedId).andExpect(status().isNoContent());

            // then
            assertThat(events.stream(Report.class))
                    .extracting(Report::getTargetId)
                    .containsExactly(feedId);
        }
    }
}
