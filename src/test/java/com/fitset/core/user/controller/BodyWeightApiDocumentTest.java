package com.fitset.core.user.controller;

import static com.epages.restdocs.apispec.ResourceDocumentation.parameterWithName;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.delete;
import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.get;
import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.post;
import static org.springframework.restdocs.payload.JsonFieldType.ARRAY;
import static org.springframework.restdocs.payload.JsonFieldType.NUMBER;
import static org.springframework.restdocs.payload.JsonFieldType.STRING;
import static org.springframework.restdocs.payload.PayloadDocumentation.fieldWithPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.epages.restdocs.apispec.ResourceSnippetParameters;
import com.fitset.core.user.dto.BodyWeightHistoryListResponse;
import com.fitset.core.user.dto.CreateBodyWeightHistoryResponse;
import com.fitset.global.support.ApiDocumentTestSupport;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

@DisplayName("체중 기록 API 문서")
class BodyWeightApiDocumentTest extends ApiDocumentTestSupport {

    private static final String TAG = "사용자";
    private static final UUID BODY_WEIGHT_HISTORY_ID = UUID.fromString("0199a1b2-0000-7000-8000-000000000901");

    @Test
    @DisplayName("체중 기록 생성")
    void createBodyWeightHistory() throws Exception {
        given(bodyWeightService.createBodyWeightHistory(eq(LOGIN_USER_ID), any()))
                .willReturn(new CreateBodyWeightHistoryResponse(BODY_WEIGHT_HISTORY_ID));

        mockMvc.perform(
                        post("/api/v1/body-weight-logs")
                                .header(HttpHeaders.AUTHORIZATION, bearer())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                {
                                  "weight": 72.3,
                                  "measuredAt": "2026-09-27T07:30:00Z"
                                }"""))
                .andExpect(status().isCreated())
                .andDo(document(
                        "user-body-weight-create",
                        ResourceSnippetParameters.builder()
                                .tag(TAG)
                                .summary("체중 기록 생성")
                                .description("체중 측정값을 기록하고 만들어진 식별자를 돌려준다.")
                                .requestFields(
                                        fieldWithPath("weight").type(NUMBER).description("체중(kg). 필수, 20~300"),
                                        fieldWithPath("measuredAt")
                                                .type(STRING)
                                                .description("측정 시각 (ISO-8601). 필수, 지금보다 5분 넘게 뒤일 수 없다"))
                                .responseFields(fieldWithPath("bodyWeightHistoryId")
                                        .type(STRING)
                                        .description("만들어진 체중 기록 ID"))
                                .build()));
    }

    @Test
    @DisplayName("체중 기록 목록 조회")
    void getBodyWeightHistories() throws Exception {
        given(bodyWeightService.getBodyWeightHistories(LOGIN_USER_ID))
                .willReturn(new BodyWeightHistoryListResponse(
                        List.of(new BodyWeightHistoryListResponse.BodyWeightHistoryResponse(
                                BODY_WEIGHT_HISTORY_ID,
                                new BigDecimal("72.3"),
                                Instant.parse("2026-09-27T07:30:00Z")))));

        mockMvc.perform(get("/api/v1/body-weight-logs").header(HttpHeaders.AUTHORIZATION, bearer()))
                .andExpect(status().isOk())
                .andDo(document(
                        "user-body-weight-list",
                        ResourceSnippetParameters.builder()
                                .tag(TAG)
                                .summary("체중 기록 목록")
                                .description("본인 체중 기록 전건을 측정일 최신순으로 조회한다.")
                                .responseFields(
                                        fieldWithPath("items").type(ARRAY).description("체중 기록 목록"),
                                        fieldWithPath("items[].id").type(STRING).description("체중 기록 ID"),
                                        fieldWithPath("items[].weight")
                                                .type(NUMBER)
                                                .description("체중(kg)"),
                                        fieldWithPath("items[].measuredAt")
                                                .type(STRING)
                                                .description("측정 시각"))
                                .build()));
    }

    @Test
    @DisplayName("체중 기록 삭제")
    void deleteBodyWeightHistory() throws Exception {
        mockMvc.perform(delete("/api/v1/body-weight-logs/{bodyWeightHistoryId}", BODY_WEIGHT_HISTORY_ID)
                        .header(HttpHeaders.AUTHORIZATION, bearer()))
                .andExpect(status().isNoContent())
                .andDo(document(
                        "user-body-weight-delete",
                        ResourceSnippetParameters.builder()
                                .tag(TAG)
                                .summary("체중 기록 삭제")
                                .description("체중 기록 1건을 삭제한다. 본인 소유만. 본문 없이 204 로 답한다.")
                                .pathParameters(
                                        parameterWithName("bodyWeightHistoryId").description("체중 기록 ID"))
                                .build()));
    }
}
