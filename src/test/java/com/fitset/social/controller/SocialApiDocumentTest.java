package com.fitset.social.controller;

import static com.epages.restdocs.apispec.ResourceDocumentation.parameterWithName;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.delete;
import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.get;
import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.post;
import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.put;
import static org.springframework.restdocs.payload.JsonFieldType.ARRAY;
import static org.springframework.restdocs.payload.JsonFieldType.BOOLEAN;
import static org.springframework.restdocs.payload.JsonFieldType.NUMBER;
import static org.springframework.restdocs.payload.JsonFieldType.OBJECT;
import static org.springframework.restdocs.payload.JsonFieldType.STRING;
import static org.springframework.restdocs.payload.PayloadDocumentation.fieldWithPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.epages.restdocs.apispec.ParameterDescriptorWithType;
import com.epages.restdocs.apispec.ResourceSnippetParameters;
import com.epages.restdocs.apispec.SimpleType;
import com.fitset.ApiDocumentTestSupport;
import com.fitset._common.dto.PaginationResponse;
import com.fitset.social.domain.FeedVisibility;
import com.fitset.social.dto.BlockedUserResponse;
import com.fitset.social.dto.FeedDetailResponse;
import com.fitset.social.dto.FeedMuscleResponse;
import com.fitset.social.dto.FeedSummaryResponse;
import com.fitset.social.dto.FollowUserResponse;
import com.fitset.social.dto.SocialProfileResponse;
import com.fitset.social.dto.UserSummaryResponse;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.restdocs.payload.FieldDescriptor;

class SocialApiDocumentTest extends ApiDocumentTestSupport {

    private static final String TAG = "소셜";
    private static final UUID FEED_ID = UUID.fromString("0199a1b2-0000-7000-8000-000000000501");
    private static final UUID COMMENT_ID = UUID.fromString("0199a1b2-0000-7000-8000-000000000601");
    private static final UUID WORKOUT_ID = UUID.fromString("0199a1b2-0000-7000-8000-000000000701");
    private static final UUID OTHER_USER_ID = UUID.fromString("0199a1b2-0000-7000-8000-000000000002");
    private static final UUID CHEST_ID = UUID.fromString("0199a1b2-0000-7000-8000-000000000801");
    private static final UUID TRICEPS_ID = UUID.fromString("0199a1b2-0000-7000-8000-000000000802");
    private static final String PROFILE_IMAGE_URL = "https://lh3.googleusercontent.com/a/fitset-sample";

    private static final UserSummaryResponse AUTHOR = new UserSummaryResponse(OTHER_USER_ID, "헬린이", PROFILE_IMAGE_URL);

    private static final FeedSummaryResponse FEED_SUMMARY = new FeedSummaryResponse(
            FEED_ID, AUTHOR, "토요일 아침 가슴 운동", "오늘 벤치 PR 갱신", FeedVisibility.PUBLIC,
            Instant.parse("2026-09-26T23:30:00Z"), 3600, 4, 16, false,
            new BigDecimal("5240.00"), new BigDecimal("80.00"),
            List.of(new FeedMuscleResponse(CHEST_ID, "가슴")),
            List.of(new FeedMuscleResponse(TRICEPS_ID, "삼두")),
            12, true, 3, Instant.parse("2026-09-27T00:40:00Z"));

    private static final FollowUserResponse FOLLOW_USER = new FollowUserResponse(
            OTHER_USER_ID, "헬린이", PROFILE_IMAGE_URL, 42, true);

    private static final FieldDescriptor[] FEED_SUMMARY_PAGE_FIELDS = {
            fieldWithPath("items").type(ARRAY).description("피드 목록"),
            fieldWithPath("items[].id").type(STRING).description("피드 ID"),
            fieldWithPath("items[].author").type(OBJECT).description("작성자"),
            fieldWithPath("items[].author.userId").type(STRING).description("작성자 사용자 ID"),
            fieldWithPath("items[].author.nickname").type(STRING).description("작성자 닉네임"),
            fieldWithPath("items[].author.profileImageUrl").type(STRING).description("작성자 프로필 사진 URL. 없으면 null").optional(),
            fieldWithPath("items[].title").type(STRING).description("공유 시점에 만든 제목 (요일·시간대·주동근, 예: 토요일 아침 가슴 운동)"),
            fieldWithPath("items[].content").type(STRING).description("본문. 없으면 null").optional(),
            fieldWithPath("items[].visibility").type(STRING).description("공개 범위 (PUBLIC: 전체 공개·FOLLOWERS: 팔로워만·PRIVATE: 나만 보기)"),
            fieldWithPath("items[].startedAt").type(STRING).description("운동 시작 시각"),
            fieldWithPath("items[].activeDuration").type(NUMBER).description("운동 시간(초)"),
            fieldWithPath("items[].exerciseCount").type(NUMBER).description("종목 수"),
            fieldWithPath("items[].setCount").type(NUMBER).description("세트 수"),
            fieldWithPath("items[].hideWeight").type(BOOLEAN).description("무게 숨기기 여부"),
            fieldWithPath("items[].totalVolume").type(NUMBER).description("총 중량(kg). 무게 숨기기 피드는 작성자가 아니면 null").optional(),
            fieldWithPath("items[].maxWeight").type(NUMBER).description("최고 무게(kg). 무게 숨기기 피드는 작성자가 아니면 null, 무게 기록이 없어도 null").optional(),
            fieldWithPath("items[].primaryMuscles").type(ARRAY).description("주동근"),
            fieldWithPath("items[].primaryMuscles[].muscleId").type(STRING).description("근육 ID"),
            fieldWithPath("items[].primaryMuscles[].name").type(STRING).description("근육 이름"),
            fieldWithPath("items[].secondaryMuscles").type(ARRAY).description("보조근 (주동근과 겹치는 근육은 빠진다)"),
            fieldWithPath("items[].secondaryMuscles[].muscleId").type(STRING).description("근육 ID"),
            fieldWithPath("items[].secondaryMuscles[].name").type(STRING).description("근육 이름"),
            fieldWithPath("items[].likeCount").type(NUMBER).description("좋아요 수"),
            fieldWithPath("items[].likedByMe").type(BOOLEAN).description("내가 좋아요를 눌렀는지"),
            fieldWithPath("items[].commentCount").type(NUMBER).description("댓글 수"),
            fieldWithPath("items[].createdAt").type(STRING).description("공유한 시각"),
            fieldWithPath("hasNext").type(BOOLEAN).description("다음 페이지 존재 여부")
    };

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
    class 피드 {

        @Test
        void 피드_목록_조회() throws Exception {
            given(feedService.getFeeds(eq(LOGIN_USER_ID), anyInt(), anyInt()))
                    .willReturn(new PaginationResponse<>(List.of(FEED_SUMMARY), false));

            mockMvc.perform(get("/api/v1/feeds")
                            .header(HttpHeaders.AUTHORIZATION, bearer())
                            .param("page", "0")
                            .param("limit", "20"))
                    .andExpect(status().isOk())
                    .andDo(document("feed-list", ResourceSnippetParameters.builder()
                            .tag(TAG)
                            .summary("피드 목록 조회")
                            .description("내 피드와 내가 팔로우한 사용자의 피드를 최신순으로 조회한다. 팔로우한 사용자의 나만 보기 피드는 빠진다. 무게 숨기기 피드는 작성자가 아니면 totalVolume·maxWeight 가 null 이다. page 를 올려 가며 다음 페이지를 잇고, hasNext 가 false 면 끝이다.")
                            .queryParameters(PAGE_PARAMETERS)
                            .responseFields(FEED_SUMMARY_PAGE_FIELDS)
                            .build()));
        }

        @Test
        void 사용자_피드_목록_조회() throws Exception {
            given(feedService.getUserFeeds(eq(LOGIN_USER_ID), eq(OTHER_USER_ID), anyInt(), anyInt()))
                    .willReturn(new PaginationResponse<>(List.of(FEED_SUMMARY), false));

            mockMvc.perform(get("/api/v1/users/{userId}/feeds", OTHER_USER_ID)
                            .header(HttpHeaders.AUTHORIZATION, bearer())
                            .param("page", "0")
                            .param("limit", "20"))
                    .andExpect(status().isOk())
                    .andDo(document("feed-user-list", ResourceSnippetParameters.builder()
                            .tag(TAG)
                            .summary("사용자 피드 목록 조회")
                            .description("한 사용자가 공유한 운동 기록 중 내게 보이는 것을 최신순으로 조회한다. 본인이면 전부, 팔로워면 전체 공개·팔로워만, 그 밖에는 전체 공개만 보인다. 항목 모양은 피드 목록과 같다. 없는 사용자이거나 나와 차단 관계면 404.")
                            .pathParameters(parameterWithName("userId").description("사용자 ID"))
                            .queryParameters(PAGE_PARAMETERS)
                            .responseFields(FEED_SUMMARY_PAGE_FIELDS)
                            .build()));
        }

        @Test
        void 피드_상세_조회() throws Exception {
            given(feedService.getFeed(LOGIN_USER_ID, FEED_ID))
                    .willReturn(new FeedDetailResponse(
                            FEED_ID, AUTHOR, "토요일 아침 가슴 운동", "오늘 벤치 PR 갱신", FeedVisibility.PUBLIC,
                            Instant.parse("2026-09-26T23:30:00Z"), 3600, 4, 16, false,
                            new BigDecimal("5240.00"), new BigDecimal("80.00"),
                            List.of(new FeedMuscleResponse(CHEST_ID, "가슴")),
                            List.of(new FeedMuscleResponse(TRICEPS_ID, "삼두")),
                            12, true,
                            List.of(new FeedDetailResponse.InnerCommentResponse(
                                    COMMENT_ID, new UserSummaryResponse(LOGIN_USER_ID, "득근왕", PROFILE_IMAGE_URL),
                                    "대단해요!", 2, false, Instant.parse("2026-09-27T01:00:00Z"))),
                            Instant.parse("2026-09-27T00:40:00Z")));

            mockMvc.perform(get("/api/v1/feeds/{feedId}", FEED_ID)
                            .header(HttpHeaders.AUTHORIZATION, bearer()))
                    .andExpect(status().isOk())
                    .andDo(document("feed-detail", ResourceSnippetParameters.builder()
                            .tag(TAG)
                            .summary("피드 상세 조회")
                            .description("피드와 댓글 전체를 조회한다. 댓글은 오래된 순이고, 댓글마다 좋아요 수와 내가 눌렀는지를 함께 준다. 나와 차단 관계인 사용자의 댓글은 빠진다. 공개 범위 밖이면 403, 작성자와 차단 관계면 404.")
                            .pathParameters(parameterWithName("feedId").description("피드 ID"))
                            .responseFields(
                                    fieldWithPath("id").type(STRING).description("피드 ID"),
                                    fieldWithPath("author").type(OBJECT).description("작성자"),
                                    fieldWithPath("author.userId").type(STRING).description("작성자 사용자 ID"),
                                    fieldWithPath("author.nickname").type(STRING).description("작성자 닉네임"),
                                    fieldWithPath("author.profileImageUrl").type(STRING).description("작성자 프로필 사진 URL. 없으면 null").optional(),
                                    fieldWithPath("title").type(STRING).description("공유 시점에 만든 제목 (요일·시간대·주동근, 예: 토요일 아침 가슴 운동)"),
                                    fieldWithPath("content").type(STRING).description("본문. 없으면 null").optional(),
                                    fieldWithPath("visibility").type(STRING).description("공개 범위 (PUBLIC: 전체 공개·FOLLOWERS: 팔로워만·PRIVATE: 나만 보기)"),
                                    fieldWithPath("startedAt").type(STRING).description("운동 시작 시각"),
                                    fieldWithPath("activeDuration").type(NUMBER).description("운동 시간(초)"),
                                    fieldWithPath("exerciseCount").type(NUMBER).description("종목 수"),
                                    fieldWithPath("setCount").type(NUMBER).description("세트 수"),
                                    fieldWithPath("hideWeight").type(BOOLEAN).description("무게 숨기기 여부"),
                                    fieldWithPath("totalVolume").type(NUMBER).description("총 중량(kg). 무게 숨기기 피드는 작성자가 아니면 null").optional(),
                                    fieldWithPath("maxWeight").type(NUMBER).description("최고 무게(kg). 무게 숨기기 피드는 작성자가 아니면 null, 무게 기록이 없어도 null").optional(),
                                    fieldWithPath("primaryMuscles").type(ARRAY).description("주동근"),
                                    fieldWithPath("primaryMuscles[].muscleId").type(STRING).description("근육 ID"),
                                    fieldWithPath("primaryMuscles[].name").type(STRING).description("근육 이름"),
                                    fieldWithPath("secondaryMuscles").type(ARRAY).description("보조근 (주동근과 겹치는 근육은 빠진다)"),
                                    fieldWithPath("secondaryMuscles[].muscleId").type(STRING).description("근육 ID"),
                                    fieldWithPath("secondaryMuscles[].name").type(STRING).description("근육 이름"),
                                    fieldWithPath("likeCount").type(NUMBER).description("좋아요 수"),
                                    fieldWithPath("likedByMe").type(BOOLEAN).description("내가 좋아요를 눌렀는지"),
                                    fieldWithPath("comments").type(ARRAY).description("댓글 (오래된 순)"),
                                    fieldWithPath("comments[].id").type(STRING).description("댓글 ID"),
                                    fieldWithPath("comments[].author").type(OBJECT).description("댓글 작성자"),
                                    fieldWithPath("comments[].author.userId").type(STRING).description("댓글 작성자 사용자 ID"),
                                    fieldWithPath("comments[].author.nickname").type(STRING).description("댓글 작성자 닉네임"),
                                    fieldWithPath("comments[].author.profileImageUrl").type(STRING).description("댓글 작성자 프로필 사진 URL. 없으면 null").optional(),
                                    fieldWithPath("comments[].content").type(STRING).description("댓글 내용"),
                                    fieldWithPath("comments[].likeCount").type(NUMBER).description("댓글 좋아요 수"),
                                    fieldWithPath("comments[].likedByMe").type(BOOLEAN).description("내가 댓글에 좋아요를 눌렀는지"),
                                    fieldWithPath("comments[].createdAt").type(STRING).description("댓글 작성 시각"),
                                    fieldWithPath("createdAt").type(STRING).description("공유한 시각"))
                            .build()));
        }

        @Test
        void 운동_기록_공유() throws Exception {
            given(feedService.createFeed(eq(LOGIN_USER_ID), any())).willReturn(FEED_ID);

            mockMvc.perform(post("/api/v1/feeds")
                            .header(HttpHeaders.AUTHORIZATION, bearer())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {
                                      "workoutId": "%s",
                                      "content": "오늘 벤치 PR 갱신",
                                      "visibility": "FOLLOWERS",
                                      "hideWeight": false
                                    }""".formatted(WORKOUT_ID)))
                    .andExpect(status().isCreated())
                    .andDo(document("feed-create", ResourceSnippetParameters.builder()
                            .tag(TAG)
                            .summary("운동 기록 공유")
                            .description("본인 운동 기록을 피드에 올린다. 제목·지속 시간·총 중량·근육을 그 시점에 복사해 두므로 이후 기록이 바뀌어도 피드는 그대로다. 한 기록은 한 번만 공유할 수 있고, 프로필이 있어야 한다. 공개 범위를 비우면 전체 공개, 무게 숨기기를 비우면 보인다.")
                            .requestFields(
                                    fieldWithPath("workoutId").type(STRING).description("공유할 운동 기록 ID. 필수"),
                                    fieldWithPath("content").type(STRING).description("본문 (최대 500자). 생략하면 null").optional(),
                                    fieldWithPath("visibility").type(STRING).description("공개 범위 (PUBLIC: 전체 공개·FOLLOWERS: 팔로워만·PRIVATE: 나만 보기). 생략하면 PUBLIC").optional(),
                                    fieldWithPath("hideWeight").type(BOOLEAN).description("무게 숨기기. 생략하면 false").optional())
                            .responseFields(fieldWithPath("feedId").type(STRING).description("만들어진 피드 ID"))
                            .build()));
        }

        @Test
        void 피드_삭제() throws Exception {
            mockMvc.perform(delete("/api/v1/feeds/{feedId}", FEED_ID)
                            .header(HttpHeaders.AUTHORIZATION, bearer()))
                    .andExpect(status().isNoContent())
                    .andDo(document("feed-delete", ResourceSnippetParameters.builder()
                            .tag(TAG)
                            .summary("피드 삭제")
                            .description("피드와 댓글·좋아요를 삭제한다. 본인 피드만. 운동 기록은 남는다.")
                            .pathParameters(parameterWithName("feedId").description("피드 ID"))
                            .build()));
        }
    }

    @Nested
    class 댓글 {

        @Test
        void 댓글_작성() throws Exception {
            given(feedService.createComment(eq(LOGIN_USER_ID), eq(FEED_ID), any())).willReturn(COMMENT_ID);

            mockMvc.perform(post("/api/v1/feeds/{feedId}/comments", FEED_ID)
                            .header(HttpHeaders.AUTHORIZATION, bearer())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {
                                      "content": "대단해요!"
                                    }"""))
                    .andExpect(status().isCreated())
                    .andDo(document("feed-comment-create", ResourceSnippetParameters.builder()
                            .tag(TAG)
                            .summary("댓글 작성")
                            .description("피드에 댓글을 달고 만들어진 식별자를 돌려준다. 프로필이 있어야 하고, 피드가 공개 범위 안이어야 한다.")
                            .pathParameters(parameterWithName("feedId").description("피드 ID"))
                            .requestFields(fieldWithPath("content").type(STRING).description("댓글 내용 (공백 불가, 최대 500자). 필수"))
                            .responseFields(fieldWithPath("commentId").type(STRING).description("만들어진 댓글 ID"))
                            .build()));
        }

        @Test
        void 댓글_삭제() throws Exception {
            mockMvc.perform(delete("/api/v1/feeds/{feedId}/comments/{commentId}", FEED_ID, COMMENT_ID)
                            .header(HttpHeaders.AUTHORIZATION, bearer()))
                    .andExpect(status().isNoContent())
                    .andDo(document("feed-comment-delete", ResourceSnippetParameters.builder()
                            .tag(TAG)
                            .summary("댓글 삭제")
                            .description("댓글과 그 댓글의 좋아요를 삭제한다. 댓글 작성자 또는 피드 작성자가 삭제할 수 있다.")
                            .pathParameters(
                                    parameterWithName("feedId").description("피드 ID"),
                                    parameterWithName("commentId").description("댓글 ID"))
                            .build()));
        }

        @Test
        void 댓글_좋아요() throws Exception {
            mockMvc.perform(post("/api/v1/feeds/{feedId}/comments/{commentId}/likes", FEED_ID, COMMENT_ID)
                            .header(HttpHeaders.AUTHORIZATION, bearer()))
                    .andExpect(status().isNoContent())
                    .andDo(document("feed-comment-like", ResourceSnippetParameters.builder()
                            .tag(TAG)
                            .summary("댓글 좋아요")
                            .description("댓글에 좋아요를 남긴다. 이미 눌렀으면 그대로 둔다. 프로필이 있어야 하고, 피드가 공개 범위 안이어야 한다.")
                            .pathParameters(
                                    parameterWithName("feedId").description("피드 ID"),
                                    parameterWithName("commentId").description("댓글 ID"))
                            .build()));
        }

        @Test
        void 댓글_좋아요_취소() throws Exception {
            mockMvc.perform(delete("/api/v1/feeds/{feedId}/comments/{commentId}/likes", FEED_ID, COMMENT_ID)
                            .header(HttpHeaders.AUTHORIZATION, bearer()))
                    .andExpect(status().isNoContent())
                    .andDo(document("feed-comment-unlike", ResourceSnippetParameters.builder()
                            .tag(TAG)
                            .summary("댓글 좋아요 취소")
                            .description("댓글에 남긴 좋아요를 거둔다. 누른 적 없으면 그대로 둔다.")
                            .pathParameters(
                                    parameterWithName("feedId").description("피드 ID"),
                                    parameterWithName("commentId").description("댓글 ID"))
                            .build()));
        }
    }

    @Nested
    class 좋아요 {

        @Test
        void 좋아요_누른_사용자_목록() throws Exception {
            given(feedService.getLikers(eq(LOGIN_USER_ID), eq(FEED_ID), anyInt(), anyInt()))
                    .willReturn(new PaginationResponse<>(List.of(FOLLOW_USER), false));

            mockMvc.perform(get("/api/v1/feeds/{feedId}/likes", FEED_ID)
                            .header(HttpHeaders.AUTHORIZATION, bearer())
                            .param("page", "0")
                            .param("limit", "20"))
                    .andExpect(status().isOk())
                    .andDo(document("feed-like-list", ResourceSnippetParameters.builder()
                            .tag(TAG)
                            .summary("좋아요 누른 사용자 목록")
                            .description("피드에 좋아요를 누른 사람을 최근 누른 순으로 조회한다. 항목마다 팔로워 수와 내가 팔로우 중인지를 함께 준다. 나와 차단 관계인 사용자는 빠진다. 피드가 공개 범위 안이어야 한다.")
                            .pathParameters(parameterWithName("feedId").description("피드 ID"))
                            .queryParameters(PAGE_PARAMETERS)
                            .responseFields(FOLLOW_USER_PAGE_FIELDS)
                            .build()));
        }

        @Test
        void 좋아요() throws Exception {
            mockMvc.perform(post("/api/v1/feeds/{feedId}/likes", FEED_ID)
                            .header(HttpHeaders.AUTHORIZATION, bearer()))
                    .andExpect(status().isNoContent())
                    .andDo(document("feed-like", ResourceSnippetParameters.builder()
                            .tag(TAG)
                            .summary("좋아요")
                            .description("피드에 좋아요를 남긴다. 이미 눌렀으면 그대로 둔다. 프로필이 있어야 하고, 피드가 공개 범위 안이어야 한다.")
                            .pathParameters(parameterWithName("feedId").description("피드 ID"))
                            .build()));
        }

        @Test
        void 좋아요_취소() throws Exception {
            mockMvc.perform(delete("/api/v1/feeds/{feedId}/likes", FEED_ID)
                            .header(HttpHeaders.AUTHORIZATION, bearer()))
                    .andExpect(status().isNoContent())
                    .andDo(document("feed-unlike", ResourceSnippetParameters.builder()
                            .tag(TAG)
                            .summary("좋아요 취소")
                            .description("피드에 남긴 좋아요를 거둔다. 누른 적 없으면 그대로 둔다.")
                            .pathParameters(parameterWithName("feedId").description("피드 ID"))
                            .build()));
        }
    }

    @Nested
    class 사용자 {

        @Test
        void 사용자_프로필_조회() throws Exception {
            given(socialProfileService.getProfile(LOGIN_USER_ID, OTHER_USER_ID))
                    .willReturn(new SocialProfileResponse(OTHER_USER_ID, "헬린이", PROFILE_IMAGE_URL, 58, 6, 42, 17, true));

            mockMvc.perform(get("/api/v1/users/{userId}/profile", OTHER_USER_ID)
                            .header(HttpHeaders.AUTHORIZATION, bearer()))
                    .andExpect(status().isOk())
                    .andDo(document("social-profile", ResourceSnippetParameters.builder()
                            .tag(TAG)
                            .summary("사용자 프로필 조회")
                            .description("다른 사용자의 프로필을 운동 수·팔로워 수·팔로잉 수, 내가 팔로우 중인지와 함께 조회한다. 운동 수는 공유 여부와 관계없이 그 사용자의 운동 기록 개수다(삭제한 기록 제외). 주간 스트릭은 KST 월~일 한 주에 운동이 1회 이상 있는 주가 몇 주 연속인지다. 이번 주에 아직 운동이 없으면 지난주부터 센다. 없는 사용자이거나 나와 차단 관계면 404.")
                            .pathParameters(parameterWithName("userId").description("사용자 ID"))
                            .responseFields(
                                    fieldWithPath("userId").type(STRING).description("사용자 ID"),
                                    fieldWithPath("nickname").type(STRING).description("닉네임"),
                                    fieldWithPath("profileImageUrl").type(STRING).description("프로필 사진 URL. 없으면 null").optional(),
                                    fieldWithPath("workoutCount").type(NUMBER).description("운동 기록 수"),
                                    fieldWithPath("weeklyStreak").type(NUMBER).description("주간 스트릭 (연속 주 수)"),
                                    fieldWithPath("followerCount").type(NUMBER).description("팔로워 수"),
                                    fieldWithPath("followingCount").type(NUMBER).description("팔로잉 수"),
                                    fieldWithPath("followedByMe").type(BOOLEAN).description("내가 팔로우 중인지"))
                            .build()));
        }

        @Test
        void 사용자_검색() throws Exception {
            given(followService.getUsers(eq(LOGIN_USER_ID), eq("헬린"), anyInt(), anyInt()))
                    .willReturn(new PaginationResponse<>(List.of(FOLLOW_USER), false));

            mockMvc.perform(get("/api/v1/users")
                            .header(HttpHeaders.AUTHORIZATION, bearer())
                            .param("nickname", "헬린")
                            .param("page", "0")
                            .param("limit", "20"))
                    .andExpect(status().isOk())
                    .andDo(document("social-user-search", ResourceSnippetParameters.builder()
                            .tag(TAG)
                            .summary("사용자 검색")
                            .description("닉네임에 검색어가 들어간 사용자를 닉네임순으로 조회한다. 나 자신과 나와 차단 관계인 사용자는 빠진다. 항목마다 팔로워 수와 내가 팔로우 중인지를 함께 준다. 검색어가 비면 400.")
                            .queryParameters(
                                    parameterWithName("nickname").description("닉네임 검색어 (앞뒤 공백은 떼고 부분 일치). 필수"),
                                    PAGE_PARAMETERS[0],
                                    PAGE_PARAMETERS[1])
                            .responseFields(FOLLOW_USER_PAGE_FIELDS)
                            .build()));
        }

        @Test
        void 추천_친구() throws Exception {
            given(followService.getRecommendedUsers(eq(LOGIN_USER_ID), anyInt(), anyInt()))
                    .willReturn(new PaginationResponse<>(List.of(
                            new FollowUserResponse(OTHER_USER_ID, "헬린이", PROFILE_IMAGE_URL, 42, false)), true));

            mockMvc.perform(get("/api/v1/users/recommendations")
                            .header(HttpHeaders.AUTHORIZATION, bearer())
                            .param("page", "0")
                            .param("limit", "20"))
                    .andExpect(status().isOk())
                    .andDo(document("social-user-recommendations", ResourceSnippetParameters.builder()
                            .tag(TAG)
                            .summary("추천 친구")
                            .description("내가 아직 팔로우하지 않은 사용자를 팔로워 많은 순으로 조회한다. 나 자신과 나와 차단 관계인 사용자는 빠진다. 아직 팔로우하지 않은 사용자만 오므로 followedByMe 는 항상 false 다.")
                            .queryParameters(PAGE_PARAMETERS)
                            .responseFields(FOLLOW_USER_PAGE_FIELDS)
                            .build()));
        }
    }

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
            given(followService.getFollowers(eq(LOGIN_USER_ID), eq(OTHER_USER_ID), anyInt(), anyInt()))
                    .willReturn(new PaginationResponse<>(List.of(FOLLOW_USER), false));

            mockMvc.perform(get("/api/v1/users/{userId}/followers", OTHER_USER_ID)
                            .header(HttpHeaders.AUTHORIZATION, bearer())
                            .param("page", "0")
                            .param("limit", "20"))
                    .andExpect(status().isOk())
                    .andDo(document("follow-follower-list", ResourceSnippetParameters.builder()
                            .tag(TAG)
                            .summary("팔로워 목록")
                            .description("사용자를 팔로우하는 사람을 최근 팔로우한 순으로 조회한다. 항목마다 팔로워 수와 내가 팔로우 중인지를 함께 준다.")
                            .pathParameters(parameterWithName("userId").description("사용자 ID"))
                            .queryParameters(PAGE_PARAMETERS)
                            .responseFields(FOLLOW_USER_PAGE_FIELDS)
                            .build()));
        }

        @Test
        void 팔로잉_목록() throws Exception {
            given(followService.getFollowings(eq(LOGIN_USER_ID), eq(OTHER_USER_ID), anyInt(), anyInt()))
                    .willReturn(new PaginationResponse<>(List.of(FOLLOW_USER), false));

            mockMvc.perform(get("/api/v1/users/{userId}/followings", OTHER_USER_ID)
                            .header(HttpHeaders.AUTHORIZATION, bearer())
                            .param("page", "0")
                            .param("limit", "20"))
                    .andExpect(status().isOk())
                    .andDo(document("follow-following-list", ResourceSnippetParameters.builder()
                            .tag(TAG)
                            .summary("팔로잉 목록")
                            .description("사용자가 팔로우하는 사람을 최근 팔로우한 순으로 조회한다. 항목마다 팔로워 수와 내가 팔로우 중인지를 함께 준다.")
                            .pathParameters(parameterWithName("userId").description("사용자 ID"))
                            .queryParameters(PAGE_PARAMETERS)
                            .responseFields(FOLLOW_USER_PAGE_FIELDS)
                            .build()));
        }
    }

    @Nested
    class 차단 {

        @Test
        void 차단한_사용자_목록() throws Exception {
            given(blockService.getBlocks(eq(LOGIN_USER_ID), anyInt(), anyInt()))
                    .willReturn(new PaginationResponse<>(List.of(new BlockedUserResponse(
                            OTHER_USER_ID, "헬린이", PROFILE_IMAGE_URL, Instant.parse("2026-09-27T12:00:00Z"))), false));

            mockMvc.perform(get("/api/v1/users/me/blocks")
                            .header(HttpHeaders.AUTHORIZATION, bearer())
                            .param("page", "0")
                            .param("limit", "20"))
                    .andExpect(status().isOk())
                    .andDo(document("block-list", ResourceSnippetParameters.builder()
                            .tag(TAG)
                            .summary("차단한 사용자 목록")
                            .description("내가 차단한 사용자를 최근 차단한 순으로 조회한다.")
                            .queryParameters(PAGE_PARAMETERS)
                            .responseFields(
                                    fieldWithPath("items").type(ARRAY).description("차단한 사용자 목록"),
                                    fieldWithPath("items[].userId").type(STRING).description("사용자 ID"),
                                    fieldWithPath("items[].nickname").type(STRING).description("닉네임"),
                                    fieldWithPath("items[].profileImageUrl").type(STRING).description("프로필 사진 URL. 없으면 null").optional(),
                                    fieldWithPath("items[].blockedAt").type(STRING).description("차단한 시각"),
                                    fieldWithPath("hasNext").type(BOOLEAN).description("다음 페이지 존재 여부"))
                            .build()));
        }

        @Test
        void 차단() throws Exception {
            mockMvc.perform(put("/api/v1/users/me/blocks/{userId}", OTHER_USER_ID)
                            .header(HttpHeaders.AUTHORIZATION, bearer()))
                    .andExpect(status().isNoContent())
                    .andDo(document("block-create", ResourceSnippetParameters.builder()
                            .tag(TAG)
                            .summary("차단")
                            .description("사용자를 차단한다. 이미 차단했으면 그대로 둔다. 서로의 팔로우를 끊고, 차단을 풀 때까지 양쪽 모두 "
                                    + "상대의 프로필·피드를 볼 수 없고(404) 서로 팔로우·댓글·좋아요할 수 없다. 상대의 댓글은 피드 상세에서 빠지고, "
                                    + "사용자 검색·추천 친구·좋아요 누른 사용자 목록에서도 서로 빠진다. 자기 자신은 차단할 수 없다.")
                            .pathParameters(parameterWithName("userId").description("차단할 사용자 ID"))
                            .build()));
        }

        @Test
        void 차단_해제() throws Exception {
            mockMvc.perform(delete("/api/v1/users/me/blocks/{userId}", OTHER_USER_ID)
                            .header(HttpHeaders.AUTHORIZATION, bearer()))
                    .andExpect(status().isNoContent())
                    .andDo(document("block-delete", ResourceSnippetParameters.builder()
                            .tag(TAG)
                            .summary("차단 해제")
                            .description("사용자 차단을 푼다. 차단한 적 없으면 그대로 둔다. 끊긴 팔로우는 되살리지 않는다.")
                            .pathParameters(parameterWithName("userId").description("차단을 풀 사용자 ID"))
                            .build()));
        }
    }
}
