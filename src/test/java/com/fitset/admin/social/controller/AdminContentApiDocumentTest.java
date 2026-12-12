package com.fitset.admin.social.controller;

import static org.mockito.BDDMockito.given;
import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.delete;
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
import com.fitset.admin.social.dto.CommentListResponse;
import com.fitset.admin.social.dto.FeedDetailResponse;
import com.fitset.admin.social.dto.FeedListResponse;
import com.fitset.core.social.domain.FeedVisibility;
import com.fitset.global.common.PageQuery;
import com.fitset.global.support.ApiDocumentTestSupport;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

@DisplayName("관리자 콘텐츠 API 문서")
class AdminContentApiDocumentTest extends ApiDocumentTestSupport {

    private static final String TAG = "관리자 콘텐츠";
    private static final UUID FEED_ID = UUID.fromString("0199a1b2-0000-7000-8000-0000000000f1");
    private static final UUID COMMENT_ID = UUID.fromString("0199a1b2-0000-7000-8000-0000000000c1");
    private static final UUID AUTHOR_ID = UUID.fromString("0199a1b2-0000-7000-8000-000000000003");

    @Test
    @DisplayName("관리자 최근 피드 조회")
    void getFeeds() throws Exception {
        given(adminContentService.getFeeds(AUTHOR_ID, PageQuery.of(0, 20)))
                .willReturn(new FeedListResponse(
                        List.of(new FeedListResponse.FeedResponse(
                                FEED_ID,
                                AUTHOR_ID,
                                "이주한",
                                "금요일 저녁 가슴 운동",
                                "오늘 3대 500 달성",
                                FeedVisibility.PUBLIC,
                                12,
                                3,
                                Instant.parse("2026-10-01T11:00:00Z"),
                                3600,
                                4,
                                16,
                                new BigDecimal("5400.00"))),
                        false));

        mockMvc.perform(get("/api/v1/admin/feeds")
                        .param("userId", AUTHOR_ID.toString())
                        .param("page", "0")
                        .param("limit", "20")
                        .header(HttpHeaders.AUTHORIZATION, adminBearer()))
                .andExpect(status().isOk())
                .andDo(document(
                        "admin-feed-list",
                        ResourceSnippetParameters.builder()
                                .tag(TAG)
                                .summary("최근 피드 조회")
                                .description(
                                        "공개 범위와 관계없이 모든 피드를 최신순으로 한 페이지씩 돌려준다. userId 를 주면 그 사용자의 피드(= 운동 기록)만 돌려준다.")
                                .queryParameters(
                                        ResourceDocumentation.parameterWithName("userId")
                                                .description("작성자 ID. 생략하면 전체")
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
                                        fieldWithPath("items").type(ARRAY).description("피드 목록"),
                                        fieldWithPath("items[].id").type(STRING).description("피드 ID"),
                                        fieldWithPath("items[].userId")
                                                .type(STRING)
                                                .description("작성자 ID"),
                                        fieldWithPath("items[].nickname")
                                                .type(STRING)
                                                .description("작성자 닉네임")
                                                .optional(),
                                        fieldWithPath("items[].title")
                                                .type(STRING)
                                                .description("제목"),
                                        fieldWithPath("items[].content")
                                                .type(STRING)
                                                .description("본문")
                                                .optional(),
                                        fieldWithPath("items[].visibility")
                                                .type(STRING)
                                                .description("공개 범위(PUBLIC·PRIVATE)"),
                                        fieldWithPath("items[].likeCount")
                                                .type(NUMBER)
                                                .description("좋아요 수"),
                                        fieldWithPath("items[].commentCount")
                                                .type(NUMBER)
                                                .description("댓글 수"),
                                        fieldWithPath("items[].createdAt")
                                                .type(STRING)
                                                .description("작성 시각(UTC)"),
                                        fieldWithPath("items[].activeDuration")
                                                .type(NUMBER)
                                                .description("기록의 운동(활동) 시간(초)"),
                                        fieldWithPath("items[].exerciseCount")
                                                .type(NUMBER)
                                                .description("기록의 종목 수"),
                                        fieldWithPath("items[].setCount")
                                                .type(NUMBER)
                                                .description("기록의 세트 수"),
                                        fieldWithPath("items[].totalVolume")
                                                .type(NUMBER)
                                                .description("기록의 볼륨 합(kg)"),
                                        fieldWithPath("hasNext").type(BOOLEAN).description("다음 페이지 여부"))
                                .build()));
    }

    @Test
    @DisplayName("관리자 피드 상세 조회")
    void getFeed() throws Exception {
        given(adminContentService.getFeed(FEED_ID))
                .willReturn(new FeedDetailResponse(
                        FEED_ID,
                        AUTHOR_ID,
                        "이주한",
                        "https://placehold.co/200x200?text=FitSet",
                        "금요일 저녁 가슴 운동",
                        "오늘 3대 500 달성",
                        FeedVisibility.PUBLIC,
                        false,
                        12,
                        1,
                        Instant.parse("2026-10-01T11:00:00Z"),
                        new FeedDetailResponse.WorkoutResponse(
                                UUID.fromString("0199a1b2-0000-7000-8000-000000000501"),
                                Instant.parse("2026-10-01T09:55:00Z"),
                                Instant.parse("2026-10-01T11:00:00Z"),
                                3600,
                                new BigDecimal("1080.00"),
                                2,
                                List.of(new FeedDetailResponse.WorkoutResponse.ExerciseResponse(
                                        UUID.fromString("0199a1b2-0000-7000-8000-000000000101"),
                                        "바벨 벤치프레스",
                                        List.of(
                                                new FeedDetailResponse.WorkoutResponse.SetResponse(
                                                        new BigDecimal("60.00"), 10, null),
                                                new FeedDetailResponse.WorkoutResponse.SetResponse(
                                                        new BigDecimal("60.00"), 8, null))))),
                        List.of(new FeedDetailResponse.CommentResponse(
                                COMMENT_ID,
                                UUID.fromString("0199a1b2-0000-7000-8000-000000000302"),
                                "운동왕",
                                null,
                                "멋져요!",
                                2,
                                Instant.parse("2026-10-01T11:05:00Z")))));

        mockMvc.perform(get("/api/v1/admin/feeds/{feedId}", FEED_ID).header(HttpHeaders.AUTHORIZATION, adminBearer()))
                .andExpect(status().isOk())
                .andDo(document(
                        "admin-feed-detail",
                        ResourceSnippetParameters.builder()
                                .tag(TAG)
                                .summary("피드 상세 조회")
                                .description(
                                        "공개 범위와 관계없이 피드 하나를 기록 내용(종목·세트)과 모든 댓글(오래된 순)과 함께 돌려준다. 중량 숨김 피드도 관리자에게는 중량을 보여 준다.")
                                .pathParameters(ResourceDocumentation.parameterWithName("feedId")
                                        .description("피드 ID"))
                                .responseFields(
                                        fieldWithPath("id").type(STRING).description("피드 ID"),
                                        fieldWithPath("userId").type(STRING).description("작성자 ID"),
                                        fieldWithPath("nickname")
                                                .type(STRING)
                                                .description("작성자 닉네임. 프로필이 없으면 null")
                                                .optional(),
                                        fieldWithPath("profileImageUrl")
                                                .type(STRING)
                                                .description("작성자 프로필 사진 URL. 프로필이 없으면 null")
                                                .optional(),
                                        fieldWithPath("title").type(STRING).description("기록 제목(요일·시간대·주동근)"),
                                        fieldWithPath("content")
                                                .type(STRING)
                                                .description("본문. 없으면 null")
                                                .optional(),
                                        fieldWithPath("visibility").type(STRING).description("공개 범위(PUBLIC·PRIVATE)"),
                                        fieldWithPath("hideWeight")
                                                .type(BOOLEAN)
                                                .description("작성자가 다른 사람에게 중량을 숨겼는지"),
                                        fieldWithPath("likeCount").type(NUMBER).description("좋아요 수"),
                                        fieldWithPath("commentCount")
                                                .type(NUMBER)
                                                .description("댓글 수"),
                                        fieldWithPath("createdAt").type(STRING).description("작성 시각(UTC)"),
                                        fieldWithPath("workout").type(OBJECT).description("피드의 운동 기록"),
                                        fieldWithPath("workout.id").type(STRING).description("기록 ID"),
                                        fieldWithPath("workout.startedAt")
                                                .type(STRING)
                                                .description("시작 시각(UTC)"),
                                        fieldWithPath("workout.endedAt")
                                                .type(STRING)
                                                .description("종료 시각(UTC)"),
                                        fieldWithPath("workout.activeDuration")
                                                .type(NUMBER)
                                                .description("운동(활동) 시간(초)"),
                                        fieldWithPath("workout.totalVolume")
                                                .type(NUMBER)
                                                .description("볼륨 합(kg)"),
                                        fieldWithPath("workout.setCount")
                                                .type(NUMBER)
                                                .description("세트 수"),
                                        fieldWithPath("workout.exercises")
                                                .type(ARRAY)
                                                .description("종목(수행 순)"),
                                        fieldWithPath("workout.exercises[].exerciseId")
                                                .type(STRING)
                                                .description("종목 ID"),
                                        fieldWithPath("workout.exercises[].name")
                                                .type(STRING)
                                                .description("종목 이름. 종목이 지워졌으면 null")
                                                .optional(),
                                        fieldWithPath("workout.exercises[].sets")
                                                .type(ARRAY)
                                                .description("세트(수행 순)"),
                                        fieldWithPath("workout.exercises[].sets[].weight")
                                                .type(NUMBER)
                                                .description("중량(kg). 기록하지 않으면 null")
                                                .optional(),
                                        fieldWithPath("workout.exercises[].sets[].reps")
                                                .type(NUMBER)
                                                .description("횟수. 기록하지 않으면 null")
                                                .optional(),
                                        fieldWithPath("workout.exercises[].sets[].duration")
                                                .type(NUMBER)
                                                .description("시간(초). 기록하지 않으면 null")
                                                .optional(),
                                        fieldWithPath("comments").type(ARRAY).description("댓글(오래된 순)"),
                                        fieldWithPath("comments[].id")
                                                .type(STRING)
                                                .description("댓글 ID"),
                                        fieldWithPath("comments[].userId")
                                                .type(STRING)
                                                .description("작성자 ID"),
                                        fieldWithPath("comments[].nickname")
                                                .type(STRING)
                                                .description("작성자 닉네임. 프로필이 없으면 null")
                                                .optional(),
                                        fieldWithPath("comments[].profileImageUrl")
                                                .type(STRING)
                                                .description("작성자 프로필 사진 URL. 프로필이 없으면 null")
                                                .optional(),
                                        fieldWithPath("comments[].content")
                                                .type(STRING)
                                                .description("본문"),
                                        fieldWithPath("comments[].likeCount")
                                                .type(NUMBER)
                                                .description("댓글 좋아요 수"),
                                        fieldWithPath("comments[].createdAt")
                                                .type(STRING)
                                                .description("작성 시각(UTC)"))
                                .build()));
    }

    @Test
    @DisplayName("관리자 피드 삭제")
    void deleteFeed() throws Exception {
        mockMvc.perform(delete("/api/v1/admin/feeds/{feedId}", FEED_ID)
                        .header(HttpHeaders.AUTHORIZATION, adminBearer()))
                .andExpect(status().isNoContent())
                .andDo(document(
                        "admin-feed-delete",
                        ResourceSnippetParameters.builder()
                                .tag(TAG)
                                .summary("피드 삭제")
                                .description("작성자와 관계없이 피드를 좋아요·댓글·알림과 함께 지운다.")
                                .pathParameters(ResourceDocumentation.parameterWithName("feedId")
                                        .description("피드 ID"))
                                .build()));
    }

    @Test
    @DisplayName("관리자 최근 댓글 조회")
    void getComments() throws Exception {
        given(adminContentService.getComments(PageQuery.of(0, 20)))
                .willReturn(new CommentListResponse(
                        List.of(new CommentListResponse.CommentResponse(
                                COMMENT_ID,
                                FEED_ID,
                                "금요일 저녁 가슴 운동",
                                AUTHOR_ID,
                                "이주한",
                                "광고 링크 도배",
                                Instant.parse("2026-10-01T11:05:00Z"))),
                        false));

        mockMvc.perform(get("/api/v1/admin/comments")
                        .param("page", "0")
                        .param("limit", "20")
                        .header(HttpHeaders.AUTHORIZATION, adminBearer()))
                .andExpect(status().isOk())
                .andDo(document(
                        "admin-comment-list",
                        ResourceSnippetParameters.builder()
                                .tag(TAG)
                                .summary("최근 댓글 조회")
                                .description("모든 댓글을 최신순으로 한 페이지씩 돌려준다.")
                                .queryParameters(
                                        ResourceDocumentation.parameterWithName("page")
                                                .type(SimpleType.INTEGER)
                                                .description("0 부터 시작하는 페이지 번호. 기본 0")
                                                .optional(),
                                        ResourceDocumentation.parameterWithName("limit")
                                                .type(SimpleType.INTEGER)
                                                .description("페이지당 개수(1~100). 기본 20")
                                                .optional())
                                .responseFields(
                                        fieldWithPath("items").type(ARRAY).description("댓글 목록"),
                                        fieldWithPath("items[].id").type(STRING).description("댓글 ID"),
                                        fieldWithPath("items[].feedId")
                                                .type(STRING)
                                                .description("댓글이 달린 피드 ID"),
                                        fieldWithPath("items[].feedTitle")
                                                .type(STRING)
                                                .description("댓글이 달린 피드의 기록 제목")
                                                .optional(),
                                        fieldWithPath("items[].userId")
                                                .type(STRING)
                                                .description("작성자 ID"),
                                        fieldWithPath("items[].nickname")
                                                .type(STRING)
                                                .description("작성자 닉네임")
                                                .optional(),
                                        fieldWithPath("items[].content")
                                                .type(STRING)
                                                .description("본문"),
                                        fieldWithPath("items[].createdAt")
                                                .type(STRING)
                                                .description("작성 시각(UTC)"),
                                        fieldWithPath("hasNext").type(BOOLEAN).description("다음 페이지 여부"))
                                .build()));
    }

    @Test
    @DisplayName("관리자 댓글 삭제")
    void deleteComment() throws Exception {
        mockMvc.perform(delete("/api/v1/admin/comments/{commentId}", COMMENT_ID)
                        .header(HttpHeaders.AUTHORIZATION, adminBearer()))
                .andExpect(status().isNoContent())
                .andDo(document(
                        "admin-comment-delete",
                        ResourceSnippetParameters.builder()
                                .tag(TAG)
                                .summary("댓글 삭제")
                                .description("작성자와 관계없이 댓글을 좋아요·알림과 함께 지운다.")
                                .pathParameters(ResourceDocumentation.parameterWithName("commentId")
                                        .description("댓글 ID"))
                                .build()));
    }
}
