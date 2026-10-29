package com.fitset.api.social.follow.controller;

import static com.epages.restdocs.apispec.ResourceDocumentation.parameterWithName;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.delete;
import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.get;
import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.post;
import static org.springframework.restdocs.payload.JsonFieldType.ARRAY;
import static org.springframework.restdocs.payload.JsonFieldType.BOOLEAN;
import static org.springframework.restdocs.payload.JsonFieldType.NUMBER;
import static org.springframework.restdocs.payload.JsonFieldType.STRING;
import static org.springframework.restdocs.payload.PayloadDocumentation.fieldWithPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.epages.restdocs.apispec.ParameterDescriptorWithType;
import com.epages.restdocs.apispec.ResourceSnippetParameters;
import com.epages.restdocs.apispec.SimpleType;
import com.fitset.api.ApiDocumentTestSupport;
import com.fitset.api.social.follow.GetFollowersUseCase;
import com.fitset.api.social.follow.GetFollowingsUseCase;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.restdocs.payload.FieldDescriptor;

class FollowApiDocumentTest extends ApiDocumentTestSupport {

    private static final String TAG = "소셜";
    private static final UUID OTHER_USER_ID = UUID.fromString("0199a1b2-0000-7000-8000-000000000002");
    private static final String PROFILE_IMAGE_URL = "https://lh3.googleusercontent.com/a/fitset-sample";

    private static final FieldDescriptor[] FOLLOW_USER_PAGE_FIELDS = {
            fieldWithPath("items").type(ARRAY).description("사용자 목록"),
            fieldWithPath("items[].userId").type(STRING).description("사용자 ID"),
            fieldWithPath("items[].nickname").type(STRING).description("닉네임"),
            fieldWithPath("items[].profileImageUrl").type(STRING).description("프로필 사진 URL. 없으면 null").optional(),
            fieldWithPath("items[].followerCount").type(NUMBER).description("팔로워 수"),
            fieldWithPath("items[].followedByMe").type(BOOLEAN).description("내가 팔로우 중인지"),
            fieldWithPath("hasNext").type(BOOLEAN).description("다음 페이지 존재 여부")
    };

    private static final ParameterDescriptorWithType[] PAGE_PARAMETERS = {
            parameterWithName("page").type(SimpleType.INTEGER).description("0 부터 시작하는 페이지 번호. 기본 0. page 를 올려 가며 다음 페이지를 잇고, hasNext 가 false 면 끝이다").optional(),
            parameterWithName("limit").type(SimpleType.INTEGER).description("페이지당 개수 (1~100). 기본 20").optional()
    };

    @Nested
    class 팔로우 {

        @Test
        void 팔로우() throws Exception {
            mockMvc.perform(post("/api/v1/users/{userId}/followers", OTHER_USER_ID)
                            .header(HttpHeaders.AUTHORIZATION, bearer()))
                    .andExpect(status().isNoContent())
                    .andDo(document("follow-create", ResourceSnippetParameters.builder()
                            .tag(TAG)
                            .summary("팔로우")
                            .description("사용자를 팔로우한다. 이미 팔로우했으면 그대로 둔다. 프로필이 있어야 하고, 자기 자신은 팔로우할 수 없다. 없는 사용자이거나 나와 차단 관계면 404.")
                            .pathParameters(parameterWithName("userId").description("팔로우할 사용자 ID"))
                            .build()));
        }

        @Test
        void 팔로우_취소() throws Exception {
            mockMvc.perform(delete("/api/v1/users/{userId}/followers", OTHER_USER_ID)
                            .header(HttpHeaders.AUTHORIZATION, bearer()))
                    .andExpect(status().isNoContent())
                    .andDo(document("follow-delete", ResourceSnippetParameters.builder()
                            .tag(TAG)
                            .summary("팔로우 취소")
                            .description("사용자 팔로우를 거둔다. 팔로우한 적 없으면 그대로 둔다.")
                            .pathParameters(parameterWithName("userId").description("팔로우를 취소할 사용자 ID"))
                            .build()));
        }

        @Test
        void 팔로워_목록() throws Exception {
            given(getFollowersUseCase.execute(any()))
                    .willReturn(new GetFollowersUseCase.Output(
                            List.of(new GetFollowersUseCase.Output.User(OTHER_USER_ID, "헬린이", PROFILE_IMAGE_URL, 42, true)), false));

            mockMvc.perform(get("/api/v1/users/{userId}/followers", OTHER_USER_ID)
                            .header(HttpHeaders.AUTHORIZATION, bearer())
                            .param("page", "0")
                            .param("limit", "20"))
                    .andExpect(status().isOk())
                    .andDo(document("follow-follower-list", ResourceSnippetParameters.builder()
                            .tag(TAG)
                            .summary("팔로워 목록")
                            .description("사용자를 팔로우하는 사람을 최근 팔로우한 순으로 조회한다. 항목마다 팔로워 수와 내가 팔로우 중인지를 함께 준다. 나와 차단 관계인 사람은 목록에서 빠진다. 없는 사용자이거나 나와 차단 관계면 404.")
                            .pathParameters(parameterWithName("userId").description("사용자 ID"))
                            .queryParameters(PAGE_PARAMETERS)
                            .responseFields(FOLLOW_USER_PAGE_FIELDS)
                            .build()));
        }

        @Test
        void 팔로잉_목록() throws Exception {
            given(getFollowingsUseCase.execute(any()))
                    .willReturn(new GetFollowingsUseCase.Output(
                            List.of(new GetFollowingsUseCase.Output.User(OTHER_USER_ID, "헬린이", PROFILE_IMAGE_URL, 42, true)), false));

            mockMvc.perform(get("/api/v1/users/{userId}/followings", OTHER_USER_ID)
                            .header(HttpHeaders.AUTHORIZATION, bearer())
                            .param("page", "0")
                            .param("limit", "20"))
                    .andExpect(status().isOk())
                    .andDo(document("follow-following-list", ResourceSnippetParameters.builder()
                            .tag(TAG)
                            .summary("팔로잉 목록")
                            .description("사용자가 팔로우하는 사람을 최근 팔로우한 순으로 조회한다. 항목마다 팔로워 수와 내가 팔로우 중인지를 함께 준다. 나와 차단 관계인 사람은 목록에서 빠진다. 없는 사용자이거나 나와 차단 관계면 404.")
                            .pathParameters(parameterWithName("userId").description("사용자 ID"))
                            .queryParameters(PAGE_PARAMETERS)
                            .responseFields(FOLLOW_USER_PAGE_FIELDS)
                            .build()));
        }
    }
}
