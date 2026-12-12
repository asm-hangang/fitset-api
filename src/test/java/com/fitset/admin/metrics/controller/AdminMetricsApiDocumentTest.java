package com.fitset.admin.metrics.controller;

import static org.mockito.BDDMockito.given;
import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.get;
import static org.springframework.restdocs.payload.JsonFieldType.ARRAY;
import static org.springframework.restdocs.payload.JsonFieldType.NUMBER;
import static org.springframework.restdocs.payload.JsonFieldType.OBJECT;
import static org.springframework.restdocs.payload.JsonFieldType.STRING;
import static org.springframework.restdocs.payload.PayloadDocumentation.fieldWithPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.epages.restdocs.apispec.ResourceDocumentation;
import com.epages.restdocs.apispec.ResourceSnippetParameters;
import com.epages.restdocs.apispec.SimpleType;
import com.fitset.admin.metrics.dto.SocialMetricsResponse;
import com.fitset.admin.metrics.dto.UserMetricsResponse;
import com.fitset.admin.metrics.dto.WorkoutMetricsResponse;
import com.fitset.core.auth.domain.AuthProvider;
import com.fitset.core.social.domain.FeedVisibility;
import com.fitset.core.user.domain.Gender;
import com.fitset.core.user.domain.Level;
import com.fitset.core.user.domain.WorkoutGoal;
import com.fitset.global.support.ApiDocumentTestSupport;
import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.restdocs.payload.FieldDescriptor;

@DisplayName("관리자 지표 API 문서")
class AdminMetricsApiDocumentTest extends ApiDocumentTestSupport {

    private static final LocalDate START = LocalDate.parse("2026-10-25");
    private static final LocalDate END = LocalDate.parse("2026-10-31");
    private static final String DAYS_DESCRIPTION = "오늘(KST)을 포함한 기간 일수(1~180). 기본 30. 지난 기간은 그 바로 앞의 같은 일수다";

    @Test
    @DisplayName("운동 지표 조회")
    void getWorkoutMetrics() throws Exception {
        given(adminMetricsService.getWorkoutMetrics(7))
                .willReturn(new WorkoutMetricsResponse(
                        START,
                        END,
                        new WorkoutMetricsResponse.SummaryResponse(
                                240, 132, 4210, 980, 864000, new BigDecimal("1250300.00")),
                        new WorkoutMetricsResponse.SummaryResponse(
                                205, 118, 3600, 860, 738000, new BigDecimal("1100100.00")),
                        List.of(new WorkoutMetricsResponse.DailyResponse(
                                END, 38, 30, 690, 136800, new BigDecimal("201500.00"))),
                        List.of(new WorkoutMetricsResponse.ExerciseResponse(
                                UUID.fromString("0199a1b2-0000-7000-8000-000000000101"),
                                "바벨 벤치프레스",
                                "https://cdn.fitset.kro.kr/thumbnails/barbell-bench-press.webp",
                                120,
                                88,
                                540)),
                        List.of(new WorkoutMetricsResponse.MuscleResponse(
                                UUID.fromString("0199a1b2-0000-7000-8000-000000000201"), "가슴", 980)),
                        List.of(
                                new WorkoutMetricsResponse.DurationResponse(0, 20, 12),
                                new WorkoutMetricsResponse.DurationResponse(90, null, 30)),
                        List.of(new WorkoutMetricsResponse.TimeSlotResponse(DayOfWeek.MONDAY, 19, 24))));

        mockMvc.perform(get("/api/v1/admin/metrics/workouts")
                        .param("days", "7")
                        .header(HttpHeaders.AUTHORIZATION, adminBearer()))
                .andExpect(status().isOk())
                .andDo(document(
                        "admin-metrics-workouts",
                        ResourceSnippetParameters.builder()
                                .tag("관리자 지표")
                                .summary("운동 지표 조회")
                                .description(
                                        "기간과 지난 기간의 운동 합계, 일별 추이, 인기 종목, 주동근별 세트, 운동 시간 구간, KST 요일·시각 분포를 돌려준다. 삭제된 기록은 빼고 시작 시각 기준으로 센다.")
                                .queryParameters(ResourceDocumentation.parameterWithName("days")
                                        .type(SimpleType.INTEGER)
                                        .description(DAYS_DESCRIPTION)
                                        .optional())
                                .responseFields(concat(
                                        List.of(
                                                fieldWithPath("startDate")
                                                        .type(STRING)
                                                        .description("기간 첫날(KST)"),
                                                fieldWithPath("endDate")
                                                        .type(STRING)
                                                        .description("기간 마지막 날(KST, 오늘)"),
                                                fieldWithPath("current")
                                                        .type(OBJECT)
                                                        .description("기간 합계"),
                                                fieldWithPath("previous")
                                                        .type(OBJECT)
                                                        .description("지난 기간 합계")),
                                        workoutSummaryFields("current"),
                                        workoutSummaryFields("previous"),
                                        List.of(
                                                fieldWithPath("daily")
                                                        .type(ARRAY)
                                                        .description("일별 추이(오래된 날부터, 기록 없는 날은 0)"),
                                                fieldWithPath("daily[].date")
                                                        .type(STRING)
                                                        .description("날짜(KST)"),
                                                fieldWithPath("daily[].workoutCount")
                                                        .type(NUMBER)
                                                        .description("운동 기록 수"),
                                                fieldWithPath("daily[].userCount")
                                                        .type(NUMBER)
                                                        .description("운동한 사용자 수"),
                                                fieldWithPath("daily[].setCount")
                                                        .type(NUMBER)
                                                        .description("세트 수"),
                                                fieldWithPath("daily[].totalDuration")
                                                        .type(NUMBER)
                                                        .description("운동 시간 합(초)"),
                                                fieldWithPath("daily[].totalVolume")
                                                        .type(NUMBER)
                                                        .description("볼륨 합(kg)"),
                                                fieldWithPath("topExercises")
                                                        .type(ARRAY)
                                                        .description("수행 기록이 많은 종목 최대 10개"),
                                                fieldWithPath("topExercises[].exerciseId")
                                                        .type(STRING)
                                                        .description("종목 ID"),
                                                fieldWithPath("topExercises[].name")
                                                        .type(STRING)
                                                        .description("종목 이름"),
                                                fieldWithPath("topExercises[].thumbnailUrl")
                                                        .type(STRING)
                                                        .description("썸네일 URL"),
                                                fieldWithPath("topExercises[].workoutCount")
                                                        .type(NUMBER)
                                                        .description("이 종목이 들어간 기록 수"),
                                                fieldWithPath("topExercises[].userCount")
                                                        .type(NUMBER)
                                                        .description("이 종목을 한 사용자 수"),
                                                fieldWithPath("topExercises[].setCount")
                                                        .type(NUMBER)
                                                        .description("이 종목의 세트 수"),
                                                fieldWithPath("muscles")
                                                        .type(ARRAY)
                                                        .description("주동근별 세트 수(많은 순)"),
                                                fieldWithPath("muscles[].muscleId")
                                                        .type(STRING)
                                                        .description("근육 ID"),
                                                fieldWithPath("muscles[].name")
                                                        .type(STRING)
                                                        .description("근육 이름"),
                                                fieldWithPath("muscles[].setCount")
                                                        .type(NUMBER)
                                                        .description("그 근육을 주동근으로 쓰는 종목의 세트 수"),
                                                fieldWithPath("durations")
                                                        .type(ARRAY)
                                                        .description("운동 시간(활동 시간) 구간별 기록 수. 구간은 0·20·40·60·90분 경계"),
                                                fieldWithPath("durations[].minMinutes")
                                                        .type(NUMBER)
                                                        .description("구간 시작(분, 포함)"),
                                                fieldWithPath("durations[].maxMinutes")
                                                        .type(NUMBER)
                                                        .description("구간 끝(분, 제외). 마지막 구간은 null")
                                                        .optional(),
                                                fieldWithPath("durations[].workoutCount")
                                                        .type(NUMBER)
                                                        .description("기록 수"),
                                                fieldWithPath("timeSlots")
                                                        .type(ARRAY)
                                                        .description("KST 요일·시각별 기록 수. 기록이 있는 칸만, 월요일·0시부터"),
                                                fieldWithPath("timeSlots[].dayOfWeek")
                                                        .type(STRING)
                                                        .description("요일(MONDAY~SUNDAY)"),
                                                fieldWithPath("timeSlots[].hour")
                                                        .type(NUMBER)
                                                        .description("시각(0~23)"),
                                                fieldWithPath("timeSlots[].workoutCount")
                                                        .type(NUMBER)
                                                        .description("기록 수"))))
                                .build()));
    }

    @Test
    @DisplayName("사용자 지표 조회")
    void getUserMetrics() throws Exception {
        given(adminMetricsService.getUserMetrics(30))
                .willReturn(new UserMetricsResponse(
                        START,
                        END,
                        1280,
                        1104,
                        212,
                        180,
                        640,
                        598,
                        96,
                        310,
                        640,
                        new UserMetricsResponse.FunnelResponse(212, 188, 121),
                        List.of(new UserMetricsResponse.DailyResponse(END, 12, 96)),
                        List.of(
                                new UserMetricsResponse.ProviderResponse(AuthProvider.KAKAO, 820),
                                new UserMetricsResponse.ProviderResponse(AuthProvider.GOOGLE, 310),
                                new UserMetricsResponse.ProviderResponse(AuthProvider.APPLE, 150)),
                        List.of(
                                new UserMetricsResponse.GenderResponse(Gender.MALE, 700),
                                new UserMetricsResponse.GenderResponse(Gender.FEMALE, 404)),
                        List.of(new UserMetricsResponse.LevelResponse(Level.BEGINNER, 540)),
                        List.of(new UserMetricsResponse.GoalResponse(WorkoutGoal.HYPERTROPHY, 610)),
                        List.of(new UserMetricsResponse.AgeGroupResponse(20, 620)),
                        List.of(new UserMetricsResponse.TopUserResponse(
                                UUID.fromString("0199a1b2-0000-7000-8000-000000000301"),
                                "헬창러",
                                "https://placehold.co/200x200?text=FitSet",
                                28,
                                100800,
                                new BigDecimal("98000.00")))));

        mockMvc.perform(get("/api/v1/admin/metrics/users").header(HttpHeaders.AUTHORIZATION, adminBearer()))
                .andExpect(status().isOk())
                .andDo(document(
                        "admin-metrics-users",
                        ResourceSnippetParameters.builder()
                                .tag("관리자 지표")
                                .summary("사용자 지표 조회")
                                .description(
                                        "가입·활성 사용자 수, 기간에 가입한 사용자의 프로필 생성·첫 운동 흐름, 일별 가입·활성 추이, 가입 경로·성별·수준·목표·연령대 분포, 운동을 많이 한 사용자를 돌려준다. 활성 사용자는 그 기간에 운동을 기록한 사용자다.")
                                .queryParameters(ResourceDocumentation.parameterWithName("days")
                                        .type(SimpleType.INTEGER)
                                        .description(DAYS_DESCRIPTION)
                                        .optional())
                                .responseFields(
                                        fieldWithPath("startDate").type(STRING).description("기간 첫날(KST)"),
                                        fieldWithPath("endDate").type(STRING).description("기간 마지막 날(KST, 오늘)"),
                                        fieldWithPath("totalUserCount")
                                                .type(NUMBER)
                                                .description("전체 가입자 수"),
                                        fieldWithPath("profileUserCount")
                                                .type(NUMBER)
                                                .description("프로필을 만든 사용자 수"),
                                        fieldWithPath("signupCount")
                                                .type(NUMBER)
                                                .description("기간 가입자 수"),
                                        fieldWithPath("previousSignupCount")
                                                .type(NUMBER)
                                                .description("지난 기간 가입자 수"),
                                        fieldWithPath("activeUserCount")
                                                .type(NUMBER)
                                                .description("기간 활성 사용자 수"),
                                        fieldWithPath("previousActiveUserCount")
                                                .type(NUMBER)
                                                .description("지난 기간 활성 사용자 수"),
                                        fieldWithPath("dailyActiveUserCount")
                                                .type(NUMBER)
                                                .description("오늘 활성 사용자 수(DAU)"),
                                        fieldWithPath("weeklyActiveUserCount")
                                                .type(NUMBER)
                                                .description("최근 7일 활성 사용자 수(WAU)"),
                                        fieldWithPath("monthlyActiveUserCount")
                                                .type(NUMBER)
                                                .description("최근 30일 활성 사용자 수(MAU)"),
                                        fieldWithPath("funnel").type(OBJECT).description("기간에 가입한 사용자의 가입 흐름"),
                                        fieldWithPath("funnel.signupCount")
                                                .type(NUMBER)
                                                .description("가입한 사용자 수"),
                                        fieldWithPath("funnel.profileCount")
                                                .type(NUMBER)
                                                .description("그중 프로필을 만든 사용자 수"),
                                        fieldWithPath("funnel.workoutUserCount")
                                                .type(NUMBER)
                                                .description("그중 운동을 한 번이라도 기록한 사용자 수"),
                                        fieldWithPath("daily").type(ARRAY).description("일별 추이(오래된 날부터, 없는 날은 0)"),
                                        fieldWithPath("daily[].date")
                                                .type(STRING)
                                                .description("날짜(KST)"),
                                        fieldWithPath("daily[].signupCount")
                                                .type(NUMBER)
                                                .description("가입자 수"),
                                        fieldWithPath("daily[].activeUserCount")
                                                .type(NUMBER)
                                                .description("운동을 기록한 사용자 수"),
                                        fieldWithPath("providers").type(ARRAY).description("가입 경로별 사용자 수(전체 기간)"),
                                        fieldWithPath("providers[].provider")
                                                .type(STRING)
                                                .description("가입 경로(KAKAO·GOOGLE·APPLE)"),
                                        fieldWithPath("providers[].userCount")
                                                .type(NUMBER)
                                                .description("사용자 수"),
                                        fieldWithPath("genders").type(ARRAY).description("성별 사용자 수(프로필 기준, 전체 기간)"),
                                        fieldWithPath("genders[].gender")
                                                .type(STRING)
                                                .description("성별(MALE·FEMALE)"),
                                        fieldWithPath("genders[].userCount")
                                                .type(NUMBER)
                                                .description("사용자 수"),
                                        fieldWithPath("levels").type(ARRAY).description("운동 수준별 사용자 수"),
                                        fieldWithPath("levels[].level")
                                                .type(STRING)
                                                .description("수준(BEGINNER·INTERMEDIATE·ADVANCED)"),
                                        fieldWithPath("levels[].userCount")
                                                .type(NUMBER)
                                                .description("사용자 수"),
                                        fieldWithPath("goals").type(ARRAY).description("운동 목표별 사용자 수"),
                                        fieldWithPath("goals[].workoutGoal")
                                                .type(STRING)
                                                .description("목표(HYPERTROPHY·STRENGTH·WEIGHT_LOSS·ENDURANCE)"),
                                        fieldWithPath("goals[].userCount")
                                                .type(NUMBER)
                                                .description("사용자 수"),
                                        fieldWithPath("ageGroups")
                                                .type(ARRAY)
                                                .description("연령대별 사용자 수(어린 순). 올해에서 태어난 해를 뺀 나이"),
                                        fieldWithPath("ageGroups[].ageGroup")
                                                .type(NUMBER)
                                                .description("연령대(10·20·30…)"),
                                        fieldWithPath("ageGroups[].userCount")
                                                .type(NUMBER)
                                                .description("사용자 수"),
                                        fieldWithPath("topUsers").type(ARRAY).description("기간에 운동을 많이 기록한 사용자 최대 10명"),
                                        fieldWithPath("topUsers[].userId")
                                                .type(STRING)
                                                .description("사용자 ID"),
                                        fieldWithPath("topUsers[].nickname")
                                                .type(STRING)
                                                .description("닉네임. 프로필이 없으면 null")
                                                .optional(),
                                        fieldWithPath("topUsers[].profileImageUrl")
                                                .type(STRING)
                                                .description("프로필 사진 URL. 프로필이 없으면 null")
                                                .optional(),
                                        fieldWithPath("topUsers[].workoutCount")
                                                .type(NUMBER)
                                                .description("운동 기록 수"),
                                        fieldWithPath("topUsers[].totalDuration")
                                                .type(NUMBER)
                                                .description("운동 시간 합(초)"),
                                        fieldWithPath("topUsers[].totalVolume")
                                                .type(NUMBER)
                                                .description("볼륨 합(kg)"))
                                .build()));
    }

    @Test
    @DisplayName("소셜 지표 조회")
    void getSocialMetrics() throws Exception {
        given(adminMetricsService.getSocialMetrics(30))
                .willReturn(new SocialMetricsResponse(
                        START,
                        END,
                        new SocialMetricsResponse.SummaryResponse(820, 1340, 5210, 410),
                        new SocialMetricsResponse.SummaryResponse(760, 1200, 4800, 380),
                        List.of(new SocialMetricsResponse.DailyResponse(END, 31, 52, 190, 14)),
                        List.of(
                                new SocialMetricsResponse.VisibilityResponse(FeedVisibility.PUBLIC, 690),
                                new SocialMetricsResponse.VisibilityResponse(FeedVisibility.PRIVATE, 130)),
                        List.of(new SocialMetricsResponse.FeedResponse(
                                UUID.fromString("0199a1b2-0000-7000-8000-000000000401"),
                                UUID.fromString("0199a1b2-0000-7000-8000-000000000301"),
                                "헬창러",
                                "금요일 저녁 가슴 운동",
                                "오늘 3대 500 찍었어요",
                                48,
                                12,
                                Instant.parse("2026-10-30T11:00:00Z")))));

        mockMvc.perform(get("/api/v1/admin/metrics/social").header(HttpHeaders.AUTHORIZATION, adminBearer()))
                .andExpect(status().isOk())
                .andDo(document(
                        "admin-metrics-social",
                        ResourceSnippetParameters.builder()
                                .tag("관리자 지표")
                                .summary("소셜 지표 조회")
                                .description(
                                        "기간과 지난 기간의 피드·댓글·좋아요·팔로우 수, 일별 추이, 기간에 올라온 피드의 공개 범위 분포, 그 피드 중 좋아요가 많은 5개를 돌려준다.")
                                .queryParameters(ResourceDocumentation.parameterWithName("days")
                                        .type(SimpleType.INTEGER)
                                        .description(DAYS_DESCRIPTION)
                                        .optional())
                                .responseFields(concat(
                                        List.of(
                                                fieldWithPath("startDate")
                                                        .type(STRING)
                                                        .description("기간 첫날(KST)"),
                                                fieldWithPath("endDate")
                                                        .type(STRING)
                                                        .description("기간 마지막 날(KST, 오늘)"),
                                                fieldWithPath("current")
                                                        .type(OBJECT)
                                                        .description("기간 합계"),
                                                fieldWithPath("previous")
                                                        .type(OBJECT)
                                                        .description("지난 기간 합계")),
                                        socialSummaryFields("current"),
                                        socialSummaryFields("previous"),
                                        List.of(
                                                fieldWithPath("daily")
                                                        .type(ARRAY)
                                                        .description("일별 추이(오래된 날부터, 없는 날은 0)"),
                                                fieldWithPath("daily[].date")
                                                        .type(STRING)
                                                        .description("날짜(KST)"),
                                                fieldWithPath("daily[].feedCount")
                                                        .type(NUMBER)
                                                        .description("피드 수"),
                                                fieldWithPath("daily[].commentCount")
                                                        .type(NUMBER)
                                                        .description("댓글 수"),
                                                fieldWithPath("daily[].likeCount")
                                                        .type(NUMBER)
                                                        .description("피드 좋아요 수"),
                                                fieldWithPath("daily[].followCount")
                                                        .type(NUMBER)
                                                        .description("팔로우 수"),
                                                fieldWithPath("visibilities")
                                                        .type(ARRAY)
                                                        .description("기간 피드의 공개 범위별 수"),
                                                fieldWithPath("visibilities[].visibility")
                                                        .type(STRING)
                                                        .description("공개 범위(PUBLIC·PRIVATE)"),
                                                fieldWithPath("visibilities[].feedCount")
                                                        .type(NUMBER)
                                                        .description("피드 수"),
                                                fieldWithPath("topFeeds")
                                                        .type(ARRAY)
                                                        .description("기간 피드 중 좋아요가 많은 최대 5개"),
                                                fieldWithPath("topFeeds[].id")
                                                        .type(STRING)
                                                        .description("피드 ID"),
                                                fieldWithPath("topFeeds[].userId")
                                                        .type(STRING)
                                                        .description("작성자 ID"),
                                                fieldWithPath("topFeeds[].nickname")
                                                        .type(STRING)
                                                        .description("작성자 닉네임. 프로필이 없으면 null")
                                                        .optional(),
                                                fieldWithPath("topFeeds[].title")
                                                        .type(STRING)
                                                        .description("기록 제목(요일·시간대·주동근)"),
                                                fieldWithPath("topFeeds[].content")
                                                        .type(STRING)
                                                        .description("본문. 없으면 null")
                                                        .optional(),
                                                fieldWithPath("topFeeds[].likeCount")
                                                        .type(NUMBER)
                                                        .description("좋아요 수"),
                                                fieldWithPath("topFeeds[].commentCount")
                                                        .type(NUMBER)
                                                        .description("댓글 수"),
                                                fieldWithPath("topFeeds[].createdAt")
                                                        .type(STRING)
                                                        .description("작성 시각"))))
                                .build()));
    }

    private static List<FieldDescriptor> workoutSummaryFields(String prefix) {
        return List.of(
                fieldWithPath(prefix + ".workoutCount").type(NUMBER).description("운동 기록 수"),
                fieldWithPath(prefix + ".userCount").type(NUMBER).description("운동한 사용자 수(중복 제외)"),
                fieldWithPath(prefix + ".setCount").type(NUMBER).description("세트 수"),
                fieldWithPath(prefix + ".exercisePerformedCount").type(NUMBER).description("기록마다 들어간 종목 수의 합"),
                fieldWithPath(prefix + ".totalDuration").type(NUMBER).description("운동(활동) 시간 합(초)"),
                fieldWithPath(prefix + ".totalVolume").type(NUMBER).description("볼륨 합(kg)"));
    }

    private static List<FieldDescriptor> socialSummaryFields(String prefix) {
        return List.of(
                fieldWithPath(prefix + ".feedCount").type(NUMBER).description("피드 수"),
                fieldWithPath(prefix + ".commentCount").type(NUMBER).description("댓글 수"),
                fieldWithPath(prefix + ".likeCount").type(NUMBER).description("피드 좋아요 수"),
                fieldWithPath(prefix + ".followCount").type(NUMBER).description("팔로우 수"));
    }

    @SafeVarargs
    private static List<FieldDescriptor> concat(List<FieldDescriptor>... groups) {
        return Arrays.stream(groups).flatMap(List::stream).toList();
    }
}
