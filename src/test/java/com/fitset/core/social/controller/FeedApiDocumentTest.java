package com.fitset.core.social.controller;

import static com.epages.restdocs.apispec.ResourceDocumentation.parameterWithName;
import static org.mockito.BDDMockito.given;
import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.delete;
import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.get;
import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.post;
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
import com.fitset.core.social.domain.FeedVisibility;
import com.fitset.core.social.dto.FeedDetailResponse;
import com.fitset.core.social.dto.FeedListResponse;
import com.fitset.global.common.PageQuery;
import com.fitset.global.support.ApiDocumentTestSupport;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.restdocs.payload.FieldDescriptor;

@DisplayName("피드 API 문서")
class FeedApiDocumentTest extends ApiDocumentTestSupport {

    private static final String TAG = "소셜";
    private static final UUID FEED_ID = UUID.fromString("0199a1b2-0000-7000-8000-000000000501");
    private static final UUID WORKOUT_ID = UUID.fromString("0199a1b2-0000-7000-8000-000000000701");
    private static final UUID OTHER_USER_ID = UUID.fromString("0199a1b2-0000-7000-8000-000000000002");
    private static final UUID CHEST_ID = UUID.fromString("0199a1b2-0000-7000-8000-000000000801");
    private static final UUID TRICEPS_ID = UUID.fromString("0199a1b2-0000-7000-8000-000000000802");
    private static final String PROFILE_IMAGE_URL = "https://lh3.googleusercontent.com/a/fitset-sample";

    private static final FeedListResponse.FeedResponse FEED = new FeedListResponse.FeedResponse(
            FEED_ID,
            WORKOUT_ID,
            new FeedListResponse.AuthorResponse(OTHER_USER_ID, "헬린이", PROFILE_IMAGE_URL),
            "토요일 아침 가슴 운동",
            "오늘 벤치 PR 갱신",
            FeedVisibility.PUBLIC,
            Instant.parse("2026-09-26T23:30:00Z"),
            3600,
            4,
            16,
            false,
            true,
            new BigDecimal("5240.00"),
            new BigDecimal("80.00"),
            List.of(new FeedListResponse.MuscleResponse(CHEST_ID, "가슴", 100)),
            List.of(new FeedListResponse.MuscleResponse(TRICEPS_ID, "삼두", 50)),
            12,
            true,
            3,
            Instant.parse("2026-09-27T00:40:00Z"));

    private static final FieldDescriptor[] FEED_SUMMARY_PAGE_FIELDS = {
        fieldWithPath("items").type(ARRAY).description("피드 목록"),
        fieldWithPath("items[].id").type(STRING).description("피드 ID"),
        fieldWithPath("items[].workoutId")
                .type(STRING)
                .description("운동 기록 ID. 상세는 운동 기록 상세 조회(GET /api/v1/workouts/{workoutId})로 본다"),
        fieldWithPath("items[].author").type(OBJECT).description("작성자"),
        fieldWithPath("items[].author.userId").type(STRING).description("작성자 사용자 ID"),
        fieldWithPath("items[].author.nickname").type(STRING).description("작성자 닉네임"),
        fieldWithPath("items[].author.profileImageUrl")
                .type(STRING)
                .description("작성자 프로필 사진 URL. 없으면 null")
                .optional(),
        fieldWithPath("items[].title").type(STRING).description("운동 기록으로 만든 제목 (요일·시간대·주동근, 예: 토요일 아침 가슴 운동)"),
        fieldWithPath("items[].content")
                .type(STRING)
                .description("본문. 없으면 null")
                .optional(),
        fieldWithPath("items[].visibility").type(STRING).description("공개 범위 (PUBLIC: 공개·PRIVATE: 나만 보기)"),
        fieldWithPath("items[].startedAt").type(STRING).description("운동 시작 시각"),
        fieldWithPath("items[].activeDuration").type(NUMBER).description("운동 시간(초)"),
        fieldWithPath("items[].exerciseCount").type(NUMBER).description("종목 수"),
        fieldWithPath("items[].setCount").type(NUMBER).description("세트 수"),
        fieldWithPath("items[].hideWeight").type(BOOLEAN).description("무게 숨기기 여부"),
        fieldWithPath("items[].hideHeartRate").type(BOOLEAN).description("심박 숨기기 여부. 심박 요약은 기록 상세에서만 내려 준다"),
        fieldWithPath("items[].totalVolume")
                .type(NUMBER)
                .description("총 중량(kg). 무게 숨기기 피드는 작성자가 아니면 null")
                .optional(),
        fieldWithPath("items[].maxWeight")
                .type(NUMBER)
                .description("최고 무게(kg). 무게 숨기기 피드는 작성자가 아니면 null, 무게 기록이 없어도 null")
                .optional(),
        fieldWithPath("items[].primaryMuscles").type(ARRAY).description("주동근"),
        fieldWithPath("items[].primaryMuscles[].muscleId").type(STRING).description("근육 ID"),
        fieldWithPath("items[].primaryMuscles[].name").type(STRING).description("근육 이름"),
        fieldWithPath("items[].primaryMuscles[].activation")
                .type(NUMBER)
                .description("활성화도 0~100 (이 운동에서 가장 많이 쓴 근육이 100)"),
        fieldWithPath("items[].secondaryMuscles").type(ARRAY).description("보조근 (주동근과 겹치는 근육은 빠진다)"),
        fieldWithPath("items[].secondaryMuscles[].muscleId").type(STRING).description("근육 ID"),
        fieldWithPath("items[].secondaryMuscles[].name").type(STRING).description("근육 이름"),
        fieldWithPath("items[].secondaryMuscles[].activation")
                .type(NUMBER)
                .description("활성화도 0~100 (이 운동에서 가장 많이 쓴 근육이 100)"),
        fieldWithPath("items[].likeCount").type(NUMBER).description("좋아요 수"),
        fieldWithPath("items[].likedByMe").type(BOOLEAN).description("내가 좋아요를 눌렀는지"),
        fieldWithPath("items[].commentCount").type(NUMBER).description("댓글 수"),
        fieldWithPath("items[].createdAt").type(STRING).description("피드가 만들어진 시각"),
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
    @DisplayName("피드 목록 조회")
    void getFeeds() throws Exception {
        given(feedQueryService.getFeeds(LOGIN_USER_ID, PageQuery.of(0, 20)))
                .willReturn(new FeedListResponse(List.of(FEED), false));

        mockMvc.perform(get("/api/v1/feeds")
                        .header(HttpHeaders.AUTHORIZATION, bearer())
                        .param("page", "0")
                        .param("limit", "20"))
                .andExpect(status().isOk())
                .andDo(document(
                        "feed-list",
                        ResourceSnippetParameters.builder()
                                .tag(TAG)
                                .summary("피드 목록 조회")
                                .description(
                                        "내 피드와 내가 팔로우한 사용자의 피드를 최신순으로 조회한다. 팔로우한 사용자의 나만 보기 피드는 빠진다. 무게 숨기기 피드는 작성자가 아니면 totalVolume·maxWeight 가 null 이다. page 를 올려 가며 다음 페이지를 잇고, hasNext 가 false 면 끝이다.")
                                .queryParameters(PAGE_PARAMETERS)
                                .responseFields(FEED_SUMMARY_PAGE_FIELDS)
                                .build()));
    }

    @Test
    @DisplayName("사용자 피드 목록 조회")
    void getUserFeeds() throws Exception {
        given(feedQueryService.getUserFeeds(LOGIN_USER_ID, OTHER_USER_ID, PageQuery.of(0, 20)))
                .willReturn(new FeedListResponse(List.of(FEED), false));

        mockMvc.perform(get("/api/v1/users/{userId}/feeds", OTHER_USER_ID)
                        .header(HttpHeaders.AUTHORIZATION, bearer())
                        .param("page", "0")
                        .param("limit", "20"))
                .andExpect(status().isOk())
                .andDo(document(
                        "feed-user-list",
                        ResourceSnippetParameters.builder()
                                .tag(TAG)
                                .summary("사용자 피드 목록 조회")
                                .description(
                                        "한 사용자가 공유한 운동 기록 중 내게 보이는 것을 최신순으로 조회한다. 본인이면 전부, 그 밖에는 공개만 보인다. 항목 모양은 피드 목록과 같다. 없는 사용자이거나 나와 차단 관계면 404.")
                                .pathParameters(parameterWithName("userId").description("사용자 ID"))
                                .queryParameters(PAGE_PARAMETERS)
                                .responseFields(FEED_SUMMARY_PAGE_FIELDS)
                                .build()));
    }

    @Test
    @DisplayName("피드 조회")
    void getFeed() throws Exception {
        given(feedQueryService.getFeed(LOGIN_USER_ID, FEED_ID))
                .willReturn(new FeedDetailResponse(
                        FEED_ID,
                        WORKOUT_ID,
                        new FeedDetailResponse.AuthorResponse(OTHER_USER_ID, "헬린이", PROFILE_IMAGE_URL),
                        "토요일 아침 가슴 운동",
                        "오늘 벤치 PR 갱신",
                        FeedVisibility.PUBLIC,
                        Instant.parse("2026-09-26T23:30:00Z"),
                        3600,
                        4,
                        16,
                        false,
                        true,
                        new BigDecimal("5240.00"),
                        new BigDecimal("80.00"),
                        List.of(new FeedDetailResponse.MuscleResponse(CHEST_ID, "가슴", 100)),
                        List.of(new FeedDetailResponse.MuscleResponse(TRICEPS_ID, "삼두", 50)),
                        12,
                        true,
                        3,
                        Instant.parse("2026-09-27T00:40:00Z")));

        mockMvc.perform(get("/api/v1/feeds/{feedId}", FEED_ID).header(HttpHeaders.AUTHORIZATION, bearer()))
                .andExpect(status().isOk())
                .andDo(document(
                        "feed-detail",
                        ResourceSnippetParameters.builder()
                                .tag(TAG)
                                .summary("피드 조회")
                                .description(
                                        "피드 글 하나를 조회한다. 항목 모양은 피드 목록의 한 항목과 같다. 종목·세트는 v2 운동 기록 상세 조회(GET /api/v2/workouts/{workoutId})로, "
                                                + "댓글은 댓글 목록 조회(GET /api/v1/feeds/{feedId}/comments)로 본다. "
                                                + "남의 나만 보기 피드면 403 FEED_FORBIDDEN, 없는 피드이거나 작성자와 차단 관계면 404 FEED_NOT_FOUND.")
                                .pathParameters(parameterWithName("feedId").description("피드 ID"))
                                .responseFields(
                                        fieldWithPath("id").type(STRING).description("피드 ID"),
                                        fieldWithPath("workoutId").type(STRING).description("운동 기록 ID"),
                                        fieldWithPath("author").type(OBJECT).description("작성자"),
                                        fieldWithPath("author.userId")
                                                .type(STRING)
                                                .description("작성자 사용자 ID"),
                                        fieldWithPath("author.nickname")
                                                .type(STRING)
                                                .description("작성자 닉네임"),
                                        fieldWithPath("author.profileImageUrl")
                                                .type(STRING)
                                                .description("작성자 프로필 사진 URL. 없으면 null")
                                                .optional(),
                                        fieldWithPath("title")
                                                .type(STRING)
                                                .description("운동 기록으로 만든 제목 (요일·시간대·주동근, 예: 토요일 아침 가슴 운동)"),
                                        fieldWithPath("content")
                                                .type(STRING)
                                                .description("본문. 없으면 null")
                                                .optional(),
                                        fieldWithPath("visibility")
                                                .type(STRING)
                                                .description("공개 범위 (PUBLIC: 공개·PRIVATE: 나만 보기)"),
                                        fieldWithPath("startedAt").type(STRING).description("운동 시작 시각"),
                                        fieldWithPath("activeDuration")
                                                .type(NUMBER)
                                                .description("운동 시간(초)"),
                                        fieldWithPath("exerciseCount")
                                                .type(NUMBER)
                                                .description("종목 수"),
                                        fieldWithPath("setCount").type(NUMBER).description("세트 수"),
                                        fieldWithPath("hideWeight")
                                                .type(BOOLEAN)
                                                .description("무게 숨기기 여부"),
                                        fieldWithPath("hideHeartRate")
                                                .type(BOOLEAN)
                                                .description("심박 숨기기 여부. 심박 요약은 기록 상세에서만 내려 준다"),
                                        fieldWithPath("totalVolume")
                                                .type(NUMBER)
                                                .description("총 중량(kg). 무게 숨기기 피드는 작성자가 아니면 null")
                                                .optional(),
                                        fieldWithPath("maxWeight")
                                                .type(NUMBER)
                                                .description("최고 무게(kg). 무게 숨기기 피드는 작성자가 아니면 null, 무게 기록이 없어도 null")
                                                .optional(),
                                        fieldWithPath("primaryMuscles")
                                                .type(ARRAY)
                                                .description("주동근"),
                                        fieldWithPath("primaryMuscles[].muscleId")
                                                .type(STRING)
                                                .description("근육 ID"),
                                        fieldWithPath("primaryMuscles[].name")
                                                .type(STRING)
                                                .description("근육 이름"),
                                        fieldWithPath("primaryMuscles[].activation")
                                                .type(NUMBER)
                                                .description("활성화도 0~100 (이 운동에서 가장 많이 쓴 근육이 100)"),
                                        fieldWithPath("secondaryMuscles")
                                                .type(ARRAY)
                                                .description("보조근 (주동근과 겹치는 근육은 빠진다)"),
                                        fieldWithPath("secondaryMuscles[].muscleId")
                                                .type(STRING)
                                                .description("근육 ID"),
                                        fieldWithPath("secondaryMuscles[].name")
                                                .type(STRING)
                                                .description("근육 이름"),
                                        fieldWithPath("secondaryMuscles[].activation")
                                                .type(NUMBER)
                                                .description("활성화도 0~100 (이 운동에서 가장 많이 쓴 근육이 100)"),
                                        fieldWithPath("likeCount").type(NUMBER).description("좋아요 수"),
                                        fieldWithPath("likedByMe").type(BOOLEAN).description("내가 좋아요를 눌렀는지"),
                                        fieldWithPath("commentCount")
                                                .type(NUMBER)
                                                .description("댓글 수"),
                                        fieldWithPath("createdAt").type(STRING).description("피드가 만들어진 시각"))
                                .build()));
    }

    @Test
    @DisplayName("좋아요")
    void likeFeed() throws Exception {
        mockMvc.perform(post("/api/v1/feeds/{feedId}/likes", FEED_ID).header(HttpHeaders.AUTHORIZATION, bearer()))
                .andExpect(status().isNoContent())
                .andDo(document(
                        "feed-like",
                        ResourceSnippetParameters.builder()
                                .tag(TAG)
                                .summary("좋아요")
                                .description("피드에 좋아요를 남긴다. 이미 눌렀으면 그대로 둔다. 프로필이 있어야 하고, 피드가 공개 범위 안이어야 한다.")
                                .pathParameters(parameterWithName("feedId").description("피드 ID"))
                                .build()));
    }

    @Test
    @DisplayName("좋아요 취소")
    void unlikeFeed() throws Exception {
        mockMvc.perform(delete("/api/v1/feeds/{feedId}/likes", FEED_ID).header(HttpHeaders.AUTHORIZATION, bearer()))
                .andExpect(status().isNoContent())
                .andDo(document(
                        "feed-unlike",
                        ResourceSnippetParameters.builder()
                                .tag(TAG)
                                .summary("좋아요 취소")
                                .description("피드에 남긴 좋아요를 거둔다. 누른 적 없으면 그대로 둔다.")
                                .pathParameters(parameterWithName("feedId").description("피드 ID"))
                                .build()));
    }
}
