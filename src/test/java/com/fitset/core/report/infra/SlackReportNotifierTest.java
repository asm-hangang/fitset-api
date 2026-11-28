package com.fitset.core.report.infra;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;

import com.fitset.core.report.domain.Report;
import com.fitset.core.report.domain.ReportReason;
import com.fitset.core.report.domain.ReportTargetType;
import com.fitset.global.infra.slack.SlackProperties;
import com.fitset.global.infra.slack.SlackWebhookClient;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("슬랙 신고 알림")
class SlackReportNotifierTest {

    private static final String WEBHOOK_URL = "https://hooks.slack.test/services/T/B/R";

    @Mock
    SlackWebhookClient slackWebhookClient;

    SlackReportNotifier notifier;

    @BeforeEach
    void setUp() {
        notifier = new SlackReportNotifier(new SlackProperties("", WEBHOOK_URL, ""), slackWebhookClient);
    }

    @Nested
    @DisplayName("신고를 알릴 때")
    class Notify {

        @Test
        @DisplayName("대상 종류와 사유와 신고 ID 만 신고 웹훅으로 보내고 대상 id 와 닉네임과 본문은 싣지 않는다")
        void sendsOnlyTargetTypeReasonAndReportId() {
            // given
            Report report = new Report(
                    UUID.randomUUID(),
                    ReportTargetType.COMMENT,
                    UUID.randomUUID(),
                    UUID.randomUUID(),
                    "헬린이",
                    null,
                    "광고 링크 도배",
                    ReportReason.OTHER,
                    "같은 댓글을 여러 피드에 남김");

            // when
            notifier.notify(report);

            // then
            ArgumentCaptor<String> text = ArgumentCaptor.forClass(String.class);
            verify(slackWebhookClient).send(eq(WEBHOOK_URL), text.capture());
            assertThat(text.getValue())
                    .contains("COMMENT", "OTHER")
                    .doesNotContain(
                            report.getTargetId().toString(),
                            report.getTargetUserId().toString(),
                            "헬린이",
                            "광고 링크 도배",
                            "같은 댓글을 여러 피드에 남김");
        }
    }
}
