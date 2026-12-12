package com.fitset.core.training.controller;

import static org.mockito.BDDMockito.given;
import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.get;
import static org.springframework.restdocs.payload.JsonFieldType.ARRAY;
import static org.springframework.restdocs.payload.JsonFieldType.NUMBER;
import static org.springframework.restdocs.payload.JsonFieldType.STRING;
import static org.springframework.restdocs.payload.PayloadDocumentation.fieldWithPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.epages.restdocs.apispec.ResourceSnippetParameters;
import com.fitset.core.training.dto.MuscleRecoveryListResponse;
import com.fitset.global.support.ApiDocumentTestSupport;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

@DisplayName("근육 회복도 API 문서")
class MuscleRecoveryApiDocumentTest extends ApiDocumentTestSupport {

    private static final String TAG = "회복도";

    @Test
    @DisplayName("부위별 근육 회복도 조회")
    void getMuscleRecoveries() throws Exception {
        given(muscleRecoveryService.getMuscleRecoveries(LOGIN_USER_ID))
                .willReturn(new MuscleRecoveryListResponse(List.of(
                        new MuscleRecoveryListResponse.MuscleRecoveryResponse(
                                UUID.fromString("0199a1b2-0000-7000-8000-000000000501"),
                                "가슴",
                                42,
                                Instant.parse("2026-09-29T06:30:00Z")),
                        new MuscleRecoveryListResponse.MuscleRecoveryResponse(
                                UUID.fromString("0199a1b2-0000-7000-8000-000000000502"), "삼두", 95, null))));

        mockMvc.perform(get("/api/v1/muscles/recovery").header(HttpHeaders.AUTHORIZATION, bearer()))
                .andExpect(status().isOk())
                .andDo(document(
                        "recovery-list",
                        ResourceSnippetParameters.builder()
                                .tag(TAG)
                                .summary("부위별 근육 회복도 조회")
                                .description(
                                        """
                                본인 운동 기록으로 지금 부위마다 얼마나 회복됐는지를 돌려준다. 자극이 없었던 부위까지 전 부위가 나오고, 회복도가 낮은 부위가 먼저 온다.
                                recoveryRate 는 0~100 이다. 운동에서 센 세트 수를 주 자극 1.0 · 보조 자극 0.5 로 나눠 갖고, 운동이 끝난 뒤 지난 시간만큼 부위별 반감기로 줄인 뒤,
                                숙련도별 감당 한계와 견줘 매긴다. 한계만큼 남아 있으면 0 이다.
                                readyAt 은 회복도가 90 에 닿는 시각이고, 이미 90 이상이면 null 이다.""")
                                .responseFields(
                                        fieldWithPath("items").type(ARRAY).description("부위별 회복도 (회복도 오름차순)"),
                                        fieldWithPath("items[].muscleId")
                                                .type(STRING)
                                                .description("근육 ID"),
                                        fieldWithPath("items[].name")
                                                .type(STRING)
                                                .description("근육 이름"),
                                        fieldWithPath("items[].recoveryRate")
                                                .type(NUMBER)
                                                .description("회복도 (0~100)"),
                                        fieldWithPath("items[].readyAt")
                                                .type(STRING)
                                                .description("회복도가 90 에 닿는 시각. 이미 90 이상이면 null")
                                                .optional())
                                .build()));
    }
}
