package com.fitset.core.user.controller;

import static com.epages.restdocs.apispec.ResourceDocumentation.parameterWithName;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.get;
import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.post;
import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.put;
import static org.springframework.restdocs.payload.JsonFieldType.BOOLEAN;
import static org.springframework.restdocs.payload.JsonFieldType.NUMBER;
import static org.springframework.restdocs.payload.JsonFieldType.STRING;
import static org.springframework.restdocs.payload.PayloadDocumentation.fieldWithPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.epages.restdocs.apispec.ResourceSnippetParameters;
import com.fitset.core.user.domain.Gender;
import com.fitset.core.user.domain.Level;
import com.fitset.core.user.domain.WorkoutGoal;
import com.fitset.core.user.dto.CreateUserProfileResponse;
import com.fitset.core.user.dto.NicknameAvailabilityResponse;
import com.fitset.core.user.dto.UserProfileResponse;
import com.fitset.global.support.ApiDocumentTestSupport;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

@DisplayName("프로필 API 문서")
class ProfileApiDocumentTest extends ApiDocumentTestSupport {

    private static final String TAG = "사용자";
    private static final UUID PROFILE_ID = UUID.fromString("0199a1b2-0000-7000-8000-000000000801");

    private static final String GENDER_DESCRIPTION = "성별 (MALE·FEMALE)";
    private static final String WORKOUT_GOAL_DESCRIPTION = "운동 목표 (HYPERTROPHY·STRENGTH·WEIGHT_LOSS·ENDURANCE)";
    private static final String LEVEL_DESCRIPTION = "운동 수준 (BEGINNER·INTERMEDIATE·ADVANCED)";
    private static final String NICKNAME_DESCRIPTION =
            "닉네임. 필수이며 공백만 입력할 수 없다. fitset·admin·공식·운영자 등 운영자 사칭 단어가 들어가면 400 NICKNAME_NOT_ALLOWED";

    @Test
    @DisplayName("내 프로필 조회")
    void getProfile() throws Exception {
        given(profileService.getProfile(LOGIN_USER_ID))
                .willReturn(new UserProfileResponse(
                        PROFILE_ID,
                        "인화",
                        "https://t1.kakaocdn.net/account_images/inhwa.jpg",
                        Gender.MALE,
                        LocalDate.parse("1998-03-15"),
                        new BigDecimal("175.5"),
                        WorkoutGoal.HYPERTROPHY,
                        Level.INTERMEDIATE));

        mockMvc.perform(get("/api/v1/users/me/profile").header(HttpHeaders.AUTHORIZATION, bearer()))
                .andExpect(status().isOk())
                .andDo(document(
                        "user-profile-get",
                        ResourceSnippetParameters.builder()
                                .tag(TAG)
                                .summary("내 프로필 조회")
                                .description("로그인 사용자의 프로필을 반환한다. 없으면 404(온보딩 미완료).")
                                .responseFields(
                                        fieldWithPath("id").type(STRING).description("프로필 ID"),
                                        fieldWithPath("nickname").type(STRING).description("닉네임"),
                                        fieldWithPath("profileImageUrl")
                                                .type(STRING)
                                                .description("프로필 사진 URL"),
                                        fieldWithPath("gender").type(STRING).description(GENDER_DESCRIPTION),
                                        fieldWithPath("birthDate").type(STRING).description("생년월일 (yyyy-MM-dd)"),
                                        fieldWithPath("height").type(NUMBER).description("키(cm)"),
                                        fieldWithPath("workoutGoal")
                                                .type(STRING)
                                                .description(WORKOUT_GOAL_DESCRIPTION),
                                        fieldWithPath("level").type(STRING).description(LEVEL_DESCRIPTION))
                                .build()));
    }

    @Test
    @DisplayName("닉네임 중복확인")
    void checkAndReserveNickname() throws Exception {
        given(profileRegistrationService.checkAndReserveNickname(LOGIN_USER_ID, "인화"))
                .willReturn(NicknameAvailabilityResponse.of(true));

        mockMvc.perform(get("/api/v1/users/nickname-availability")
                        .param("nickname", "인화")
                        .header(HttpHeaders.AUTHORIZATION, bearer()))
                .andExpect(status().isOk())
                .andDo(document(
                        "user-nickname-availability",
                        ResourceSnippetParameters.builder()
                                .tag(TAG)
                                .summary("닉네임 중복확인")
                                .description(
                                        "닉네임을 쓸 수 있는지 답한다. 다른 사용자가 프로필에 쓰고 있거나(대소문자 구분 없음) 다른 사용자가 중복확인으로 선점한 닉네임이면 false. "
                                                + "true 를 받으면 그 닉네임을 로그인 사용자 몫으로 10분 선점한다 — 그동안 다른 사용자에게는 false 이고, 본인은 프로필 생성·수정에 쓸 수 있다. "
                                                + "본인이 다시 확인하면 선점 시간이 10분으로 갱신된다. 다른 닉네임을 확인해도 기존 선점은 유지된다. 지금 내 닉네임은 항상 true. "
                                                + "닉네임이 비어 있거나 공백뿐이면 400 INVALID_REQUEST, 운영자 사칭 단어를 포함하면 400 NICKNAME_NOT_ALLOWED.")
                                .queryParameters(parameterWithName("nickname").description(NICKNAME_DESCRIPTION))
                                .responseFields(fieldWithPath("available")
                                        .type(BOOLEAN)
                                        .description("사용 가능 여부. true 면 10분 선점됨"))
                                .build()));
    }

    @Test
    @DisplayName("프로필 생성")
    void createProfile() throws Exception {
        given(profileRegistrationService.createProfile(eq(LOGIN_USER_ID), any()))
                .willReturn(new CreateUserProfileResponse(PROFILE_ID));

        mockMvc.perform(
                        post("/api/v1/users/me/profile")
                                .header(HttpHeaders.AUTHORIZATION, bearer())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                {
                                  "nickname": "인화",
                                  "profileImageUrl": "https://t1.kakaocdn.net/account_images/inhwa.jpg",
                                  "gender": "MALE",
                                  "birthDate": "1998-03-15",
                                  "height": 175.5,
                                  "weight": 72.3,
                                  "workoutGoal": "HYPERTROPHY",
                                  "level": "INTERMEDIATE"
                                }"""))
                .andExpect(status().isCreated())
                .andDo(document(
                        "user-profile-create",
                        ResourceSnippetParameters.builder()
                                .tag(TAG)
                                .summary("프로필 생성(온보딩)")
                                .description(
                                        "온보딩 시 프로필을 만들고 만들어진 식별자를 돌려준다. 함께 받은 체중은 지금 시각의 체중 기록으로 남긴다. 1:1 이므로 이미 존재하면 409 PROFILE_ALREADY_EXISTS, 다른 사용자가 쓰거나 중복확인으로 선점한 닉네임이면 409 NICKNAME_DUPLICATED. 성공하면 그 닉네임의 선점을 푼다.")
                                .requestFields(
                                        fieldWithPath("nickname").type(STRING).description(NICKNAME_DESCRIPTION),
                                        fieldWithPath("profileImageUrl")
                                                .type(STRING)
                                                .description(
                                                        "프로필 사진 URL. 필수, https 이고 500자 이하, 허용 호스트(placehold.co·k.kakaocdn.net·img1.kakaocdn.net·t1.kakaocdn.net)만"),
                                        fieldWithPath("gender").type(STRING).description(GENDER_DESCRIPTION + ". 필수"),
                                        fieldWithPath("birthDate")
                                                .type(STRING)
                                                .description(
                                                        "생년월일 (yyyy-MM-dd). 필수, 만 14세 이상(아니면 400 PROFILE_UNDER_AGE)·120세 이하"),
                                        fieldWithPath("height").type(NUMBER).description("키(cm). 필수, 100~250"),
                                        fieldWithPath("weight").type(NUMBER).description("체중(kg). 필수, 20~300"),
                                        fieldWithPath("workoutGoal")
                                                .type(STRING)
                                                .description(WORKOUT_GOAL_DESCRIPTION + ". 필수"),
                                        fieldWithPath("level").type(STRING).description(LEVEL_DESCRIPTION + ". 필수"))
                                .responseFields(
                                        fieldWithPath("profileId").type(STRING).description("만들어진 프로필 ID"))
                                .build()));
    }

    @Test
    @DisplayName("프로필 수정")
    void updateProfile() throws Exception {
        mockMvc.perform(
                        put("/api/v1/users/me/profile")
                                .header(HttpHeaders.AUTHORIZATION, bearer())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                {
                                  "nickname": "인화",
                                  "profileImageUrl": "https://t1.kakaocdn.net/account_images/inhwa.jpg",
                                  "gender": "MALE",
                                  "birthDate": "1998-03-15",
                                  "height": 176.0,
                                  "workoutGoal": "STRENGTH",
                                  "level": "ADVANCED"
                                }"""))
                .andExpect(status().isNoContent())
                .andDo(document(
                        "user-profile-update",
                        ResourceSnippetParameters.builder()
                                .tag(TAG)
                                .summary("프로필 수정")
                                .description(
                                        "프로필 전체를 교체한다. 체중은 받지 않는다(체중 기록 API 로 남긴다). 본문 없이 204 로 답한다. 다른 사용자가 쓰거나 중복확인으로 선점한 닉네임이면 409 NICKNAME_DUPLICATED(지금 내 닉네임은 그대로 둘 수 있다).")
                                .requestFields(
                                        fieldWithPath("nickname").type(STRING).description(NICKNAME_DESCRIPTION),
                                        fieldWithPath("profileImageUrl")
                                                .type(STRING)
                                                .description(
                                                        "프로필 사진 URL. 필수, https 이고 500자 이하, 허용 호스트(placehold.co·k.kakaocdn.net·img1.kakaocdn.net·t1.kakaocdn.net)만"),
                                        fieldWithPath("gender").type(STRING).description(GENDER_DESCRIPTION + ". 필수"),
                                        fieldWithPath("birthDate")
                                                .type(STRING)
                                                .description(
                                                        "생년월일 (yyyy-MM-dd). 필수, 만 14세 이상(아니면 400 PROFILE_UNDER_AGE)·120세 이하"),
                                        fieldWithPath("height").type(NUMBER).description("키(cm). 필수, 100~250"),
                                        fieldWithPath("workoutGoal")
                                                .type(STRING)
                                                .description(WORKOUT_GOAL_DESCRIPTION + ". 필수"),
                                        fieldWithPath("level").type(STRING).description(LEVEL_DESCRIPTION + ". 필수"))
                                .build()));
    }
}
