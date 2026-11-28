package com.fitset.api.legacy;

import static com.epages.restdocs.apispec.ResourceDocumentation.parameterWithName;
import static org.mockito.BDDMockito.given;
import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.get;
import static org.springframework.restdocs.payload.JsonFieldType.ARRAY;
import static org.springframework.restdocs.payload.JsonFieldType.BOOLEAN;
import static org.springframework.restdocs.payload.JsonFieldType.NUMBER;
import static org.springframework.restdocs.payload.JsonFieldType.OBJECT;
import static org.springframework.restdocs.payload.JsonFieldType.STRING;
import static org.springframework.restdocs.payload.PayloadDocumentation.fieldWithPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.epages.restdocs.apispec.ResourceSnippetParameters;
import com.fitset.api.ApiDocumentTestSupport;
import com.fitset.domain.exercise.ExerciseType;
import com.fitset.domain.social.feed.FeedVisibility;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.restdocs.payload.FieldDescriptor;

@DisplayName("레거시 워크아웃 API 문서")
public class LegacyWorkoutApiDocumentTest extends ApiDocumentTestSupport {

    private static final String TAG = "워크아웃";
    private static final UUID WORKOUT_ID = UUID.fromString("0199a1b2-0000-7000-8000-000000000501");
    private static final UUID ROUTINE_ID = UUID.fromString("0199a1b2-0000-7000-8000-000000000101");
    private static final UUID BENCH_PRESS_ID = UUID.fromString("0199a1b2-0000-7000-8000-000000000201");
    private static final UUID PLANK_ID = UUID.fromString("0199a1b2-0000-7000-8000-000000000202");
    private static final UUID FEED_ID = UUID.fromString("0199a1b2-0000-7000-8000-000000000b01");
    private static final LegacyWorkoutDetailResponse.AuthorResponse AUTHOR = new LegacyWorkoutDetailResponse.AuthorResponse(
            UUID.fromString("0199a1b2-0000-7000-8000-000000000002"), "헬린이", "https://lh3.googleusercontent.com/a/fitset-sample");
    private static final Instant STARTED_AT = Instant.parse("2026-09-27T09:00:00Z");
    private static final Instant ENDED_AT = Instant.parse("2026-09-27T10:00:00Z");
    private static final List<Integer> ZONE_SECONDS = List.of(120, 600, 1800, 660, 120);
    private static final List<LegacyWorkoutDetailResponse.BarResponse> HEART_RATE_BARS =
            Collections.nCopies(40, new LegacyWorkoutDetailResponse.BarResponse(118, 152));

    public static final FieldDescriptor[] LEGACY_WORKOUT_DETAIL_RESPONSE_FIELDS = {
            fieldWithPath("id").type(STRING).description("운동 기록 ID"),
            fieldWithPath("routineId").type(STRING).description("이 운동에 쓴 루틴 ID. 루틴 없이 했거나 루틴이 지워졌으면 null").optional(),
            fieldWithPath("startedAt").type(STRING).description("운동 시작 시각"),
            fieldWithPath("endedAt").type(STRING).description("운동 종료 시각"),
            fieldWithPath("pause").type(NUMBER).description("쉰 시간(초). endedAt - startedAt - activeDuration"),
            fieldWithPath("activeDuration").type(NUMBER).description("실제 운동한 시간(초)"),
            fieldWithPath("calories").type(NUMBER).description("소모 칼로리(kcal) 추정치. 체중 기록이 없으면 null").optional(),
            fieldWithPath("exercises").type(ARRAY).description("한 종목(순서대로)"),
            fieldWithPath("exercises[].id").type(STRING).description("운동 기록 안 종목 항목 ID"),
            fieldWithPath("exercises[].exerciseId").type(STRING).description("종목 ID"),
            fieldWithPath("exercises[].exerciseName").type(STRING).description("종목 이름"),
            fieldWithPath("exercises[].exerciseType").type(STRING).description("종목 기록 방식 (WEIGHT_AND_REPS·REPS_ONLY·DURATION)"),
            fieldWithPath("exercises[].sortOrder").type(NUMBER).description("종목 순서 (0 부터)"),
            fieldWithPath("exercises[].sets").type(ARRAY).description("세트(순서대로)"),
            fieldWithPath("exercises[].sets[].id").type(STRING).description("세트 ID"),
            fieldWithPath("exercises[].sets[].sortOrder").type(NUMBER).description("세트 순서 (0 부터)"),
            fieldWithPath("exercises[].sets[].weight").type(NUMBER).description("무게(kg). 기록하지 않았으면 null").optional(),
            fieldWithPath("exercises[].sets[].reps").type(NUMBER).description("횟수. 기록하지 않았으면 null").optional(),
            fieldWithPath("exercises[].sets[].duration").type(NUMBER).description("수행 시간(초). 기록하지 않았으면 null").optional(),
            fieldWithPath("exercises[].sets[].rest").type(NUMBER).description("세트 뒤 휴식 시간(초)"),
            fieldWithPath("exercises[].sets[].oneRepMax").type(NUMBER).description("1RM 추정치(kg, Epley). weight·reps 중 하나라도 없으면 null").optional(),
            fieldWithPath("exercises[].sets[].personalRecord").type(BOOLEAN).description("그 종목의 최고 기록 세트 여부 (작성자 기준)"),
            fieldWithPath("heartRate").type(OBJECT).description("워치 심박 요약. 워치 없이 한 운동이거나, 심박 숨기기 글을 작성자가 아닌 사람이 보면 null").optional(),
            fieldWithPath("heartRate.averageBpm").type(NUMBER).description("평균 심박(bpm)"),
            fieldWithPath("heartRate.maxBpm").type(NUMBER).description("그때의 최대 심박(bpm). 작성자에게만 주고 다른 사람에게는 null (구간 경계로 나이를 짐작할 수 있어서)").optional(),
            fieldWithPath("heartRate.bars").type(ARRAY).description("차트 막대 40개. 잰 값이 없는 칸은 null"),
            fieldWithPath("heartRate.bars[].min").type(NUMBER).description("그 칸의 최저 심박(bpm)"),
            fieldWithPath("heartRate.bars[].max").type(NUMBER).description("그 칸의 최고 심박(bpm)"),
            fieldWithPath("heartRate.zoneSeconds").type(ARRAY).description("심박 구간 1~5에 머문 시간(초) 5개"),
            fieldWithPath("feed").type(OBJECT).description("이 기록의 피드. 피드 없이 저장된 옛 기록이면 null").optional(),
            fieldWithPath("feed.id").type(STRING).description("피드 ID. 좋아요·댓글 API 의 feedId"),
            fieldWithPath("feed.author").type(OBJECT).description("작성자"),
            fieldWithPath("feed.author.userId").type(STRING).description("작성자 사용자 ID"),
            fieldWithPath("feed.author.nickname").type(STRING).description("작성자 닉네임"),
            fieldWithPath("feed.author.profileImageUrl").type(STRING).description("작성자 프로필 사진 URL. 없으면 null").optional(),
            fieldWithPath("feed.title").type(STRING).description("운동 기록으로 만든 제목 (요일·시간대·주동근, 예: 토요일 아침 가슴 운동)"),
            fieldWithPath("feed.content").type(STRING).description("본문. 없으면 null").optional(),
            fieldWithPath("feed.visibility").type(STRING).description("공개 범위 (PUBLIC: 공개·PRIVATE: 나만 보기)"),
            fieldWithPath("feed.hideWeight").type(BOOLEAN).description("무게 숨기기 여부"),
            fieldWithPath("feed.hideHeartRate").type(BOOLEAN).description("심박 숨기기 여부"),
            fieldWithPath("feed.primaryMuscles").type(ARRAY).description("주동근"),
            fieldWithPath("feed.primaryMuscles[].muscleId").type(STRING).description("근육 ID"),
            fieldWithPath("feed.primaryMuscles[].name").type(STRING).description("근육 이름"),
            fieldWithPath("feed.primaryMuscles[].activation").type(NUMBER).description("활성화도 0~100 (이 운동에서 가장 많이 쓴 근육이 100)"),
            fieldWithPath("feed.secondaryMuscles").type(ARRAY).description("보조근 (주동근과 겹치는 근육은 빠진다)"),
            fieldWithPath("feed.secondaryMuscles[].muscleId").type(STRING).description("근육 ID"),
            fieldWithPath("feed.secondaryMuscles[].name").type(STRING).description("근육 이름"),
            fieldWithPath("feed.secondaryMuscles[].activation").type(NUMBER).description("활성화도 0~100 (이 운동에서 가장 많이 쓴 근육이 100)"),
            fieldWithPath("feed.likeCount").type(NUMBER).description("좋아요 수"),
            fieldWithPath("feed.likedByMe").type(BOOLEAN).description("내가 좋아요를 눌렀는지"),
            fieldWithPath("feed.comments").type(ARRAY).description("댓글 (오래된 순, 나와 차단 관계인 사용자의 댓글은 빠진다)"),
            fieldWithPath("feed.comments[].id").type(STRING).description("댓글 ID"),
            fieldWithPath("feed.comments[].author").type(OBJECT).description("댓글 작성자"),
            fieldWithPath("feed.comments[].author.userId").type(STRING).description("댓글 작성자 사용자 ID"),
            fieldWithPath("feed.comments[].author.nickname").type(STRING).description("댓글 작성자 닉네임"),
            fieldWithPath("feed.comments[].author.profileImageUrl").type(STRING).description("댓글 작성자 프로필 사진 URL. 없으면 null").optional(),
            fieldWithPath("feed.comments[].content").type(STRING).description("댓글 내용"),
            fieldWithPath("feed.comments[].likeCount").type(NUMBER).description("댓글 좋아요 수"),
            fieldWithPath("feed.comments[].likedByMe").type(BOOLEAN).description("내가 댓글에 좋아요를 눌렀는지"),
            fieldWithPath("feed.comments[].createdAt").type(STRING).description("댓글 작성 시각"),
            fieldWithPath("feed.createdAt").type(STRING).description("피드가 만들어진 시각")
    };

    public static LegacyWorkoutDetailResponse legacyWorkoutDetail() {
        return new LegacyWorkoutDetailResponse(WORKOUT_ID, ROUTINE_ID, STARTED_AT, ENDED_AT, 300, 3300, 275, List.of(
                new LegacyWorkoutDetailResponse.ExerciseResponse(
                        UUID.fromString("0199a1b2-0000-7000-8000-000000000601"), BENCH_PRESS_ID, "벤치 프레스",
                        ExerciseType.WEIGHT_AND_REPS, 0, List.of(
                        new LegacyWorkoutDetailResponse.SetResponse(
                                UUID.fromString("0199a1b2-0000-7000-8000-000000000701"), 0,
                                new BigDecimal("60.00"), 10, null, 90, new BigDecimal("80.00"), true))),
                new LegacyWorkoutDetailResponse.ExerciseResponse(
                        UUID.fromString("0199a1b2-0000-7000-8000-000000000602"), PLANK_ID, "플랭크",
                        ExerciseType.DURATION, 1, List.of(
                        new LegacyWorkoutDetailResponse.SetResponse(
                                UUID.fromString("0199a1b2-0000-7000-8000-000000000702"), 0,
                                null, null, 60, 60, null, false)))),
                new LegacyWorkoutDetailResponse.HeartRateResponse(134, 192, HEART_RATE_BARS, ZONE_SECONDS),
                new LegacyWorkoutDetailResponse.FeedResponse(
                        FEED_ID, AUTHOR, "토요일 아침 가슴 운동", "오늘 벤치 PR 갱신", FeedVisibility.PUBLIC, false, false,
                        List.of(new LegacyWorkoutDetailResponse.MuscleResponse(UUID.fromString("0199a1b2-0000-7000-8000-000000000901"), "가슴", 100)),
                        List.of(new LegacyWorkoutDetailResponse.MuscleResponse(UUID.fromString("0199a1b2-0000-7000-8000-000000000902"), "삼두", 50)),
                        12, true,
                        List.of(new LegacyWorkoutDetailResponse.CommentResponse(
                                UUID.fromString("0199a1b2-0000-7000-8000-000000000a01"),
                                new LegacyWorkoutDetailResponse.AuthorResponse(UUID.fromString("0199a1b2-0000-7000-8000-000000000003"), "득근왕", null),
                                "대단해요!", 2, false, Instant.parse("2026-09-27T01:00:00Z"))),
                        Instant.parse("2026-09-27T00:40:00Z")));
    }

    @Test
    @DisplayName("운동 기록 상세 조회")
    void getWorkout() throws Exception {
        given(legacyWorkoutDetailService.getWorkout(LOGIN_USER_ID, WORKOUT_ID)).willReturn(legacyWorkoutDetail());

        mockMvc.perform(get("/api/v1/workouts/{workoutId}", WORKOUT_ID)
                        .header(HttpHeaders.AUTHORIZATION, bearer()))
                .andExpect(status().isOk())
                .andDo(document("workout-detail", ResourceSnippetParameters.builder()
                        .tag(TAG)
                        .summary("운동 기록 상세 조회")
                        .description("운동 기록과 그 피드(작성자·본문·공개 범위·근육·좋아요·댓글)를 함께 조회한다. 피드 상세 화면도 이 API 를 쓴다. "
                                + "본인 기록은 늘 보이고, 다른 사람 기록은 피드 공개 범위를 따른다 — 나만 보기면 403 FEED_FORBIDDEN, 작성자와 차단 관계면 404 FEED_NOT_FOUND. "
                                + "무게 숨기기 피드를 작성자가 아닌 사람이 보면 세트의 weight·oneRepMax 가 null 이다. "
                                + "심박 숨기기 피드를 작성자가 아닌 사람이 보면 heartRate 가 null 이고, 숨기지 않았어도 maxBpm 은 작성자에게만 준다. "
                                + "calories·personalRecord 는 보는 사람과 관계없이 작성자 기준이다. 지운 기록이면 404 WORKOUT_NOT_FOUND.")
                        .pathParameters(parameterWithName("workoutId").description("운동 기록 ID"))
                        .responseFields(LEGACY_WORKOUT_DETAIL_RESPONSE_FIELDS)
                        .build()));
    }
}
