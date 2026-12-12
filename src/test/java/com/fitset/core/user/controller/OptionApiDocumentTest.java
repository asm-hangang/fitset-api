package com.fitset.core.user.controller;

import static org.mockito.BDDMockito.given;
import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.get;
import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.put;
import static org.springframework.restdocs.payload.JsonFieldType.ARRAY;
import static org.springframework.restdocs.payload.JsonFieldType.BOOLEAN;
import static org.springframework.restdocs.payload.JsonFieldType.NUMBER;
import static org.springframework.restdocs.payload.JsonFieldType.STRING;
import static org.springframework.restdocs.payload.PayloadDocumentation.fieldWithPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.epages.restdocs.apispec.ResourceSnippetParameters;
import com.fitset.core.user.dto.AvoidedMuscleListResponse;
import com.fitset.core.user.dto.UserSettingResponse;
import com.fitset.global.support.ApiDocumentTestSupport;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

@DisplayName("옵션 API 문서")
class OptionApiDocumentTest extends ApiDocumentTestSupport {

    private static final String TAG = "사용자";
    private static final UUID CHEST_ID = UUID.fromString("0199a1b2-0000-7000-8000-000000001001");

    @Test
    @DisplayName("기피 근육 조회")
    void getAvoidedMuscles() throws Exception {
        given(userPreferenceService.getAvoidedMuscles(LOGIN_USER_ID))
                .willReturn(new AvoidedMuscleListResponse(
                        List.of(new AvoidedMuscleListResponse.MuscleResponse(CHEST_ID, "대흉근"))));

        mockMvc.perform(get("/api/v1/users/me/avoided-muscles").header(HttpHeaders.AUTHORIZATION, bearer()))
                .andExpect(status().isOk())
                .andDo(document(
                        "user-avoided-muscle-list",
                        ResourceSnippetParameters.builder()
                                .tag(TAG)
                                .summary("기피 근육 조회")
                                .description("사용자가 설정한 기피 근육 목록을 반환한다.")
                                .responseFields(
                                        fieldWithPath("items").type(ARRAY).description("기피 근육 목록"),
                                        fieldWithPath("items[].muscleId")
                                                .type(STRING)
                                                .description("근육 ID"),
                                        fieldWithPath("items[].name")
                                                .type(STRING)
                                                .description("근육 이름"))
                                .build()));
    }

    @Test
    @DisplayName("기피 근육 설정")
    void updateAvoidedMuscles() throws Exception {
        mockMvc.perform(put("/api/v1/users/me/avoided-muscles")
                        .header(HttpHeaders.AUTHORIZATION, bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                                """
                                {
                                  "muscleIds": ["%s"]
                                }"""
                                        .formatted(CHEST_ID)))
                .andExpect(status().isNoContent())
                .andDo(document(
                        "user-avoided-muscle-update",
                        ResourceSnippetParameters.builder()
                                .tag(TAG)
                                .summary("기피 근육 설정")
                                .description(
                                        "기피 근육 집합을 전체 교체한다(빈 배열=전체 해제). 같은 근육을 여러 번 보내도 한 번만 설정된다. 없는 근육이 섞이면 404. 본문 없이 204 로 답한다.")
                                .requestFields(
                                        fieldWithPath("muscleIds").type(ARRAY).description("기피 근육 ID 목록. 필수(빈 배열 허용)"))
                                .build()));
    }

    @Test
    @DisplayName("내 설정 조회")
    void getSetting() throws Exception {
        given(userPreferenceService.getSetting(LOGIN_USER_ID))
                .willReturn(new UserSettingResponse(true, true, true, true, 90));

        mockMvc.perform(get("/api/v1/users/me/settings").header(HttpHeaders.AUTHORIZATION, bearer()))
                .andExpect(status().isOk())
                .andDo(document(
                        "user-setting-get",
                        ResourceSnippetParameters.builder()
                                .tag(TAG)
                                .summary("내 설정 조회")
                                .description(
                                        "알림 켜기·끄기, 기본 휴식 시간(초), 운동 기록 자동 공유 설정을 반환한다. 한 번도 저장하지 않았으면 기본값(알림 모두 켬, 휴식 90초, 자동 공유 끔)을 준다.")
                                .responseFields(
                                        fieldWithPath("restEndNotificationEnabled")
                                                .type(BOOLEAN)
                                                .description("휴식 종료 알림 켜짐 여부"),
                                        fieldWithPath("likeNotificationEnabled")
                                                .type(BOOLEAN)
                                                .description("피드 좋아요·댓글 좋아요 푸시 알림 켜짐 여부"),
                                        fieldWithPath("commentNotificationEnabled")
                                                .type(BOOLEAN)
                                                .description("댓글 푸시 알림 켜짐 여부"),
                                        fieldWithPath("followNotificationEnabled")
                                                .type(BOOLEAN)
                                                .description("팔로우 푸시 알림 켜짐 여부"),
                                        fieldWithPath("defaultRest")
                                                .type(NUMBER)
                                                .description("기본 휴식 시간(초)"))
                                .build()));
    }

    @Test
    @DisplayName("내 설정 수정")
    void updateSetting() throws Exception {
        mockMvc.perform(
                        put("/api/v1/users/me/settings")
                                .header(HttpHeaders.AUTHORIZATION, bearer())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                {
                                  "restEndNotificationEnabled": true,
                                  "likeNotificationEnabled": false,
                                  "commentNotificationEnabled": true,
                                  "followNotificationEnabled": true,
                                  "defaultRest": 120
                                }"""))
                .andExpect(status().isNoContent())
                .andDo(document(
                        "user-setting-update",
                        ResourceSnippetParameters.builder()
                                .tag(TAG)
                                .summary("내 설정 수정")
                                .description(
                                        "설정 전체를 교체한다. likeNotificationEnabled 는 피드 좋아요·댓글 좋아요 푸시 알림을 함께 켜고 끈다. 기본 휴식 시간은 0~600초. 본문 없이 204 로 답한다.")
                                .requestFields(
                                        fieldWithPath("restEndNotificationEnabled")
                                                .type(BOOLEAN)
                                                .description("휴식 종료 알림 켜짐 여부. 필수"),
                                        fieldWithPath("likeNotificationEnabled")
                                                .type(BOOLEAN)
                                                .description("피드 좋아요·댓글 좋아요 푸시 알림 켜짐 여부. 필수"),
                                        fieldWithPath("commentNotificationEnabled")
                                                .type(BOOLEAN)
                                                .description("댓글 푸시 알림 켜짐 여부. 필수"),
                                        fieldWithPath("followNotificationEnabled")
                                                .type(BOOLEAN)
                                                .description("팔로우 푸시 알림 켜짐 여부. 필수"),
                                        fieldWithPath("defaultRest")
                                                .type(NUMBER)
                                                .description("기본 휴식 시간(초). 필수, 0~600"))
                                .build()));
    }
}
