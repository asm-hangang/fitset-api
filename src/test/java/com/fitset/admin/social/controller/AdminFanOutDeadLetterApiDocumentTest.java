package com.fitset.admin.social.controller;

import static org.mockito.BDDMockito.given;
import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.get;
import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.post;
import static org.springframework.restdocs.payload.JsonFieldType.ARRAY;
import static org.springframework.restdocs.payload.JsonFieldType.NUMBER;
import static org.springframework.restdocs.payload.JsonFieldType.STRING;
import static org.springframework.restdocs.payload.PayloadDocumentation.fieldWithPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.epages.restdocs.apispec.ResourceSnippetParameters;
import com.fitset.admin.social.dto.FanOutDeadLetterListResponse;
import com.fitset.global.support.ApiDocumentTestSupport;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

@DisplayName("관리자 fan-out DLQ API 문서")
class AdminFanOutDeadLetterApiDocumentTest extends ApiDocumentTestSupport {

    private static final String TAG = "관리자 fan-out DLQ";

    @Test
    @DisplayName("관리자 fan-out DLQ 메시지 조회")
    void getFanOutDeadLetters() throws Exception {
        given(adminFanOutDeadLetterService.getFanOutDeadLetters())
                .willReturn(new FanOutDeadLetterListResponse(
                        1,
                        List.of(new FanOutDeadLetterListResponse.DeadLetterResponse(
                                "5fea7756-0ea4-451a-a703-a558b933e274",
                                "0199a1b2-0000-7000-8000-0000000000f1",
                                Instant.parse("2026-12-01T03:00:00Z")))));

        mockMvc.perform(get("/api/v1/admin/fan-out-dead-letters").header(HttpHeaders.AUTHORIZATION, adminBearer()))
                .andExpect(status().isOk())
                .andDo(document(
                        "admin-fan-out-dead-letters-get",
                        ResourceSnippetParameters.builder()
                                .tag(TAG)
                                .summary("fan-out DLQ 메시지 조회")
                                .description(
                                        "홈 피드 fan-out 에 다섯 번 실패해 DLQ 로 옮겨진 메시지. 건수는 큐가 알려 주는 근삿값이고, 목록은 한 번에 최대 100건까지 읽는다. DLQ 를 쓰지 않는 환경은 0건이다.")
                                .responseFields(
                                        fieldWithPath("count").type(NUMBER).description("DLQ 에 쌓인 메시지 수(근삿값)"),
                                        fieldWithPath("items")
                                                .type(ARRAY)
                                                .description("읽어 온 메시지. 최대 100건, 순서는 정해져 있지 않다"),
                                        fieldWithPath("items[].messageId")
                                                .type(STRING)
                                                .description("큐가 붙인 메시지 식별자"),
                                        fieldWithPath("items[].feedId")
                                                .type(STRING)
                                                .description("fan-out 에 실패한 피드 식별자(메시지 본문 그대로)"),
                                        fieldWithPath("items[].sentAt")
                                                .type(STRING)
                                                .description("메시지를 처음 큐에 보낸 시각"))
                                .build()));
    }

    @Test
    @DisplayName("관리자 fan-out DLQ 메시지 재처리")
    void redriveFanOutDeadLetters() throws Exception {
        mockMvc.perform(post("/api/v1/admin/fan-out-dead-letter-redrives")
                        .header(HttpHeaders.AUTHORIZATION, adminBearer()))
                .andExpect(status().isNoContent())
                .andDo(document(
                        "admin-fan-out-dead-letter-redrives-create",
                        ResourceSnippetParameters.builder()
                                .tag(TAG)
                                .summary("fan-out DLQ 메시지 재처리")
                                .description(
                                        "DLQ 의 메시지를 모두 원래 큐로 되돌려 fan-out 을 다시 시도한다. 옮기는 작업은 큐가 비동기로 하므로 응답 직후에는 건수가 남아 있을 수 있다. fan-out 은 같은 피드를 여러 번 넣어도 결과가 같다.")
                                .build()));
    }
}
