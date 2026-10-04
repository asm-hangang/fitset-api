package com.fitset.user.controller;

import static com.epages.restdocs.apispec.ResourceDocumentation.parameterWithName;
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
import static org.springframework.restdocs.payload.JsonFieldType.STRING;
import static org.springframework.restdocs.payload.PayloadDocumentation.fieldWithPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.epages.restdocs.apispec.ResourceSnippetParameters;
import com.fitset.ApiDocumentTestSupport;
import com.fitset.user.domain.Gender;
import com.fitset.user.domain.Level;
import com.fitset.user.domain.WorkoutGoal;
import com.fitset.user.dto.AvoidedMuscleResponse;
import com.fitset.user.dto.BodyWeightHistoryResponse;
import com.fitset.user.dto.FavoriteExerciseResponse;
import com.fitset.user.dto.UserProfileResponse;
import com.fitset.user.dto.UserSettingResponse;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

class UserApiDocumentTest extends ApiDocumentTestSupport {

    private static final String TAG = "사용자";
    private static final UUID PROFILE_ID = UUID.fromString("0199a1b2-0000-7000-8000-000000000801");
    private static final UUID BODY_WEIGHT_HISTORY_ID = UUID.fromString("0199a1b2-0000-7000-8000-000000000901");
    private static final UUID BENCH_PRESS_ID = UUID.fromString("0199a1b2-0000-7000-8000-000000000201");
    private static final UUID CHEST_ID = UUID.fromString("0199a1b2-0000-7000-8000-000000001001");

    private static final String GENDER_DESCRIPTION = "성별 (MALE·FEMALE)";
    private static final String WORKOUT_GOAL_DESCRIPTION = "운동 목표 (HYPERTROPHY·STRENGTH·WEIGHT_LOSS·ENDURANCE)";
    private static final String LEVEL_DESCRIPTION = "운동 수준 (BEGINNER·INTERMEDIATE·ADVANCED)";

    @Test
    void 내_프로필_조회() throws Exception {
        given(userProfileService.getProfile(LOGIN_USER_ID))
                .willReturn(new UserProfileResponse(PROFILE_ID, "인화", "https://example.com/profile/inhwa.jpg",
                        Gender.MALE, LocalDate.parse("1998-03-15"), new BigDecimal("175.5"),
                        WorkoutGoal.HYPERTROPHY, Level.INTERMEDIATE));

        mockMvc.perform(get("/api/v1/users/me/profile")
                        .header(HttpHeaders.AUTHORIZATION, bearer()))
                .andExpect(status().isOk())
                .andDo(document("user-profile-get", ResourceSnippetParameters.builder()
                        .tag(TAG)
                        .summary("내 프로필 조회")
                        .description("로그인 사용자의 프로필을 반환한다. 없으면 404(온보딩 미완료).")
                        .responseFields(
                                fieldWithPath("id").type(STRING).description("프로필 ID"),
                                fieldWithPath("nickname").type(STRING).description("닉네임"),
                                fieldWithPath("profileImageUrl").type(STRING).description("프로필 사진 URL"),
                                fieldWithPath("gender").type(STRING).description(GENDER_DESCRIPTION),
                                fieldWithPath("birthDate").type(STRING).description("생년월일 (yyyy-MM-dd)"),
                                fieldWithPath("height").type(NUMBER).description("키(cm)"),
                                fieldWithPath("workoutGoal").type(STRING).description(WORKOUT_GOAL_DESCRIPTION),
                                fieldWithPath("level").type(STRING).description(LEVEL_DESCRIPTION))
                        .build()));
    }

    @Test
    void 프로필_생성() throws Exception {
        given(userProfileService.createProfile(eq(LOGIN_USER_ID), any())).willReturn(PROFILE_ID);

        mockMvc.perform(post("/api/v1/users/me/profile")
                        .header(HttpHeaders.AUTHORIZATION, bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nickname": "인화",
                                  "profileImageUrl": "https://example.com/profile/inhwa.jpg",
                                  "gender": "MALE",
                                  "birthDate": "1998-03-15",
                                  "height": 175.5,
                                  "weight": 72.3,
                                  "workoutGoal": "HYPERTROPHY",
                                  "level": "INTERMEDIATE"
                                }"""))
                .andExpect(status().isCreated())
                .andDo(document("user-profile-create", ResourceSnippetParameters.builder()
                        .tag(TAG)
                        .summary("프로필 생성(온보딩)")
                        .description("온보딩 시 프로필을 만들고 만들어진 식별자를 돌려준다. 함께 받은 체중은 지금 시각의 체중 기록으로 남긴다. 1:1 이므로 이미 존재하면 409.")
                        .requestFields(
                                fieldWithPath("nickname").type(STRING).description("닉네임. 필수(공백 불가)"),
                                fieldWithPath("profileImageUrl").type(STRING).description("프로필 사진 URL(소셜 계정 사진). 필수(공백 불가)"),
                                fieldWithPath("gender").type(STRING).description(GENDER_DESCRIPTION + ". 필수"),
                                fieldWithPath("birthDate").type(STRING).description("생년월일 (yyyy-MM-dd). 필수"),
                                fieldWithPath("height").type(NUMBER).description("키(cm). 필수"),
                                fieldWithPath("weight").type(NUMBER).description("체중(kg). 필수, 0 초과"),
                                fieldWithPath("workoutGoal").type(STRING).description(WORKOUT_GOAL_DESCRIPTION + ". 필수"),
                                fieldWithPath("level").type(STRING).description(LEVEL_DESCRIPTION + ". 필수"))
                        .responseFields(fieldWithPath("profileId").type(STRING).description("만들어진 프로필 ID"))
                        .build()));
    }

    @Test
    void 프로필_수정() throws Exception {
        mockMvc.perform(put("/api/v1/users/me/profile")
                        .header(HttpHeaders.AUTHORIZATION, bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nickname": "인화",
                                  "profileImageUrl": "https://example.com/profile/inhwa.jpg",
                                  "gender": "MALE",
                                  "birthDate": "1998-03-15",
                                  "height": 176.0,
                                  "workoutGoal": "STRENGTH",
                                  "level": "ADVANCED"
                                }"""))
                .andExpect(status().isNoContent())
                .andDo(document("user-profile-update", ResourceSnippetParameters.builder()
                        .tag(TAG)
                        .summary("프로필 수정")
                        .description("프로필 전체를 교체한다. 체중은 받지 않는다(체중 기록 API 로 남긴다). 본문 없이 204 로 답한다.")
                        .requestFields(
                                fieldWithPath("nickname").type(STRING).description("닉네임. 필수(공백 불가)"),
                                fieldWithPath("profileImageUrl").type(STRING).description("프로필 사진 URL(소셜 계정 사진). 필수(공백 불가)"),
                                fieldWithPath("gender").type(STRING).description(GENDER_DESCRIPTION + ". 필수"),
                                fieldWithPath("birthDate").type(STRING).description("생년월일 (yyyy-MM-dd). 필수"),
                                fieldWithPath("height").type(NUMBER).description("키(cm). 필수"),
                                fieldWithPath("workoutGoal").type(STRING).description(WORKOUT_GOAL_DESCRIPTION + ". 필수"),
                                fieldWithPath("level").type(STRING).description(LEVEL_DESCRIPTION + ". 필수"))
                        .build()));
    }

    @Test
    void 체중_기록_생성() throws Exception {
        given(bodyWeightHistoryService.createBodyWeightHistory(eq(LOGIN_USER_ID), any())).willReturn(BODY_WEIGHT_HISTORY_ID);

        mockMvc.perform(post("/api/v1/body-weight-logs")
                        .header(HttpHeaders.AUTHORIZATION, bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "weight": 72.3,
                                  "measuredAt": "2026-09-27T07:30:00Z"
                                }"""))
                .andExpect(status().isCreated())
                .andDo(document("user-body-weight-create", ResourceSnippetParameters.builder()
                        .tag(TAG)
                        .summary("체중 기록 생성")
                        .description("체중 측정값을 기록하고 만들어진 식별자를 돌려준다.")
                        .requestFields(
                                fieldWithPath("weight").type(NUMBER).description("체중(kg). 필수, 0 초과"),
                                fieldWithPath("measuredAt").type(STRING).description("측정 시각 (ISO-8601). 필수"))
                        .responseFields(fieldWithPath("bodyWeightHistoryId").type(STRING).description("만들어진 체중 기록 ID"))
                        .build()));
    }

    @Test
    void 체중_기록_목록_조회() throws Exception {
        given(bodyWeightHistoryService.getBodyWeightHistories(LOGIN_USER_ID))
                .willReturn(List.of(new BodyWeightHistoryResponse(
                        BODY_WEIGHT_HISTORY_ID, new BigDecimal("72.3"), Instant.parse("2026-09-27T07:30:00Z"))));

        mockMvc.perform(get("/api/v1/body-weight-logs")
                        .header(HttpHeaders.AUTHORIZATION, bearer()))
                .andExpect(status().isOk())
                .andDo(document("user-body-weight-list", ResourceSnippetParameters.builder()
                        .tag(TAG)
                        .summary("체중 기록 목록")
                        .description("본인 체중 기록 전건을 측정일 최신순으로 조회한다.")
                        .responseFields(
                                fieldWithPath("items").type(ARRAY).description("체중 기록 목록"),
                                fieldWithPath("items[].id").type(STRING).description("체중 기록 ID"),
                                fieldWithPath("items[].weight").type(NUMBER).description("체중(kg)"),
                                fieldWithPath("items[].measuredAt").type(STRING).description("측정 시각"))
                        .build()));
    }

    @Test
    void 체중_기록_삭제() throws Exception {
        mockMvc.perform(delete("/api/v1/body-weight-logs/{bodyWeightHistoryId}", BODY_WEIGHT_HISTORY_ID)
                        .header(HttpHeaders.AUTHORIZATION, bearer()))
                .andExpect(status().isNoContent())
                .andDo(document("user-body-weight-delete", ResourceSnippetParameters.builder()
                        .tag(TAG)
                        .summary("체중 기록 삭제")
                        .description("체중 기록 1건을 삭제한다. 본인 소유만. 본문 없이 204 로 답한다.")
                        .pathParameters(parameterWithName("bodyWeightHistoryId").description("체중 기록 ID"))
                        .build()));
    }

    @Test
    void 즐겨찾기한_종목_조회() throws Exception {
        given(userFavoriteExerciseService.getFavoriteExercises(LOGIN_USER_ID))
                .willReturn(List.of(new FavoriteExerciseResponse(
                        BENCH_PRESS_ID, "벤치 프레스", Instant.parse("2026-09-27T09:00:00Z"))));

        mockMvc.perform(get("/api/v1/users/me/favorite-exercises")
                        .header(HttpHeaders.AUTHORIZATION, bearer()))
                .andExpect(status().isOk())
                .andDo(document("user-favorite-exercise-list", ResourceSnippetParameters.builder()
                        .tag(TAG)
                        .summary("즐겨찾기한 종목 조회")
                        .description("즐겨찾기한 종목을 최근 추가한 순으로 반환한다.")
                        .responseFields(
                                fieldWithPath("items").type(ARRAY).description("즐겨찾기한 종목 목록"),
                                fieldWithPath("items[].exerciseId").type(STRING).description("종목 ID"),
                                fieldWithPath("items[].name").type(STRING).description("종목 이름"),
                                fieldWithPath("items[].favoritedAt").type(STRING).description("즐겨찾기한 시각"))
                        .build()));
    }

    @Test
    void 종목_즐겨찾기() throws Exception {
        mockMvc.perform(put("/api/v1/users/me/favorite-exercises/{exerciseId}", BENCH_PRESS_ID)
                        .header(HttpHeaders.AUTHORIZATION, bearer()))
                .andExpect(status().isNoContent())
                .andDo(document("user-favorite-exercise-add", ResourceSnippetParameters.builder()
                        .tag(TAG)
                        .summary("종목 즐겨찾기")
                        .description("종목을 즐겨찾기에 추가한다. 이미 있으면 그대로 둔다. 없는 종목이면 404. 본문 없이 204 로 답한다.")
                        .pathParameters(parameterWithName("exerciseId").description("종목 ID"))
                        .build()));
    }

    @Test
    void 종목_즐겨찾기_해제() throws Exception {
        mockMvc.perform(delete("/api/v1/users/me/favorite-exercises/{exerciseId}", BENCH_PRESS_ID)
                        .header(HttpHeaders.AUTHORIZATION, bearer()))
                .andExpect(status().isNoContent())
                .andDo(document("user-favorite-exercise-remove", ResourceSnippetParameters.builder()
                        .tag(TAG)
                        .summary("종목 즐겨찾기 해제")
                        .description("종목을 즐겨찾기에서 뺀다. 즐겨찾기에 없으면 그대로 둔다. 없는 종목이면 404. 본문 없이 204 로 답한다.")
                        .pathParameters(parameterWithName("exerciseId").description("종목 ID"))
                        .build()));
    }

    @Test
    void 기피_근육_조회() throws Exception {
        given(userAvoidedMuscleService.getAvoidedMuscles(LOGIN_USER_ID))
                .willReturn(List.of(new AvoidedMuscleResponse(CHEST_ID, "대흉근")));

        mockMvc.perform(get("/api/v1/users/me/avoided-muscles")
                        .header(HttpHeaders.AUTHORIZATION, bearer()))
                .andExpect(status().isOk())
                .andDo(document("user-avoided-muscle-list", ResourceSnippetParameters.builder()
                        .tag(TAG)
                        .summary("기피 근육 조회")
                        .description("사용자가 설정한 기피 근육 목록을 반환한다.")
                        .responseFields(
                                fieldWithPath("items").type(ARRAY).description("기피 근육 목록"),
                                fieldWithPath("items[].muscleId").type(STRING).description("근육 ID"),
                                fieldWithPath("items[].name").type(STRING).description("근육 이름"))
                        .build()));
    }

    @Test
    void 기피_근육_설정() throws Exception {
        mockMvc.perform(put("/api/v1/users/me/avoided-muscles")
                        .header(HttpHeaders.AUTHORIZATION, bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "muscleIds": ["%s"]
                                }""".formatted(CHEST_ID)))
                .andExpect(status().isNoContent())
                .andDo(document("user-avoided-muscle-update", ResourceSnippetParameters.builder()
                        .tag(TAG)
                        .summary("기피 근육 설정")
                        .description("기피 근육 집합을 전체 교체한다(빈 배열=전체 해제). 같은 근육을 여러 번 보내도 한 번만 설정된다. 없는 근육이 섞이면 404. 본문 없이 204 로 답한다.")
                        .requestFields(fieldWithPath("muscleIds").type(ARRAY).description("기피 근육 ID 목록. 필수(빈 배열 허용)"))
                        .build()));
    }

    @Test
    void 내_설정_조회() throws Exception {
        given(userSettingService.getSetting(LOGIN_USER_ID))
                .willReturn(new UserSettingResponse(true, true, true, true, 90, false));

        mockMvc.perform(get("/api/v1/users/me/settings")
                        .header(HttpHeaders.AUTHORIZATION, bearer()))
                .andExpect(status().isOk())
                .andDo(document("user-setting-get", ResourceSnippetParameters.builder()
                        .tag(TAG)
                        .summary("내 설정 조회")
                        .description("알림 켜기·끄기, 기본 휴식 시간(초), 운동 기록 자동 공유 설정을 반환한다. 한 번도 저장하지 않았으면 기본값(알림 모두 켬, 휴식 90초, 자동 공유 끔)을 준다.")
                        .responseFields(
                                fieldWithPath("restEndNotificationEnabled").type(BOOLEAN).description("휴식 종료 알림 켜짐 여부"),
                                fieldWithPath("likeNotificationEnabled").type(BOOLEAN).description("피드 좋아요·댓글 좋아요 푸시 알림 켜짐 여부"),
                                fieldWithPath("commentNotificationEnabled").type(BOOLEAN).description("댓글 푸시 알림 켜짐 여부"),
                                fieldWithPath("followNotificationEnabled").type(BOOLEAN).description("팔로우 푸시 알림 켜짐 여부"),
                                fieldWithPath("defaultRest").type(NUMBER).description("기본 휴식 시간(초)"),
                                fieldWithPath("workoutAutoShareEnabled").type(BOOLEAN).description("운동 기록 자동 공유 여부"))
                        .build()));
    }

    @Test
    void 내_설정_수정() throws Exception {
        mockMvc.perform(put("/api/v1/users/me/settings")
                        .header(HttpHeaders.AUTHORIZATION, bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "restEndNotificationEnabled": true,
                                  "likeNotificationEnabled": false,
                                  "commentNotificationEnabled": true,
                                  "followNotificationEnabled": true,
                                  "defaultRest": 120,
                                  "workoutAutoShareEnabled": true
                                }"""))
                .andExpect(status().isNoContent())
                .andDo(document("user-setting-update", ResourceSnippetParameters.builder()
                        .tag(TAG)
                        .summary("내 설정 수정")
                        .description("설정 전체를 교체한다. likeNotificationEnabled 는 피드 좋아요·댓글 좋아요 푸시 알림을 함께 켜고 끈다. 기본 휴식 시간은 0~600초. 본문 없이 204 로 답한다.")
                        .requestFields(
                                fieldWithPath("restEndNotificationEnabled").type(BOOLEAN).description("휴식 종료 알림 켜짐 여부. 필수"),
                                fieldWithPath("likeNotificationEnabled").type(BOOLEAN).description("피드 좋아요·댓글 좋아요 푸시 알림 켜짐 여부. 필수"),
                                fieldWithPath("commentNotificationEnabled").type(BOOLEAN).description("댓글 푸시 알림 켜짐 여부. 필수"),
                                fieldWithPath("followNotificationEnabled").type(BOOLEAN).description("팔로우 푸시 알림 켜짐 여부. 필수"),
                                fieldWithPath("defaultRest").type(NUMBER).description("기본 휴식 시간(초). 필수, 0~600"),
                                fieldWithPath("workoutAutoShareEnabled").type(BOOLEAN).description("운동 기록 자동 공유 여부. 필수"))
                        .build()));
    }
}
