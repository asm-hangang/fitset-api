package com.fitset.api.ranking.controller;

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
import com.fitset.api.ApiDocumentTestSupport;
import com.fitset.api.ranking.usecase.GetMyWorkoutDurationRankUseCase;
import com.fitset.api.ranking.usecase.GetMyWorkoutVolumeRankUseCase;
import com.fitset.api.ranking.usecase.GetWorkoutDurationRankingUseCase;
import com.fitset.api.ranking.usecase.GetWorkoutVolumeRankingUseCase;
import com.fitset.api.ranking.usecase.output.WorkoutDurationRankOutput;
import com.fitset.api.ranking.usecase.output.WorkoutVolumeRankOutput;
import com.fitset.core.domain.ranking.RankingPeriod;
import com.fitset.core.domain.ranking.RankingScope;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;

class RankingApiDocumentTest extends ApiDocumentTestSupport {

    private static final String TAG = "랭킹";
    private static final UUID OTHER_USER_ID = UUID.fromString("0199a1b2-0000-7000-8000-000000000002");

    private static ParameterDescriptorWithType period() {
        return parameterWithName("period").description("집계 기간 (WEEKLY · MONTHLY). 필수");
    }

    private static ParameterDescriptorWithType scope() {
        return parameterWithName("scope").description("순위를 매길 범위 (ALL · FOLLOWING). FOLLOWING 은 나와 내가 팔로우한 사람. 기본 ALL").optional();
    }

    private static ParameterDescriptorWithType page() {
        return parameterWithName("page").type(SimpleType.INTEGER).description("0 부터 시작하는 페이지 번호. 기본 0").optional();
    }

    private static ParameterDescriptorWithType limit() {
        return parameterWithName("limit").type(SimpleType.INTEGER).description("페이지당 개수 (1~100). 기본 20").optional();
    }

    @Test
    void 기간별_운동_볼륨_랭킹_조회() throws Exception {
        given(getWorkoutVolumeRankingUseCase.execute(
                new GetWorkoutVolumeRankingUseCase.Input(LOGIN_USER_ID, RankingPeriod.WEEKLY, RankingScope.ALL, 0, 20)))
                .willReturn(new GetWorkoutVolumeRankingUseCase.Output(List.of(
                        new WorkoutVolumeRankOutput(1, OTHER_USER_ID, "헬스왕", "https://k.kakaocdn.net/dn/profile/other.jpg", new BigDecimal("32400.00")),
                        new WorkoutVolumeRankOutput(2, LOGIN_USER_ID, "핏셋러", "https://k.kakaocdn.net/dn/profile/me.jpg", new BigDecimal("18750.50"))),
                        true));

        mockMvc.perform(get("/api/v1/rankings/workout-volume")
                        .header(HttpHeaders.AUTHORIZATION, bearer())
                        .param("period", "WEEKLY")
                        .param("scope", "ALL")
                        .param("page", "0")
                        .param("limit", "20"))
                .andExpect(status().isOk())
                .andDo(document("ranking-workout-volume", ResourceSnippetParameters.builder()
                        .tag(TAG)
                        .summary("기간별 운동 볼륨 랭킹 조회")
                        .description("""
                                기간 총 볼륨(weight × reps 합)으로 줄 세워 돌려준다. scope=FOLLOWING 이면 나와 내가 팔로우한 사람만 센다. 기간은 KST 기준 이번 주(월요일 시작)·이번 달이다.
                                중량·횟수를 기록한 세트만 센다 — 맨몸·시간 종목만 한 사용자는 볼륨이 쌓이지 않아 순위에 오르지 않는다.
                                동점은 묶지 않고 순번을 준다. 정렬은 볼륨 내림차순, 같으면 userId 오름차순으로 고정한다.""")
                        .queryParameters(period(), scope(), page(), limit())
                        .responseFields(
                                fieldWithPath("items").type(ARRAY).description("순위 목록"),
                                fieldWithPath("items[].rank").type(NUMBER).description("순위 (1 부터, 동점도 순번)"),
                                fieldWithPath("items[].userId").type(STRING).description("사용자 ID"),
                                fieldWithPath("items[].nickname").type(STRING).description("닉네임"),
                                fieldWithPath("items[].profileImageUrl").type(STRING).description("프로필 사진 URL"),
                                fieldWithPath("items[].volume").type(NUMBER).description("기간 총 볼륨(kg), 소수 둘째 자리"),
                                fieldWithPath("hasNext").type(BOOLEAN).description("다음 페이지 존재 여부"))
                        .build()));
    }

    @Test
    void 기간별_운동_볼륨_내_순위_조회() throws Exception {
        given(getMyWorkoutVolumeRankUseCase.execute(
                new GetMyWorkoutVolumeRankUseCase.Input(LOGIN_USER_ID, RankingPeriod.WEEKLY, RankingScope.ALL)))
                .willReturn(new GetMyWorkoutVolumeRankUseCase.Output(2, new BigDecimal("18750.50"), 37));

        mockMvc.perform(get("/api/v1/rankings/workout-volume/me")
                        .header(HttpHeaders.AUTHORIZATION, bearer())
                        .param("period", "WEEKLY")
                        .param("scope", "ALL"))
                .andExpect(status().isOk())
                .andDo(document("ranking-workout-volume-me", ResourceSnippetParameters.builder()
                        .tag(TAG)
                        .summary("기간별 운동 볼륨 내 순위 조회")
                        .description("""
                                같은 기간·같은 기준으로 본인 순위만 돌려준다. 목록과 함께 그리라고 나눠 둔 것이라 페이지를 넘겨도 다시 부르지 않아도 된다.
                                기간 안에 중량 기록이 없으면 순위가 없으므로 rank 는 null, volume 은 0 이다.""")
                        .queryParameters(period(), scope())
                        .responseFields(
                                fieldWithPath("rank").type(NUMBER).description("내 순위. 기간 안에 중량 기록이 없으면 null").optional(),
                                fieldWithPath("volume").type(NUMBER).description("내 기간 총 볼륨(kg), 소수 둘째 자리. 기록이 없으면 0"),
                                fieldWithPath("participantCount").type(NUMBER).description("순위에 오른 사람 수 (같은 기간·범위에서 중량 기록이 있는 사용자 수)"))
                        .build()));
    }

    @Test
    void 기간별_운동_시간_랭킹_조회() throws Exception {
        given(getWorkoutDurationRankingUseCase.execute(
                new GetWorkoutDurationRankingUseCase.Input(LOGIN_USER_ID, RankingPeriod.MONTHLY, RankingScope.FOLLOWING, 0, 20)))
                .willReturn(new GetWorkoutDurationRankingUseCase.Output(List.of(
                        new WorkoutDurationRankOutput(1, OTHER_USER_ID, "헬스왕", "https://k.kakaocdn.net/dn/profile/other.jpg", 54000),
                        new WorkoutDurationRankOutput(2, LOGIN_USER_ID, "핏셋러", "https://k.kakaocdn.net/dn/profile/me.jpg", 43200)),
                        false));

        mockMvc.perform(get("/api/v1/rankings/workout-duration")
                        .header(HttpHeaders.AUTHORIZATION, bearer())
                        .param("period", "MONTHLY")
                        .param("scope", "FOLLOWING")
                        .param("page", "0")
                        .param("limit", "20"))
                .andExpect(status().isOk())
                .andDo(document("ranking-workout-duration", ResourceSnippetParameters.builder()
                        .tag(TAG)
                        .summary("기간별 운동 시간 랭킹 조회")
                        .description("""
                                기간 동안 실제 운동 시간(activeDuration 합, 초)으로 줄 세워 돌려준다. 기간은 KST 기준 이번 주(월요일 시작)·이번 달이다.
                                scope=FOLLOWING 이면 나와 내가 팔로우한 사람만 센다.
                                동점은 묶지 않고 순번을 준다. 정렬은 운동 시간 내림차순, 같으면 userId 오름차순으로 고정한다.""")
                        .queryParameters(period(), scope(), page(), limit())
                        .responseFields(
                                fieldWithPath("items").type(ARRAY).description("순위 목록"),
                                fieldWithPath("items[].rank").type(NUMBER).description("순위 (1 부터, 동점도 순번)"),
                                fieldWithPath("items[].userId").type(STRING).description("사용자 ID"),
                                fieldWithPath("items[].nickname").type(STRING).description("닉네임"),
                                fieldWithPath("items[].profileImageUrl").type(STRING).description("프로필 사진 URL"),
                                fieldWithPath("items[].duration").type(NUMBER).description("기간 실제 운동 시간 합(초)"),
                                fieldWithPath("hasNext").type(BOOLEAN).description("다음 페이지 존재 여부"))
                        .build()));
    }

    @Test
    void 기간별_운동_시간_내_순위_조회() throws Exception {
        given(getMyWorkoutDurationRankUseCase.execute(
                new GetMyWorkoutDurationRankUseCase.Input(LOGIN_USER_ID, RankingPeriod.MONTHLY, RankingScope.FOLLOWING)))
                .willReturn(new GetMyWorkoutDurationRankUseCase.Output(2, 43200, 8));

        mockMvc.perform(get("/api/v1/rankings/workout-duration/me")
                        .header(HttpHeaders.AUTHORIZATION, bearer())
                        .param("period", "MONTHLY")
                        .param("scope", "FOLLOWING"))
                .andExpect(status().isOk())
                .andDo(document("ranking-workout-duration-me", ResourceSnippetParameters.builder()
                        .tag(TAG)
                        .summary("기간별 운동 시간 내 순위 조회")
                        .description("같은 기간·범위로 본인 순위만 돌려준다. 기간 안에 운동 기록이 없으면 rank 는 null, duration 은 0 이다.")
                        .queryParameters(period(), scope())
                        .responseFields(
                                fieldWithPath("rank").type(NUMBER).description("내 순위. 기간 안에 운동 기록이 없으면 null").optional(),
                                fieldWithPath("duration").type(NUMBER).description("내 기간 실제 운동 시간 합(초). 기록이 없으면 0"),
                                fieldWithPath("participantCount").type(NUMBER).description("순위에 오른 사람 수 (같은 기간·범위에서 운동 기록이 있는 사용자 수)"))
                        .build()));
    }
}
