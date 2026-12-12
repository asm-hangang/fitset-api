package com.fitset.admin.user.controller;

import static org.mockito.BDDMockito.given;
import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.get;
import static org.springframework.restdocs.payload.JsonFieldType.ARRAY;
import static org.springframework.restdocs.payload.JsonFieldType.BOOLEAN;
import static org.springframework.restdocs.payload.JsonFieldType.NUMBER;
import static org.springframework.restdocs.payload.JsonFieldType.OBJECT;
import static org.springframework.restdocs.payload.JsonFieldType.STRING;
import static org.springframework.restdocs.payload.PayloadDocumentation.fieldWithPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.epages.restdocs.apispec.ResourceDocumentation;
import com.epages.restdocs.apispec.ResourceSnippetParameters;
import com.epages.restdocs.apispec.SimpleType;
import com.fitset.admin.user.dto.UserDetailResponse;
import com.fitset.admin.user.dto.UserListResponse;
import com.fitset.core.auth.domain.AuthProvider;
import com.fitset.core.user.domain.Gender;
import com.fitset.core.user.domain.Level;
import com.fitset.core.user.domain.WorkoutGoal;
import com.fitset.global.common.PageQuery;
import com.fitset.global.support.ApiDocumentTestSupport;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

@DisplayName("관리자 사용자 API 문서")
class AdminUserApiDocumentTest extends ApiDocumentTestSupport {

    private static final String TAG = "관리자 사용자";
    private static final UUID USER_ID = UUID.fromString("0199a1b2-0000-7000-8000-000000000002");

    @Test
    @DisplayName("관리자 사용자 목록 조회")
    void getUsers() throws Exception {
        given(adminUserService.getUsers("진호", PageQuery.of(0, 20)))
                .willReturn(new UserListResponse(
                        List.of(new UserListResponse.UserResponse(
                                USER_ID,
                                "김진호",
                                "jinho@kakao.com",
                                AuthProvider.KAKAO,
                                Instant.parse("2026-09-01T03:00:00Z"))),
                        false));

        mockMvc.perform(get("/api/v1/admin/users")
                        .param("keyword", "진호")
                        .param("page", "0")
                        .param("limit", "20")
                        .header(HttpHeaders.AUTHORIZATION, adminBearer()))
                .andExpect(status().isOk())
                .andDo(document(
                        "admin-user-list",
                        ResourceSnippetParameters.builder()
                                .tag(TAG)
                                .summary("사용자 목록 조회")
                                .description(
                                        "가입 최신순으로 한 페이지씩 돌려준다. 검색어가 있으면 닉네임 또는 이메일에 포함된 사용자만. 프로필을 아직 만들지 않은 사용자도 나온다(닉네임 null).")
                                .queryParameters(
                                        ResourceDocumentation.parameterWithName("keyword")
                                                .description("닉네임·이메일 검색어. 생략하면 전체")
                                                .optional(),
                                        ResourceDocumentation.parameterWithName("page")
                                                .type(SimpleType.INTEGER)
                                                .description("0 부터 시작하는 페이지 번호. 기본 0")
                                                .optional(),
                                        ResourceDocumentation.parameterWithName("limit")
                                                .type(SimpleType.INTEGER)
                                                .description("페이지당 개수(1~100). 기본 20")
                                                .optional())
                                .responseFields(
                                        fieldWithPath("items").type(ARRAY).description("사용자 목록"),
                                        fieldWithPath("items[].id").type(STRING).description("사용자 ID"),
                                        fieldWithPath("items[].nickname")
                                                .type(STRING)
                                                .description("닉네임. 프로필이 없으면 null")
                                                .optional(),
                                        fieldWithPath("items[].email")
                                                .type(STRING)
                                                .description("소셜 계정 이메일"),
                                        fieldWithPath("items[].provider")
                                                .type(STRING)
                                                .description("가입 경로(KAKAO·GOOGLE)"),
                                        fieldWithPath("items[].createdAt")
                                                .type(STRING)
                                                .description("가입 시각(UTC)"),
                                        fieldWithPath("hasNext").type(BOOLEAN).description("다음 페이지 여부"))
                                .build()));
    }

    @Test
    @DisplayName("관리자 사용자 상세 조회")
    void getUser() throws Exception {
        given(adminUserService.getUser(USER_ID))
                .willReturn(new UserDetailResponse(
                        USER_ID,
                        AuthProvider.KAKAO,
                        "jinho@kakao.com",
                        Instant.parse("2026-09-01T03:00:00Z"),
                        new UserDetailResponse.ProfileResponse(
                                "김진호",
                                "https://k.kakaocdn.net/dn/profile.jpg",
                                Gender.MALE,
                                LocalDate.parse("1998-03-14"),
                                new BigDecimal("176.5"),
                                WorkoutGoal.values()[0],
                                Level.values()[0]),
                        42,
                        12,
                        30,
                        25,
                        1));

        mockMvc.perform(get("/api/v1/admin/users/{userId}", USER_ID).header(HttpHeaders.AUTHORIZATION, adminBearer()))
                .andExpect(status().isOk())
                .andDo(document(
                        "admin-user-detail",
                        ResourceSnippetParameters.builder()
                                .tag(TAG)
                                .summary("사용자 상세 조회")
                                .description("계정·프로필과 활동 수(삭제되지 않은 운동 기록·피드·팔로워·팔로잉), 받은 신고 수를 돌려준다.")
                                .pathParameters(ResourceDocumentation.parameterWithName("userId")
                                        .description("사용자 ID"))
                                .responseFields(
                                        fieldWithPath("id").type(STRING).description("사용자 ID"),
                                        fieldWithPath("provider").type(STRING).description("가입 경로(KAKAO·GOOGLE)"),
                                        fieldWithPath("email").type(STRING).description("소셜 계정 이메일"),
                                        fieldWithPath("createdAt").type(STRING).description("가입 시각(UTC)"),
                                        fieldWithPath("profile")
                                                .type(OBJECT)
                                                .description("프로필. 아직 만들지 않았으면 null")
                                                .optional(),
                                        fieldWithPath("profile.nickname")
                                                .type(STRING)
                                                .description("닉네임"),
                                        fieldWithPath("profile.profileImageUrl")
                                                .type(STRING)
                                                .description("프로필 사진 URL"),
                                        fieldWithPath("profile.gender")
                                                .type(STRING)
                                                .description("성별"),
                                        fieldWithPath("profile.birthDate")
                                                .type(STRING)
                                                .description("생년월일"),
                                        fieldWithPath("profile.height")
                                                .type(NUMBER)
                                                .description("키(cm)"),
                                        fieldWithPath("profile.workoutGoal")
                                                .type(STRING)
                                                .description("운동 목표"),
                                        fieldWithPath("profile.level")
                                                .type(STRING)
                                                .description("운동 수준"),
                                        fieldWithPath("workoutCount")
                                                .type(NUMBER)
                                                .description("운동 기록 수(삭제 제외)"),
                                        fieldWithPath("feedCount").type(NUMBER).description("피드 수"),
                                        fieldWithPath("followerCount")
                                                .type(NUMBER)
                                                .description("팔로워 수"),
                                        fieldWithPath("followingCount")
                                                .type(NUMBER)
                                                .description("팔로잉 수"),
                                        fieldWithPath("reportedCount")
                                                .type(NUMBER)
                                                .description("이 사용자를 대상으로 접수된 신고 수(글·댓글·사용자)"))
                                .build()));
    }
}
