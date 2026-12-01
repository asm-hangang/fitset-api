package com.fitset.admin.social.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

import com.fitset.admin.social.dto.FanOutDeadLetterListResponse;
import com.fitset.core.social.infra.FeedFanOutDeadLetter;
import com.fitset.core.social.infra.FeedFanOutDeadLetterQueue;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("관리자 fan-out DLQ 서비스")
class AdminFanOutDeadLetterServiceTest {

    @Mock
    FeedFanOutDeadLetterQueue feedFanOutDeadLetterQueue;

    @InjectMocks
    AdminFanOutDeadLetterService adminFanOutDeadLetterService;

    @Nested
    @DisplayName("DLQ 메시지를 조회할 때")
    class GetFanOutDeadLetters {

        @Test
        @DisplayName("큐의 전체 건수와 읽어 온 메시지를 함께 돌려준다")
        void returnsCountAndMessages() {
            // given
            Instant sentAt = Instant.parse("2026-12-01T03:00:00Z");
            given(feedFanOutDeadLetterQueue.peek())
                    .willReturn(
                            List.of(new FeedFanOutDeadLetter("m1", "0199a1b2-0000-7000-8000-0000000000f1", sentAt)));
            given(feedFanOutDeadLetterQueue.count()).willReturn(120L);

            // when
            FanOutDeadLetterListResponse response = adminFanOutDeadLetterService.getFanOutDeadLetters();

            // then
            assertThat(response.count()).isEqualTo(120);
            assertThat(response.items())
                    .extracting("messageId", "feedId", "sentAt")
                    .containsExactly(tuple("m1", "0199a1b2-0000-7000-8000-0000000000f1", sentAt));
        }
    }

    @Nested
    @DisplayName("DLQ 메시지를 재처리할 때")
    class RedriveFanOutDeadLetters {

        @Test
        @DisplayName("DLQ 의 메시지를 원래 큐로 되돌린다")
        void redrives() {
            adminFanOutDeadLetterService.redriveFanOutDeadLetters();

            verify(feedFanOutDeadLetterQueue).redrive();
        }
    }
}
