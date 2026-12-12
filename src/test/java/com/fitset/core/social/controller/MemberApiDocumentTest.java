package com.fitset.core.social.controller;

import static com.epages.restdocs.apispec.ResourceDocumentation.parameterWithName;
import static org.mockito.BDDMockito.given;
import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.get;
import static org.springframework.restdocs.payload.JsonFieldType.ARRAY;
import static org.springframework.restdocs.payload.JsonFieldType.BOOLEAN;
import static org.springframework.restdocs.payload.JsonFieldType.NUMBER;
import static org.springframework.restdocs.payload.JsonFieldType.STRING;
import static org.springframework.restdocs.payload.PayloadDocumentation.fieldWithPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.epages.restdocs.apispec.ParameterDescriptorWithType;
import com.epages.restdocs.apispec.ResourceSnippetParameters;
import com.epages.restdocs.apispec.SimpleType;
import com.fitset.core.social.dto.SocialProfileResponse;
import com.fitset.core.social.dto.UserListResponse;
import com.fitset.global.common.PageQuery;
import com.fitset.global.support.ApiDocumentTestSupport;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.restdocs.payload.FieldDescriptor;

@DisplayName("사용자 API 문서")
class MemberApiDocumentTest extends ApiDocumentTestSupport {

    private static final String TAG = "소셜";
    private static final UUID OTHER_USER_ID = UUID.fromString("0199a1b2-0000-7000-8000-000000000002");
    private static final String PROFILE_IMAGE_URL = "https://lh3.googleusercontent.com/a/fitset-sample";

    private static final FieldDescriptor[] FOLLOW_USER_PAGE_FIELDS = {
        fieldWithPath("items").type(ARRAY).description("사용자 목록"),
        fieldWithPath("items[].userId").type(STRING).description("사용자 ID"),
        fieldWithPath("items[].nickname").type(STRING).description("닉네임"),
        fieldWithPath("items[].profileImageUrl")
                .type(STRING)
                .description("프로필 사진 URL. 없으면 null")
                .optional(),
        fieldWithPath("items[].followerCount").type(NUMBER).description("팔로워 수"),
        fieldWithPath("items[].followedByMe").type(BOOLEAN).description("내가 팔로우 중인지"),
        fieldWithPath("hasNext").type(BOOLEAN).description("다음 페이지 존재 여부")
    };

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
    @DisplayName("사용자 프로필 조회")
    void getProfile() throws Exception {
        given(memberService.getProfile(LOGIN_USER_ID, OTHER_USER_ID))
                .willReturn(new SocialProfileResponse(OTHER_USER_ID, "헬린이", PROFILE_IMAGE_URL, 58, 6, 42, 17, true));

        mockMvc.perform(get("/api/v1/users/{userId}/profile", OTHER_USER_ID)
                        .header(HttpHeaders.AUTHORIZATION, bearer()))
                .andExpect(status().isOk())
                .andDo(document(
                        "social-profile",
                        ResourceSnippetParameters.builder()
                                .tag(TAG)
                                .summary("사용자 프로필 조회")
                                .description(
                                        "다른 사용자의 프로필을 운동 수·팔로워 수·팔로잉 수, 내가 팔로우 중인지와 함께 조회한다. 운동 수는 공유 여부와 관계없이 그 사용자의 운동 기록 개수다(삭제한 기록 제외). 주간 스트릭은 KST 월~일 한 주에 운동이 1회 이상 있는 주가 몇 주 연속인지다. 이번 주에 아직 운동이 없으면 지난주부터 센다. 없는 사용자이거나 나와 차단 관계면 404.")
                                .pathParameters(parameterWithName("userId").description("사용자 ID"))
                                .responseFields(
                                        fieldWithPath("userId").type(STRING).description("사용자 ID"),
                                        fieldWithPath("nickname").type(STRING).description("닉네임"),
                                        fieldWithPath("profileImageUrl")
                                                .type(STRING)
                                                .description("프로필 사진 URL. 없으면 null")
                                                .optional(),
                                        fieldWithPath("workoutCount")
                                                .type(NUMBER)
                                                .description("운동 기록 수"),
                                        fieldWithPath("weeklyStreak")
                                                .type(NUMBER)
                                                .description("주간 스트릭 (연속 주 수)"),
                                        fieldWithPath("followerCount")
                                                .type(NUMBER)
                                                .description("팔로워 수"),
                                        fieldWithPath("followingCount")
                                                .type(NUMBER)
                                                .description("팔로잉 수"),
                                        fieldWithPath("followedByMe")
                                                .type(BOOLEAN)
                                                .description("내가 팔로우 중인지"))
                                .build()));
    }

    @Test
    @DisplayName("사용자 검색")
    void getUsers() throws Exception {
        given(memberService.getUsers(LOGIN_USER_ID, "헬린", PageQuery.of(0, 20)))
                .willReturn(new UserListResponse(
                        List.of(new UserListResponse.UserResponse(OTHER_USER_ID, "헬린이", PROFILE_IMAGE_URL, 42, true)),
                        false));

        mockMvc.perform(get("/api/v1/users")
                        .header(HttpHeaders.AUTHORIZATION, bearer())
                        .param("nickname", "헬린")
                        .param("page", "0")
                        .param("limit", "20"))
                .andExpect(status().isOk())
                .andDo(document(
                        "social-user-search",
                        ResourceSnippetParameters.builder()
                                .tag(TAG)
                                .summary("사용자 검색")
                                .description(
                                        "닉네임이 검색어로 시작하는 사용자를 닉네임순으로 조회한다. 나 자신과 나와 차단 관계인 사용자는 빠진다. 항목마다 팔로워 수와 내가 팔로우 중인지를 함께 준다. 검색어가 비면 400.")
                                .queryParameters(
                                        parameterWithName("nickname").description("닉네임 검색어 (앞뒤 공백은 떼고 앞부분 일치). 필수"),
                                        PAGE_PARAMETERS[0],
                                        PAGE_PARAMETERS[1])
                                .responseFields(FOLLOW_USER_PAGE_FIELDS)
                                .build()));
    }

    @Test
    @DisplayName("추천 친구")
    void getRecommendedUsers() throws Exception {
        given(memberService.getRecommendedUsers(LOGIN_USER_ID, PageQuery.of(0, 20)))
                .willReturn(new UserListResponse(
                        List.of(new UserListResponse.UserResponse(OTHER_USER_ID, "헬린이", PROFILE_IMAGE_URL, 42, false)),
                        true));

        mockMvc.perform(get("/api/v1/users/recommendations")
                        .header(HttpHeaders.AUTHORIZATION, bearer())
                        .param("page", "0")
                        .param("limit", "20"))
                .andExpect(status().isOk())
                .andDo(document(
                        "social-user-recommendations",
                        ResourceSnippetParameters.builder()
                                .tag(TAG)
                                .summary("추천 친구")
                                .description(
                                        "내가 아직 팔로우하지 않은 사용자를 팔로워 많은 순으로 조회한다. 나 자신과 나와 차단 관계인 사용자는 빠진다. 아직 팔로우하지 않은 사용자만 오므로 followedByMe 는 항상 false 다.")
                                .queryParameters(PAGE_PARAMETERS)
                                .responseFields(FOLLOW_USER_PAGE_FIELDS)
                                .build()));
    }
}
