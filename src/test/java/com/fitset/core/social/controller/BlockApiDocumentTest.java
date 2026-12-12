package com.fitset.core.social.controller;

import static com.epages.restdocs.apispec.ResourceDocumentation.parameterWithName;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.delete;
import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.get;
import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.put;
import static org.springframework.restdocs.payload.JsonFieldType.ARRAY;
import static org.springframework.restdocs.payload.JsonFieldType.BOOLEAN;
import static org.springframework.restdocs.payload.JsonFieldType.STRING;
import static org.springframework.restdocs.payload.PayloadDocumentation.fieldWithPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.epages.restdocs.apispec.ParameterDescriptorWithType;
import com.epages.restdocs.apispec.ResourceSnippetParameters;
import com.epages.restdocs.apispec.SimpleType;
import com.fitset.core.social.dto.BlockListResponse;
import com.fitset.global.common.PageQuery;
import com.fitset.global.support.ApiDocumentTestSupport;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

@DisplayName("차단 API 문서")
class BlockApiDocumentTest extends ApiDocumentTestSupport {

    private static final String TAG = "소셜";
    private static final UUID OTHER_USER_ID = UUID.fromString("0199a1b2-0000-7000-8000-000000000002");
    private static final String PROFILE_IMAGE_URL = "https://lh3.googleusercontent.com/a/fitset-sample";

    private static final ParameterDescriptorWithType[] PAGE_PARAMETERS = {
        parameterWithName("page")
                .type(SimpleType.INTEGER)
                .description("0 부터 시작하는 페이지 번호. 기본 0. page 를 올려 가며 다음 페이지를 잇고, hasNext 가 false 면 끝이다")
                .optional(),
        parameterWithName("limit")
                .type(SimpleType.INTEGER)
                .description("페이지당 개수 (1~100). 기본 20")
                .optional()
    };

    @Test
    @DisplayName("차단한 사용자 목록")
    void getBlocks() throws Exception {
        given(blockService.getBlocks(eq(LOGIN_USER_ID), eq(PageQuery.of(0, 20))))
                .willReturn(new BlockListResponse(
                        List.of(new BlockListResponse.UserResponse(
                                OTHER_USER_ID, "헬린이", PROFILE_IMAGE_URL, Instant.parse("2026-09-27T12:00:00Z"))),
                        false));

        mockMvc.perform(get("/api/v1/users/me/blocks")
                        .header(HttpHeaders.AUTHORIZATION, bearer())
                        .param("page", "0")
                        .param("limit", "20"))
                .andExpect(status().isOk())
                .andDo(document(
                        "block-list",
                        ResourceSnippetParameters.builder()
                                .tag(TAG)
                                .summary("차단한 사용자 목록")
                                .description("내가 차단한 사용자를 최근 차단한 순으로 조회한다.")
                                .queryParameters(PAGE_PARAMETERS)
                                .responseFields(
                                        fieldWithPath("items").type(ARRAY).description("차단한 사용자 목록"),
                                        fieldWithPath("items[].userId")
                                                .type(STRING)
                                                .description("사용자 ID"),
                                        fieldWithPath("items[].nickname")
                                                .type(STRING)
                                                .description("닉네임"),
                                        fieldWithPath("items[].profileImageUrl")
                                                .type(STRING)
                                                .description("프로필 사진 URL. 없으면 null")
                                                .optional(),
                                        fieldWithPath("items[].blockedAt")
                                                .type(STRING)
                                                .description("차단한 시각"),
                                        fieldWithPath("hasNext").type(BOOLEAN).description("다음 페이지 존재 여부"))
                                .build()));
    }

    @Test
    @DisplayName("차단")
    void createBlock() throws Exception {
        mockMvc.perform(put("/api/v1/users/me/blocks/{userId}", OTHER_USER_ID)
                        .header(HttpHeaders.AUTHORIZATION, bearer()))
                .andExpect(status().isNoContent())
                .andDo(document(
                        "block-create",
                        ResourceSnippetParameters.builder()
                                .tag(TAG)
                                .summary("차단")
                                .description("사용자를 차단한다. 이미 차단했으면 그대로 둔다. 서로의 팔로우를 끊고, 차단을 풀 때까지 양쪽 모두 "
                                        + "상대의 프로필·피드를 볼 수 없고(404) 서로 팔로우·댓글·좋아요할 수 없다. 상대의 댓글은 피드 상세에서 빠지고, "
                                        + "사용자 검색·추천 친구·좋아요 누른 사용자 목록에서도 서로 빠진다. 자기 자신은 차단할 수 없다.")
                                .pathParameters(parameterWithName("userId").description("차단할 사용자 ID"))
                                .build()));
    }

    @Test
    @DisplayName("차단 해제")
    void deleteBlock() throws Exception {
        mockMvc.perform(delete("/api/v1/users/me/blocks/{userId}", OTHER_USER_ID)
                        .header(HttpHeaders.AUTHORIZATION, bearer()))
                .andExpect(status().isNoContent())
                .andDo(document(
                        "block-delete",
                        ResourceSnippetParameters.builder()
                                .tag(TAG)
                                .summary("차단 해제")
                                .description("사용자 차단을 푼다. 차단한 적 없으면 그대로 둔다. 끊긴 팔로우는 되살리지 않는다.")
                                .pathParameters(parameterWithName("userId").description("차단을 풀 사용자 ID"))
                                .build()));
    }
}
