package com.fitset.core.training.controller;

import static com.epages.restdocs.apispec.ResourceDocumentation.parameterWithName;
import static java.util.function.Function.identity;
import static org.mockito.ArgumentMatchers.any;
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

import com.epages.restdocs.apispec.ResourceSnippetParameters;
import com.epages.restdocs.apispec.SimpleType;
import com.fitset.core.exercise.domain.ExerciseType;
import com.fitset.core.social.domain.FeedVisibility;
import com.fitset.core.social.dto.WorkoutDetailResponse;
import com.fitset.core.social.dto.WorkoutDetailV2Response;
import com.fitset.core.support.ApiDocumentTestSupport;
import com.fitset.core.training.dto.CreateWorkoutResponse;
import com.fitset.core.training.dto.WorkoutListResponse;
import com.fitset.global.common.PageQuery;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.restdocs.payload.FieldDescriptor;

@DisplayName("운동 기록 API 문서")
class WorkoutApiDocumentTest extends ApiDocumentTestSupport {

    private static final String TAG = "워크아웃";
    private static final UUID CLIENT_ID = UUID.fromString("0199a1b2-0000-7000-8000-000000000601");
    private static final UUID WORKOUT_ID = UUID.fromString("0199a1b2-0000-7000-8000-000000000501");
    private static final UUID ROUTINE_ID = UUID.fromString("0199a1b2-0000-7000-8000-000000000101");
    private static final UUID BENCH_PRESS_ID = UUID.fromString("0199a1b2-0000-7000-8000-000000000201");
    private static final UUID PLANK_ID = UUID.fromString("0199a1b2-0000-7000-8000-000000000202");
    private static final UUID FEED_ID = UUID.fromString("0199a1b2-0000-7000-8000-000000000b01");
    private static final WorkoutDetailResponse.AuthorResponse AUTHOR = new WorkoutDetailResponse.AuthorResponse(
            UUID.fromString("0199a1b2-0000-7000-8000-000000000002"),
            "헬린이",
            "https://lh3.googleusercontent.com/a/fitset-sample");
    private static final Instant STARTED_AT = Instant.parse("2026-09-27T09:00:00Z");
    private static final Instant ENDED_AT = Instant.parse("2026-09-27T10:00:00Z");

    private static final String WORKOUT_BODY =
            """
            {
              "routineId": "%s",
              "startedAt": "2026-09-27T09:00:00Z",
              "endedAt": "2026-09-27T10:00:00Z",
              "activeDuration": 3300,
              "exercises": [
                {
                  "exerciseId": "%s",
                  "sets": [
                    { "weight": 60.0, "reps": 10, "duration": null, "rest": 90 }
                  ]
                },
                {
                  "exerciseId": "%s",
                  "sets": [
                    { "weight": null, "reps": null, "duration": 60, "rest": 60 }
                  ]
                }
              ]
            }"""
                    .formatted(ROUTINE_ID, BENCH_PRESS_ID, PLANK_ID);

    private static final FieldDescriptor[] WORKOUT_REQUEST_FIELDS = {
        fieldWithPath("routineId")
                .type(STRING)
                .description("이 운동에 쓴 루틴 ID. 루틴 없이 했으면 생략하거나 null")
                .optional(),
        fieldWithPath("startedAt").type(STRING).description("운동 시작 시각 (ISO-8601). 필수"),
        fieldWithPath("endedAt")
                .type(STRING)
                .description("운동 종료 시각 (ISO-8601). 필수, startedAt 보다 앞설 수 없고 startedAt 부터 24시간 이내, 지금보다 5분 넘게 뒤일 수 없다"),
        fieldWithPath("activeDuration")
                .type(NUMBER)
                .description("실제 운동한 시간(초). 필수, 0 이상이며 endedAt - startedAt 을 넘을 수 없다"),
        fieldWithPath("exercises").type(ARRAY).description("한 종목(순서대로). 1~100개"),
        fieldWithPath("exercises[].exerciseId").type(STRING).description("종목 ID. 필수"),
        fieldWithPath("exercises[].sets").type(ARRAY).description("세트(순서대로). 1~100개"),
        fieldWithPath("exercises[].sets[].weight")
                .type(NUMBER)
                .description("무게(kg). 0~1000. 무게를 쓰지 않는 종목은 생략하거나 null")
                .optional(),
        fieldWithPath("exercises[].sets[].reps")
                .type(NUMBER)
                .description("횟수. 0~1000. 시간으로 기록하는 종목은 생략하거나 null")
                .optional(),
        fieldWithPath("exercises[].sets[].duration")
                .type(NUMBER)
                .description("수행 시간(초). 0~86400. 시간으로 기록하지 않는 종목은 생략하거나 null")
                .optional(),
        fieldWithPath("exercises[].sets[].rest")
                .type(NUMBER)
                .description("세트 뒤 휴식 시간(초). 0~86400. 생략하면 0")
                .optional()
    };

    private static final List<WorkoutDetailResponse.BarResponse> HEART_RATE_BARS =
            Collections.nCopies(40, new WorkoutDetailResponse.BarResponse(118, 152));
    private static final List<Integer> ZONE_SECONDS = List.of(120, 600, 1800, 660, 120);

    private static final String WORKOUT_CREATE_BODY = WORKOUT_BODY
            .replaceFirst("\\{", "{\n  \"clientId\": \"" + CLIENT_ID + "\",")
            .replaceFirst(
                    "]\\s*}$",
                    """
                            ],
                              "heartRate": {
                                "averageBpm": 134,
                                "maxBpm": 192,
                                "bars": [%s],
                                "zoneSeconds": [120, 600, 1800, 660, 120]
                              },
                              "feed": { "content": "오늘 벤치 PR 갱신", "visibility": "PUBLIC", "hideWeight": false, "hideHeartRate": false }
                            }"""
                            .formatted(HEART_RATE_BARS.stream()
                                    .map(bar -> "{ \"min\": %d, \"max\": %d }".formatted(bar.min(), bar.max()))
                                    .collect(Collectors.joining(", "))));

    private static final FieldDescriptor[] WORKOUT_CREATE_REQUEST_FIELDS = Stream.of(
                    Stream.of(fieldWithPath("clientId")
                            .type(STRING)
                            .description(
                                    "앱이 만든 식별자(UUID). 필수. 같은 사용자가 같은 clientId 로 다시 보내면 새로 만들지 않고 처음 만든 것을 그대로 돌려준다")),
                    Stream.of(WORKOUT_REQUEST_FIELDS),
                    Stream.of(
                            fieldWithPath("heartRate")
                                    .type(OBJECT)
                                    .description("워치가 잰 심박 요약. 앱이 운동을 끝낼 때 계산한 값을 그대로 저장한다. 워치 없이 한 운동이면 생략하거나 null")
                                    .optional(),
                            fieldWithPath("heartRate.averageBpm")
                                    .type(NUMBER)
                                    .description("평균 심박(bpm). 필수, 1~250 이고 maxBpm 이하"),
                            fieldWithPath("heartRate.maxBpm")
                                    .type(NUMBER)
                                    .description(
                                            "그때의 최대 심박(bpm, 220 − 나이). 필수, 1~250. 다른 사람의 글에도 구간을 같은 기준으로 보이려고 기록에 함께 둔다"),
                            fieldWithPath("heartRate.bars")
                                    .type(ARRAY)
                                    .description("차트 막대 40개. 운동 시간을 40칸으로 나눈 칸마다 최저·최고 bpm. 잰 값이 없는 칸은 null. 정확히 40개"),
                            fieldWithPath("heartRate.bars[].min")
                                    .type(NUMBER)
                                    .description("그 칸의 최저 심박(bpm). 1 이상, max 이하"),
                            fieldWithPath("heartRate.bars[].max").type(NUMBER).description("그 칸의 최고 심박(bpm). 250 이하"),
                            fieldWithPath("heartRate.zoneSeconds")
                                    .type(ARRAY)
                                    .description("심박 구간 1~5에 머문 시간(초) 5개. 정확히 5개, 각 0 이상"),
                            fieldWithPath("feed").type(OBJECT).description("함께 만들 피드. 필수"),
                            fieldWithPath("feed.content")
                                    .type(STRING)
                                    .description("피드 본문 (최대 500자). 생략하면 null")
                                    .optional(),
                            fieldWithPath("feed.visibility")
                                    .type(STRING)
                                    .description("공개 범위 (PUBLIC: 공개·PRIVATE: 나만 보기). 필수"),
                            fieldWithPath("feed.hideWeight")
                                    .type(BOOLEAN)
                                    .description("무게 숨기기. 생략하면 false")
                                    .optional(),
                            fieldWithPath("feed.hideHeartRate")
                                    .type(BOOLEAN)
                                    .description("심박 숨기기. 생략하면 true(기본 숨김). 심박은 민감정보라 끄겠다고 고른 글만 다른 사람에게 보인다")
                                    .optional()))
            .flatMap(identity())
            .toArray(FieldDescriptor[]::new);

    private static final FieldDescriptor[] WORKOUT_DETAIL_RESPONSE_FIELDS = {
        fieldWithPath("id").type(STRING).description("운동 기록 ID"),
        fieldWithPath("routineId")
                .type(STRING)
                .description("이 운동에 쓴 루틴 ID. 루틴 없이 했거나 루틴이 지워졌으면 null")
                .optional(),
        fieldWithPath("startedAt").type(STRING).description("운동 시작 시각"),
        fieldWithPath("endedAt").type(STRING).description("운동 종료 시각"),
        fieldWithPath("pause").type(NUMBER).description("쉰 시간(초). endedAt - startedAt - activeDuration"),
        fieldWithPath("activeDuration").type(NUMBER).description("실제 운동한 시간(초)"),
        fieldWithPath("calories")
                .type(NUMBER)
                .description("소모 칼로리(kcal) 추정치. 체중 기록이 없으면 null")
                .optional(),
        fieldWithPath("exercises").type(ARRAY).description("한 종목(순서대로)"),
        fieldWithPath("exercises[].id").type(STRING).description("운동 기록 안 종목 항목 ID"),
        fieldWithPath("exercises[].exerciseId").type(STRING).description("종목 ID"),
        fieldWithPath("exercises[].exerciseName").type(STRING).description("종목 이름"),
        fieldWithPath("exercises[].exerciseType")
                .type(STRING)
                .description("종목 기록 방식 (WEIGHT_AND_REPS·REPS_ONLY·DURATION)"),
        fieldWithPath("exercises[].sortOrder").type(NUMBER).description("종목 순서 (0 부터)"),
        fieldWithPath("exercises[].sets").type(ARRAY).description("세트(순서대로)"),
        fieldWithPath("exercises[].sets[].id").type(STRING).description("세트 ID"),
        fieldWithPath("exercises[].sets[].sortOrder").type(NUMBER).description("세트 순서 (0 부터)"),
        fieldWithPath("exercises[].sets[].weight")
                .type(NUMBER)
                .description("무게(kg). 기록하지 않았으면 null")
                .optional(),
        fieldWithPath("exercises[].sets[].reps")
                .type(NUMBER)
                .description("횟수. 기록하지 않았으면 null")
                .optional(),
        fieldWithPath("exercises[].sets[].duration")
                .type(NUMBER)
                .description("수행 시간(초). 기록하지 않았으면 null")
                .optional(),
        fieldWithPath("exercises[].sets[].rest").type(NUMBER).description("세트 뒤 휴식 시간(초)"),
        fieldWithPath("exercises[].sets[].oneRepMax")
                .type(NUMBER)
                .description("1RM 추정치(kg, Epley). weight·reps 중 하나라도 없으면 null")
                .optional(),
        fieldWithPath("exercises[].sets[].personalRecord").type(BOOLEAN).description("그 종목의 최고 기록 세트 여부 (작성자 기준)"),
        fieldWithPath("heartRate")
                .type(OBJECT)
                .description("워치 심박 요약. 워치 없이 한 운동이거나, 심박 숨기기 글을 작성자가 아닌 사람이 보면 null")
                .optional(),
        fieldWithPath("heartRate.averageBpm").type(NUMBER).description("평균 심박(bpm)"),
        fieldWithPath("heartRate.maxBpm")
                .type(NUMBER)
                .description("그때의 최대 심박(bpm). 작성자에게만 주고 다른 사람에게는 null (구간 경계로 나이를 짐작할 수 있어서)")
                .optional(),
        fieldWithPath("heartRate.bars").type(ARRAY).description("차트 막대 40개. 잰 값이 없는 칸은 null"),
        fieldWithPath("heartRate.bars[].min").type(NUMBER).description("그 칸의 최저 심박(bpm)"),
        fieldWithPath("heartRate.bars[].max").type(NUMBER).description("그 칸의 최고 심박(bpm)"),
        fieldWithPath("heartRate.zoneSeconds").type(ARRAY).description("심박 구간 1~5에 머문 시간(초) 5개"),
        fieldWithPath("feed")
                .type(OBJECT)
                .description("이 기록의 피드. 피드 없이 저장된 옛 기록이면 null")
                .optional(),
        fieldWithPath("feed.id").type(STRING).description("피드 ID. 좋아요·댓글 API 의 feedId"),
        fieldWithPath("feed.author").type(OBJECT).description("작성자"),
        fieldWithPath("feed.author.userId").type(STRING).description("작성자 사용자 ID"),
        fieldWithPath("feed.author.nickname").type(STRING).description("작성자 닉네임"),
        fieldWithPath("feed.author.profileImageUrl")
                .type(STRING)
                .description("작성자 프로필 사진 URL. 없으면 null")
                .optional(),
        fieldWithPath("feed.title").type(STRING).description("운동 기록으로 만든 제목 (요일·시간대·주동근, 예: 토요일 아침 가슴 운동)"),
        fieldWithPath("feed.content").type(STRING).description("본문. 없으면 null").optional(),
        fieldWithPath("feed.visibility").type(STRING).description("공개 범위 (PUBLIC: 공개·PRIVATE: 나만 보기)"),
        fieldWithPath("feed.hideWeight").type(BOOLEAN).description("무게 숨기기 여부"),
        fieldWithPath("feed.hideHeartRate").type(BOOLEAN).description("심박 숨기기 여부"),
        fieldWithPath("feed.primaryMuscles").type(ARRAY).description("주동근"),
        fieldWithPath("feed.primaryMuscles[].muscleId").type(STRING).description("근육 ID"),
        fieldWithPath("feed.primaryMuscles[].name").type(STRING).description("근육 이름"),
        fieldWithPath("feed.primaryMuscles[].activation")
                .type(NUMBER)
                .description("활성화도 0~100 (이 운동에서 가장 많이 쓴 근육이 100)"),
        fieldWithPath("feed.secondaryMuscles").type(ARRAY).description("보조근 (주동근과 겹치는 근육은 빠진다)"),
        fieldWithPath("feed.secondaryMuscles[].muscleId").type(STRING).description("근육 ID"),
        fieldWithPath("feed.secondaryMuscles[].name").type(STRING).description("근육 이름"),
        fieldWithPath("feed.secondaryMuscles[].activation")
                .type(NUMBER)
                .description("활성화도 0~100 (이 운동에서 가장 많이 쓴 근육이 100)"),
        fieldWithPath("feed.likeCount").type(NUMBER).description("좋아요 수"),
        fieldWithPath("feed.likedByMe").type(BOOLEAN).description("내가 좋아요를 눌렀는지"),
        fieldWithPath("feed.comments").type(ARRAY).description("댓글 (오래된 순, 나와 차단 관계인 사용자의 댓글은 빠진다)"),
        fieldWithPath("feed.comments[].id").type(STRING).description("댓글 ID"),
        fieldWithPath("feed.comments[].author").type(OBJECT).description("댓글 작성자"),
        fieldWithPath("feed.comments[].author.userId").type(STRING).description("댓글 작성자 사용자 ID"),
        fieldWithPath("feed.comments[].author.nickname").type(STRING).description("댓글 작성자 닉네임"),
        fieldWithPath("feed.comments[].author.profileImageUrl")
                .type(STRING)
                .description("댓글 작성자 프로필 사진 URL. 없으면 null")
                .optional(),
        fieldWithPath("feed.comments[].content").type(STRING).description("댓글 내용"),
        fieldWithPath("feed.comments[].likeCount").type(NUMBER).description("댓글 좋아요 수"),
        fieldWithPath("feed.comments[].likedByMe").type(BOOLEAN).description("내가 댓글에 좋아요를 눌렀는지"),
        fieldWithPath("feed.comments[].createdAt").type(STRING).description("댓글 작성 시각"),
        fieldWithPath("feed.createdAt").type(STRING).description("피드가 만들어진 시각")
    };

    private static final FieldDescriptor[] WORKOUT_DETAIL_V2_RESPONSE_FIELDS = Stream.concat(
                    Arrays.stream(WORKOUT_DETAIL_RESPONSE_FIELDS)
                            .filter(field -> !field.getPath().startsWith("feed")),
                    Stream.of(fieldWithPath("feedId")
                            .type(STRING)
                            .description("이 기록의 피드 ID. 피드 조회·댓글 목록 조회·좋아요 API 의 feedId. 피드 없이 저장된 옛 기록이면 null")
                            .optional()))
            .toArray(FieldDescriptor[]::new);

    private static WorkoutDetailV2Response workoutDetailV2() {
        return new WorkoutDetailV2Response(
                WORKOUT_ID,
                ROUTINE_ID,
                STARTED_AT,
                ENDED_AT,
                300,
                3300,
                275,
                List.of(
                        new WorkoutDetailV2Response.ExerciseResponse(
                                UUID.fromString("0199a1b2-0000-7000-8000-000000000601"),
                                BENCH_PRESS_ID,
                                "벤치 프레스",
                                ExerciseType.WEIGHT_AND_REPS,
                                0,
                                List.of(new WorkoutDetailV2Response.SetResponse(
                                        UUID.fromString("0199a1b2-0000-7000-8000-000000000701"),
                                        0,
                                        new BigDecimal("60.00"),
                                        10,
                                        null,
                                        90,
                                        new BigDecimal("80.00"),
                                        true))),
                        new WorkoutDetailV2Response.ExerciseResponse(
                                UUID.fromString("0199a1b2-0000-7000-8000-000000000602"),
                                PLANK_ID,
                                "플랭크",
                                ExerciseType.DURATION,
                                1,
                                List.of(new WorkoutDetailV2Response.SetResponse(
                                        UUID.fromString("0199a1b2-0000-7000-8000-000000000702"),
                                        0,
                                        null,
                                        null,
                                        60,
                                        60,
                                        null,
                                        false)))),
                new WorkoutDetailV2Response.HeartRateResponse(
                        134,
                        192,
                        Collections.nCopies(40, new WorkoutDetailV2Response.BarResponse(118, 152)),
                        ZONE_SECONDS),
                FEED_ID);
    }

    private static WorkoutDetailResponse workoutDetail() {
        return new WorkoutDetailResponse(
                WORKOUT_ID,
                ROUTINE_ID,
                STARTED_AT,
                ENDED_AT,
                300,
                3300,
                275,
                List.of(
                        new WorkoutDetailResponse.ExerciseResponse(
                                UUID.fromString("0199a1b2-0000-7000-8000-000000000601"),
                                BENCH_PRESS_ID,
                                "벤치 프레스",
                                ExerciseType.WEIGHT_AND_REPS,
                                0,
                                List.of(new WorkoutDetailResponse.SetResponse(
                                        UUID.fromString("0199a1b2-0000-7000-8000-000000000701"),
                                        0,
                                        new BigDecimal("60.00"),
                                        10,
                                        null,
                                        90,
                                        new BigDecimal("80.00"),
                                        true))),
                        new WorkoutDetailResponse.ExerciseResponse(
                                UUID.fromString("0199a1b2-0000-7000-8000-000000000602"),
                                PLANK_ID,
                                "플랭크",
                                ExerciseType.DURATION,
                                1,
                                List.of(new WorkoutDetailResponse.SetResponse(
                                        UUID.fromString("0199a1b2-0000-7000-8000-000000000702"),
                                        0,
                                        null,
                                        null,
                                        60,
                                        60,
                                        null,
                                        false)))),
                new WorkoutDetailResponse.HeartRateResponse(134, 192, HEART_RATE_BARS, ZONE_SECONDS),
                new WorkoutDetailResponse.FeedResponse(
                        FEED_ID,
                        AUTHOR,
                        "토요일 아침 가슴 운동",
                        "오늘 벤치 PR 갱신",
                        FeedVisibility.PUBLIC,
                        false,
                        false,
                        List.of(new WorkoutDetailResponse.MuscleResponse(
                                UUID.fromString("0199a1b2-0000-7000-8000-000000000901"), "가슴", 100)),
                        List.of(new WorkoutDetailResponse.MuscleResponse(
                                UUID.fromString("0199a1b2-0000-7000-8000-000000000902"), "삼두", 50)),
                        12,
                        true,
                        List.of(new WorkoutDetailResponse.CommentResponse(
                                UUID.fromString("0199a1b2-0000-7000-8000-000000000a01"),
                                new WorkoutDetailResponse.AuthorResponse(
                                        UUID.fromString("0199a1b2-0000-7000-8000-000000000003"), "득근왕", null),
                                "대단해요!",
                                2,
                                false,
                                Instant.parse("2026-09-27T01:00:00Z"))),
                        Instant.parse("2026-09-27T00:40:00Z")));
    }

    @Test
    @DisplayName("운동 기록 목록 조회")
    void getWorkouts() throws Exception {
        given(workoutService.getWorkouts(eq(LOGIN_USER_ID), any(), any(), any(), eq(PageQuery.of(0, 20))))
                .willReturn(new WorkoutListResponse(
                        List.of(new WorkoutListResponse.WorkoutResponse(
                                WORKOUT_ID,
                                "가슴·삼두 루틴 A",
                                STARTED_AT,
                                ENDED_AT,
                                300,
                                3300,
                                2,
                                new BigDecimal("600.00"),
                                Instant.parse("2026-09-27T10:00:05Z"),
                                null)),
                        false));

        mockMvc.perform(get("/api/v1/workouts")
                        .header(HttpHeaders.AUTHORIZATION, bearer())
                        .param("yearMonth", "2026-09")
                        .param("routineId", ROUTINE_ID.toString())
                        .param("page", "0")
                        .param("limit", "20"))
                .andExpect(status().isOk())
                .andDo(document(
                        "workout-list",
                        ResourceSnippetParameters.builder()
                                .tag(TAG)
                                .summary("운동 기록 목록 조회")
                                .description(
                                        "본인 운동 기록을 최신순(시작 시각 역순)으로 조회한다. 항목마다 루틴 이름(루틴 없이 했거나 루틴이 지워졌으면 null)·종목 수·총 볼륨을 준다. routineId 를 주면 그 루틴으로 한 기록만 준다(루틴 상세의 회차별 볼륨 추이). page 를 올려 가며 다음 페이지를 잇고, hasNext 가 false 면 끝이다. "
                                                + "updatedSince 를 주면 그 시각 이후(초과)에 만들어졌거나 고쳐졌거나 지워진 기록만 updatedAt 오름차순으로 준다. 지운 기록은 deletedAt 이 채워져 온다(주지 않으면 지운 기록은 빠지고 deletedAt 은 항상 null).")
                                .queryParameters(
                                        parameterWithName("yearMonth")
                                                .description("조회할 달 (yyyy-MM, KST 기준). 생략하면 전체 기간")
                                                .optional(),
                                        parameterWithName("routineId")
                                                .description("이 루틴으로 한 기록만. 생략하면 전체")
                                                .optional(),
                                        parameterWithName("updatedSince")
                                                .description("이 시각 이후(초과) 바뀐 기록만 (ISO-8601). 생략하면 지우지 않은 전체")
                                                .optional(),
                                        parameterWithName("page")
                                                .type(SimpleType.INTEGER)
                                                .description("0 부터 시작하는 페이지 번호. 기본 0")
                                                .optional(),
                                        parameterWithName("limit")
                                                .type(SimpleType.INTEGER)
                                                .description("페이지당 개수 (1~100). 기본 20")
                                                .optional())
                                .responseFields(
                                        fieldWithPath("items").type(ARRAY).description("운동 기록 목록"),
                                        fieldWithPath("items[].id").type(STRING).description("운동 기록 ID"),
                                        fieldWithPath("items[].routineName")
                                                .type(STRING)
                                                .description("루틴 이름. 루틴 없이 했거나 루틴이 지워졌으면 null")
                                                .optional(),
                                        fieldWithPath("items[].startedAt")
                                                .type(STRING)
                                                .description("운동 시작 시각"),
                                        fieldWithPath("items[].endedAt")
                                                .type(STRING)
                                                .description("운동 종료 시각"),
                                        fieldWithPath("items[].pause")
                                                .type(NUMBER)
                                                .description("쉰 시간(초). endedAt - startedAt - activeDuration"),
                                        fieldWithPath("items[].activeDuration")
                                                .type(NUMBER)
                                                .description("실제 운동한 시간(초)"),
                                        fieldWithPath("items[].exerciseCount")
                                                .type(NUMBER)
                                                .description("종목 수"),
                                        fieldWithPath("items[].totalVolume")
                                                .type(NUMBER)
                                                .description("총 볼륨(kg). 세트별 weight × reps 합, 없으면 0"),
                                        fieldWithPath("items[].updatedAt")
                                                .type(STRING)
                                                .description("마지막 수정 시각"),
                                        fieldWithPath("items[].deletedAt")
                                                .type(STRING)
                                                .description("지운 시각. updatedSince 를 줬을 때 지운 기록만 채워진다")
                                                .optional(),
                                        fieldWithPath("hasNext").type(BOOLEAN).description("다음 페이지 존재 여부"))
                                .build()));
    }

    @Test
    @DisplayName("운동 기록 상세 조회")
    void getWorkout() throws Exception {
        given(workoutDetailService.getWorkout(LOGIN_USER_ID, WORKOUT_ID)).willReturn(workoutDetail());

        mockMvc.perform(get("/api/v1/workouts/{workoutId}", WORKOUT_ID).header(HttpHeaders.AUTHORIZATION, bearer()))
                .andExpect(status().isOk())
                .andDo(document(
                        "workout-detail",
                        ResourceSnippetParameters.builder()
                                .tag(TAG)
                                .summary("운동 기록 상세 조회")
                                .description(
                                        "운동 기록과 그 피드(작성자·본문·공개 범위·근육·좋아요·댓글)를 함께 조회한다. 피드 상세 화면도 이 API 를 쓴다. "
                                                + "본인 기록은 늘 보이고, 다른 사람 기록은 피드 공개 범위를 따른다 — 나만 보기면 403 FEED_FORBIDDEN, 작성자와 차단 관계면 404 FEED_NOT_FOUND. "
                                                + "무게 숨기기 피드를 작성자가 아닌 사람이 보면 세트의 weight·oneRepMax 가 null 이다. "
                                                + "심박 숨기기 피드를 작성자가 아닌 사람이 보면 heartRate 가 null 이고, 숨기지 않았어도 maxBpm 은 작성자에게만 준다. "
                                                + "calories·personalRecord 는 보는 사람과 관계없이 작성자 기준이다. 지운 기록이면 404 WORKOUT_NOT_FOUND.")
                                .pathParameters(parameterWithName("workoutId").description("운동 기록 ID"))
                                .responseFields(WORKOUT_DETAIL_RESPONSE_FIELDS)
                                .build()));
    }

    @Test
    @DisplayName("운동 기록 상세 조회 (v2)")
    void getWorkoutV2() throws Exception {
        given(workoutDetailService.getWorkoutV2(LOGIN_USER_ID, WORKOUT_ID)).willReturn(workoutDetailV2());

        mockMvc.perform(get("/api/v2/workouts/{workoutId}", WORKOUT_ID).header(HttpHeaders.AUTHORIZATION, bearer()))
                .andExpect(status().isOk())
                .andDo(document(
                        "workout-detail-v2",
                        ResourceSnippetParameters.builder()
                                .tag(TAG)
                                .summary("운동 기록 상세 조회 (v2)")
                                .description(
                                        "운동 기록의 종목·세트·심박만 조회한다. v1 과 달리 피드 글과 댓글을 담지 않고 feedId 만 준다 — "
                                                + "피드 글은 피드 조회(GET /api/v1/feeds/{feedId})로, 댓글은 댓글 목록 조회(GET /api/v1/feeds/{feedId}/comments)로 본다. "
                                                + "권한과 숨김 규칙은 v1 과 같다. 본인 기록은 늘 보이고, 다른 사람 기록은 피드 공개 범위를 따른다 — 나만 보기면 403 FEED_FORBIDDEN, 작성자와 차단 관계면 404 FEED_NOT_FOUND. "
                                                + "무게 숨기기 피드를 작성자가 아닌 사람이 보면 세트의 weight·oneRepMax 가 null 이다. "
                                                + "심박 숨기기 피드를 작성자가 아닌 사람이 보면 heartRate 가 null 이고, 숨기지 않았어도 maxBpm 은 작성자에게만 준다. "
                                                + "calories·personalRecord 는 보는 사람과 관계없이 작성자 기준이다. 지운 기록이면 404 WORKOUT_NOT_FOUND.")
                                .pathParameters(parameterWithName("workoutId").description("운동 기록 ID"))
                                .responseFields(WORKOUT_DETAIL_V2_RESPONSE_FIELDS)
                                .build()));
    }

    @Test
    @DisplayName("운동 기록 저장")
    void createWorkout() throws Exception {
        given(workoutService.createWorkout(eq(LOGIN_USER_ID), any())).willReturn(new CreateWorkoutResponse(WORKOUT_ID));
        given(workoutDetailService.getWorkout(LOGIN_USER_ID, WORKOUT_ID)).willReturn(workoutDetail());

        mockMvc.perform(post("/api/v1/workouts")
                        .header(HttpHeaders.AUTHORIZATION, bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(WORKOUT_CREATE_BODY))
                .andExpect(status().isCreated())
                .andDo(document(
                        "workout-create",
                        ResourceSnippetParameters.builder()
                                .tag(TAG)
                                .summary("운동 기록 저장")
                                .description("완료한 운동을 종목·세트까지 통째로 기록하고, 저장된 상세를 조회와 같은 모양으로 돌려준다. "
                                        + "이번 운동이 최고 기록을 갈아치웠다면 그 세트의 personalRecord 가 true 다. "
                                        + "heartRate 로 받은 워치 심박 요약은 기록에 붙여 두고 상세에서 같은 모양으로 돌려준다. 전체 수정(PUT)으로는 바뀌지 않는다. "
                                        + "feed 로 받은 본문·공개 범위·무게 숨기기·심박 숨기기로 피드도 함께 만든다. 피드의 제목·운동 시간·중량·근육은 이 기록에서 읽으므로 기록을 고치면 피드에도 반영된다. "
                                        + "소셜 프로필이 없으면 404 PROFILE_NOT_FOUND 이고 기록도 남지 않는다. "
                                        + "같은 clientId 로 다시 보내면 새로 만들거나 피드를 다시 만들지 않고 처음 저장한 상세를 201 로 돌려준다(본문 내용은 무시). "
                                        + "그 기록을 이미 지웠으면 409 WORKOUT_DELETED.")
                                .requestFields(WORKOUT_CREATE_REQUEST_FIELDS)
                                .responseFields(WORKOUT_DETAIL_RESPONSE_FIELDS)
                                .build()));
    }

    @Test
    @DisplayName("운동 기록 전체 수정")
    void updateWorkout() throws Exception {
        mockMvc.perform(put("/api/v1/workouts/{workoutId}", WORKOUT_ID)
                        .header(HttpHeaders.AUTHORIZATION, bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(WORKOUT_BODY))
                .andExpect(status().isNoContent())
                .andDo(document(
                        "workout-update",
                        ResourceSnippetParameters.builder()
                                .tag(TAG)
                                .summary("운동 기록 전체 수정")
                                .description("운동 기록을 통째로 교체한다(종목·세트 전량 삭제 후 재삽입). 본문 없이 204 로 답한다. 본인 소유만.")
                                .pathParameters(parameterWithName("workoutId").description("운동 기록 ID"))
                                .requestFields(WORKOUT_REQUEST_FIELDS)
                                .build()));
    }

    @Test
    @DisplayName("운동 기록 삭제")
    void deleteWorkout() throws Exception {
        mockMvc.perform(delete("/api/v1/workouts/{workoutId}", WORKOUT_ID).header(HttpHeaders.AUTHORIZATION, bearer()))
                .andExpect(status().isNoContent())
                .andDo(document(
                        "workout-delete",
                        ResourceSnippetParameters.builder()
                                .tag(TAG)
                                .summary("운동 기록 삭제")
                                .description(
                                        "운동 기록을 지운다. 지운 기록은 목록·상세·통계에서 빠지고, 목록에 updatedSince 를 주면 deletedAt 과 함께 온다. 그 기록의 피드도 댓글·좋아요와 함께 지운다. 본인 소유만.")
                                .pathParameters(parameterWithName("workoutId").description("운동 기록 ID"))
                                .build()));
    }
}
