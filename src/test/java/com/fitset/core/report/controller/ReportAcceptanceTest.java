package com.fitset.core.report.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.core.report.domain.Report;
import com.fitset.core.report.domain.ReportReason;
import com.fitset.core.report.domain.ReportStatus;
import com.fitset.core.report.domain.ReportTargetType;
import com.fitset.core.report.event.ReportCreatedEvent;
import com.fitset.core.social.domain.FeedComment;
import com.fitset.core.support.AcceptanceTestSupport;
import com.fitset.fixture.social.FeedFixture;
import com.fitset.fixture.user.UserFixture;
import com.fitset.fixture.user.UserProfileFixture;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.test.web.servlet.ResultActions;

@RecordApplicationEvents
@DisplayName("신고 관련 기능")
class ReportAcceptanceTest extends AcceptanceTestSupport {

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

    @Test
    @DisplayName("피드 글을 신고하면 204 이고 글 제목과 작성자 닉네임이 접수 상태로 남는다")
    void reportFeed() throws Exception {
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
    @DisplayName("같은 글을 또 신고하면 204 이고 한 건만 남는다")
    void reportFeedTwice() throws Exception {
        // given
        UUID feedId = saveBenchFeed(target);
        report("FEED", feedId).andExpect(status().isNoContent());

        // when
        report("FEED", feedId).andExpect(status().isNoContent());

        // then
        assertThat(reports()).hasSize(1);
    }

    @Test
    @DisplayName("댓글을 신고하면 204 이고 댓글 본문과 작성자 닉네임이 남는다")
    void reportComment() throws Exception {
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
    @DisplayName("다른 사용자를 신고하면 204 이고 닉네임이 남는다")
    void reportUser() throws Exception {
        report("USER", target).andExpect(status().isNoContent());

        assertThat(reports())
                .singleElement()
                .satisfies(report -> {
                    assertThat(report.getTargetUserId()).isEqualTo(target);
                    assertThat(report.getTargetNickname()).isEqualTo("이주한");
                });
    }

    @Test
    @DisplayName("신고하면 접수된 신고가 운영자 슬랙 알림 대상으로 발행된다")
    void publishReportOnReceived(ApplicationEvents events) throws Exception {
        // given
        UUID feedId = saveBenchFeed(target);

        // when
        report("FEED", feedId).andExpect(status().isNoContent());

        // then
        assertThat(events.stream(ReportCreatedEvent.class).map(ReportCreatedEvent::report))
                .extracting(Report::getTargetId)
                .containsExactly(feedId);
    }
}
