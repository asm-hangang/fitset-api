package com.fitset.admin.exercise.controller;

import static com.epages.restdocs.apispec.ResourceDocumentation.parameterWithName;
import static org.mockito.BDDMockito.given;
import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.get;
import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.multipart;
import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.put;
import static org.springframework.restdocs.payload.JsonFieldType.ARRAY;
import static org.springframework.restdocs.payload.JsonFieldType.NUMBER;
import static org.springframework.restdocs.payload.JsonFieldType.OBJECT;
import static org.springframework.restdocs.payload.JsonFieldType.STRING;
import static org.springframework.restdocs.payload.PayloadDocumentation.fieldWithPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.epages.restdocs.apispec.ResourceSnippetParameters;
import com.fitset.admin.exercise.dto.EquipmentListResponse;
import com.fitset.admin.exercise.dto.ExerciseDetailResponse;
import com.fitset.admin.exercise.dto.ExerciseListResponse;
import com.fitset.admin.exercise.dto.MuscleListResponse;
import com.fitset.core.exercise.domain.Difficulty;
import com.fitset.core.exercise.domain.ExerciseType;
import com.fitset.global.support.ApiDocumentTestSupport;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;

@DisplayName("관리자 종목 API 문서")
class AdminExerciseApiDocumentTest extends ApiDocumentTestSupport {

    private static final String TAG = "관리자 종목 라이브러리";
    private static final String MEDIA_BASE_URL = "https://media.fitset.kro.kr";
    private static final String THUMBNAIL_DESCRIPTION =
            "multipart/form-data 의 `file` 파트로 이미지(webp·png·jpeg, 최대 5MB)를 보낸다. "
                    + "새 키로 저장하고 이전 파일은 지우므로 목록을 다시 조회하면 바뀐 thumbnailUrl 이 온다. "
                    + "다른 형식이면 400 INVALID_REQUEST, 크기를 넘으면 413.";
    private static final UUID BENCH_PRESS_ID = UUID.fromString("0199a1b2-0000-7000-8000-000000000201");
    private static final UUID CHEST_ID = UUID.fromString("0199a1b2-0000-7000-8000-000000000501");
    private static final UUID TRICEPS_ID = UUID.fromString("0199a1b2-0000-7000-8000-000000000502");
    private static final UUID BARBELL_ID = UUID.fromString("0199a1b2-0000-7000-8000-000000000601");

    private static final MockMultipartFile THUMBNAIL =
            new MockMultipartFile("file", "thumbnail.webp", "image/webp", new byte[] {1, 2, 3});

    @Test
    @DisplayName("관리자 장비 목록 조회")
    void getEquipments() throws Exception {
        given(adminExerciseService.getEquipments())
                .willReturn(new EquipmentListResponse(List.of(new EquipmentListResponse.EquipmentResponse(
                        BARBELL_ID, "바벨", "긴 봉 양 끝에 원판을 끼워 쓰는 기구.", MEDIA_BASE_URL + "/equipments/barbell.webp"))));

        mockMvc.perform(get("/api/v1/admin/equipments").header(HttpHeaders.AUTHORIZATION, adminBearer()))
                .andExpect(status().isOk())
                .andDo(document(
                        "admin-equipment-list",
                        ResourceSnippetParameters.builder()
                                .tag(TAG)
                                .summary("장비 목록 조회")
                                .description("앱이 받는 장비 목록과 같은 값.")
                                .responseFields(
                                        fieldWithPath("items").type(ARRAY).description("장비 목록"),
                                        fieldWithPath("items[].id").type(STRING).description("장비 ID"),
                                        fieldWithPath("items[].name")
                                                .type(STRING)
                                                .description("장비 이름"),
                                        fieldWithPath("items[].description")
                                                .type(STRING)
                                                .description("장비 설명"),
                                        fieldWithPath("items[].thumbnailUrl")
                                                .type(STRING)
                                                .description("썸네일 이미지 URL"))
                                .build()));
    }

    @Test
    @DisplayName("관리자 장비 수정")
    void updateEquipment() throws Exception {
        mockMvc.perform(
                        put("/api/v1/admin/equipments/{equipmentId}", BARBELL_ID)
                                .header(HttpHeaders.AUTHORIZATION, adminBearer())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                {
                                  "name": "바벨",
                                  "description": "긴 봉 양 끝에 원판을 끼워 쓰는 기구. 양손으로 잡아 고중량을 다루기 좋다."
                                }"""))
                .andExpect(status().isNoContent())
                .andDo(document(
                        "admin-equipment-update",
                        ResourceSnippetParameters.builder()
                                .tag(TAG)
                                .summary("장비 수정")
                                .description("이름·설명을 통째로 바꾼다. 없는 장비면 404 EQUIPMENT_NOT_FOUND.")
                                .pathParameters(parameterWithName("equipmentId").description("장비 ID"))
                                .requestFields(
                                        fieldWithPath("name").type(STRING).description("장비 이름. 필수, 최대 255자"),
                                        fieldWithPath("description")
                                                .type(STRING)
                                                .description("장비 설명. 필수, 최대 255자"))
                                .build()));
    }

    @Test
    @DisplayName("관리자 장비 썸네일 교체")
    void updateEquipmentThumbnail() throws Exception {
        mockMvc.perform(multipart("/api/v1/admin/equipments/{equipmentId}/thumbnail", BARBELL_ID)
                        .file(THUMBNAIL)
                        .with(request -> {
                            request.setMethod("PUT");
                            return request;
                        })
                        .header(HttpHeaders.AUTHORIZATION, adminBearer()))
                .andExpect(status().isNoContent())
                .andDo(document(
                        "admin-equipment-thumbnail-update",
                        ResourceSnippetParameters.builder()
                                .tag(TAG)
                                .summary("장비 썸네일 교체")
                                .description(THUMBNAIL_DESCRIPTION + " 없는 장비면 404 EQUIPMENT_NOT_FOUND.")
                                .pathParameters(parameterWithName("equipmentId").description("장비 ID"))
                                .build()));
    }

    @Test
    @DisplayName("관리자 근육 목록 조회")
    void getMuscles() throws Exception {
        given(adminExerciseService.getMuscles())
                .willReturn(new MuscleListResponse(List.of(new MuscleListResponse.MuscleResponse(
                        CHEST_ID, "가슴", "가슴 앞면을 덮는 대흉근.", 48, MEDIA_BASE_URL + "/muscles/chest.webp"))));

        mockMvc.perform(get("/api/v1/admin/muscles").header(HttpHeaders.AUTHORIZATION, adminBearer()))
                .andExpect(status().isOk())
                .andDo(document(
                        "admin-muscle-list",
                        ResourceSnippetParameters.builder()
                                .tag(TAG)
                                .summary("근육 목록 조회")
                                .description("앱이 받는 근육 목록에 회복 반감기를 더한 값.")
                                .responseFields(
                                        fieldWithPath("items").type(ARRAY).description("근육 목록"),
                                        fieldWithPath("items[].id").type(STRING).description("근육 ID"),
                                        fieldWithPath("items[].name")
                                                .type(STRING)
                                                .description("근육 이름"),
                                        fieldWithPath("items[].description")
                                                .type(STRING)
                                                .description("근육 설명"),
                                        fieldWithPath("items[].recoveryHalfLifeHours")
                                                .type(NUMBER)
                                                .description("회복 반감기(시간). 부위별 회복도 계산에 쓴다"),
                                        fieldWithPath("items[].thumbnailUrl")
                                                .type(STRING)
                                                .description("썸네일 이미지 URL"))
                                .build()));
    }

    @Test
    @DisplayName("관리자 근육 수정")
    void updateMuscle() throws Exception {
        mockMvc.perform(
                        put("/api/v1/admin/muscles/{muscleId}", CHEST_ID)
                                .header(HttpHeaders.AUTHORIZATION, adminBearer())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                {
                                  "name": "가슴",
                                  "description": "가슴 앞면을 덮는 대흉근.",
                                  "recoveryHalfLifeHours": 48
                                }"""))
                .andExpect(status().isNoContent())
                .andDo(document(
                        "admin-muscle-update",
                        ResourceSnippetParameters.builder()
                                .tag(TAG)
                                .summary("근육 수정")
                                .description(
                                        "이름·설명·회복 반감기를 통째로 바꾼다. 반감기를 바꾸면 이후 회복도 계산부터 반영된다. 없는 근육이면 404 MUSCLE_NOT_FOUND.")
                                .pathParameters(parameterWithName("muscleId").description("근육 ID"))
                                .requestFields(
                                        fieldWithPath("name").type(STRING).description("근육 이름. 필수, 최대 255자"),
                                        fieldWithPath("description")
                                                .type(STRING)
                                                .description("근육 설명. 필수, 최대 255자"),
                                        fieldWithPath("recoveryHalfLifeHours")
                                                .type(NUMBER)
                                                .description("회복 반감기(시간). 필수, 1 이상"))
                                .build()));
    }

    @Test
    @DisplayName("관리자 근육 썸네일 교체")
    void updateMuscleThumbnail() throws Exception {
        mockMvc.perform(multipart("/api/v1/admin/muscles/{muscleId}/thumbnail", CHEST_ID)
                        .file(THUMBNAIL)
                        .with(request -> {
                            request.setMethod("PUT");
                            return request;
                        })
                        .header(HttpHeaders.AUTHORIZATION, adminBearer()))
                .andExpect(status().isNoContent())
                .andDo(document(
                        "admin-muscle-thumbnail-update",
                        ResourceSnippetParameters.builder()
                                .tag(TAG)
                                .summary("근육 썸네일 교체")
                                .description(THUMBNAIL_DESCRIPTION + " 없는 근육이면 404 MUSCLE_NOT_FOUND.")
                                .pathParameters(parameterWithName("muscleId").description("근육 ID"))
                                .build()));
    }

    @Test
    @DisplayName("관리자 종목 목록 조회")
    void getExercises() throws Exception {
        given(adminExerciseService.getExercises())
                .willReturn(new ExerciseListResponse(List.of(new ExerciseListResponse.ExerciseResponse(
                        BENCH_PRESS_ID,
                        "벤치 프레스",
                        Difficulty.INTERMEDIATE,
                        ExerciseType.WEIGHT_AND_REPS,
                        List.of(new ExerciseListResponse.MuscleResponse(CHEST_ID, "가슴")),
                        List.of(new ExerciseListResponse.MuscleResponse(TRICEPS_ID, "삼두")),
                        new ExerciseListResponse.EquipmentResponse(
                                BARBELL_ID, "바벨", MEDIA_BASE_URL + "/equipments/barbell.webp"),
                        MEDIA_BASE_URL + "/thumbnails/bench-press.webp",
                        MEDIA_BASE_URL + "/videos/bench-press.mp4"))));

        mockMvc.perform(get("/api/v1/admin/exercises").header(HttpHeaders.AUTHORIZATION, adminBearer()))
                .andExpect(status().isOk())
                .andDo(document(
                        "admin-exercise-list",
                        ResourceSnippetParameters.builder()
                                .tag(TAG)
                                .summary("종목 목록 조회")
                                .description("앱이 받는 종목 목록과 같은 값. 동작 설명은 상세 조회에서 받는다.")
                                .responseFields(
                                        fieldWithPath("items").type(ARRAY).description("종목 목록"),
                                        fieldWithPath("items[].id").type(STRING).description("종목 ID"),
                                        fieldWithPath("items[].name")
                                                .type(STRING)
                                                .description("종목 이름"),
                                        fieldWithPath("items[].difficulty")
                                                .type(STRING)
                                                .description("난이도(BEGINNER·INTERMEDIATE·ADVANCED)"),
                                        fieldWithPath("items[].exerciseType")
                                                .type(STRING)
                                                .description("기록 방식(WEIGHT_AND_REPS·REPS_ONLY·DURATION)"),
                                        fieldWithPath("items[].primaryMuscles")
                                                .type(ARRAY)
                                                .description("주동근 목록"),
                                        fieldWithPath("items[].primaryMuscles[].id")
                                                .type(STRING)
                                                .description("근육 ID"),
                                        fieldWithPath("items[].primaryMuscles[].name")
                                                .type(STRING)
                                                .description("근육 이름"),
                                        fieldWithPath("items[].secondaryMuscles")
                                                .type(ARRAY)
                                                .description("협력근 목록"),
                                        fieldWithPath("items[].secondaryMuscles[].id")
                                                .type(STRING)
                                                .description("근육 ID"),
                                        fieldWithPath("items[].secondaryMuscles[].name")
                                                .type(STRING)
                                                .description("근육 이름"),
                                        fieldWithPath("items[].equipment")
                                                .type(OBJECT)
                                                .description("장비"),
                                        fieldWithPath("items[].equipment.id")
                                                .type(STRING)
                                                .description("장비 ID"),
                                        fieldWithPath("items[].equipment.name")
                                                .type(STRING)
                                                .description("장비 이름"),
                                        fieldWithPath("items[].equipment.thumbnailUrl")
                                                .type(STRING)
                                                .description("장비 썸네일 URL"),
                                        fieldWithPath("items[].thumbnailUrl")
                                                .type(STRING)
                                                .description("썸네일 이미지 URL"),
                                        fieldWithPath("items[].videoUrl")
                                                .type(STRING)
                                                .description("동작 영상 URL"))
                                .build()));
    }

    @Test
    @DisplayName("관리자 종목 상세 조회")
    void getExercise() throws Exception {
        given(adminExerciseService.getExercise(BENCH_PRESS_ID))
                .willReturn(new ExerciseDetailResponse(
                        BENCH_PRESS_ID,
                        "벤치 프레스",
                        Difficulty.INTERMEDIATE,
                        ExerciseType.WEIGHT_AND_REPS,
                        List.of(new ExerciseDetailResponse.MuscleResponse(CHEST_ID, "가슴")),
                        List.of(new ExerciseDetailResponse.MuscleResponse(TRICEPS_ID, "삼두")),
                        new ExerciseDetailResponse.EquipmentResponse(
                                BARBELL_ID, "바벨", MEDIA_BASE_URL + "/equipments/barbell.webp"),
                        List.of(
                                new ExerciseDetailResponse.InstructionResponse(1, "벤치에 누워 바를 어깨너비보다 약간 넓게 잡는다."),
                                new ExerciseDetailResponse.InstructionResponse(2, "바를 가슴 중앙까지 내렸다가 밀어 올린다.")),
                        MEDIA_BASE_URL + "/thumbnails/bench-press.webp",
                        MEDIA_BASE_URL + "/videos/bench-press.mp4"));

        mockMvc.perform(get("/api/v1/admin/exercises/{exerciseId}", BENCH_PRESS_ID)
                        .header(HttpHeaders.AUTHORIZATION, adminBearer()))
                .andExpect(status().isOk())
                .andDo(document(
                        "admin-exercise-get",
                        ResourceSnippetParameters.builder()
                                .tag(TAG)
                                .summary("종목 상세 조회")
                                .description("앱이 받는 종목 상세와 같은 값. 수정 화면의 초기값으로 쓴다. 없는 종목이면 404 EXERCISE_NOT_FOUND.")
                                .pathParameters(parameterWithName("exerciseId").description("종목 ID"))
                                .responseFields(
                                        fieldWithPath("id").type(STRING).description("종목 ID"),
                                        fieldWithPath("name").type(STRING).description("종목 이름"),
                                        fieldWithPath("difficulty").type(STRING).description("난이도"),
                                        fieldWithPath("exerciseType")
                                                .type(STRING)
                                                .description("기록 방식"),
                                        fieldWithPath("primaryMuscles")
                                                .type(ARRAY)
                                                .description("주동근 목록"),
                                        fieldWithPath("primaryMuscles[].id")
                                                .type(STRING)
                                                .description("근육 ID"),
                                        fieldWithPath("primaryMuscles[].name")
                                                .type(STRING)
                                                .description("근육 이름"),
                                        fieldWithPath("secondaryMuscles")
                                                .type(ARRAY)
                                                .description("협력근 목록"),
                                        fieldWithPath("secondaryMuscles[].id")
                                                .type(STRING)
                                                .description("근육 ID"),
                                        fieldWithPath("secondaryMuscles[].name")
                                                .type(STRING)
                                                .description("근육 이름"),
                                        fieldWithPath("equipment").type(OBJECT).description("장비"),
                                        fieldWithPath("equipment.id")
                                                .type(STRING)
                                                .description("장비 ID"),
                                        fieldWithPath("equipment.name")
                                                .type(STRING)
                                                .description("장비 이름"),
                                        fieldWithPath("equipment.thumbnailUrl")
                                                .type(STRING)
                                                .description("장비 썸네일 URL"),
                                        fieldWithPath("instructions")
                                                .type(ARRAY)
                                                .description("동작 설명. stepOrder 오름차순"),
                                        fieldWithPath("instructions[].stepOrder")
                                                .type(NUMBER)
                                                .description("단계 번호"),
                                        fieldWithPath("instructions[].content")
                                                .type(STRING)
                                                .description("단계 설명"),
                                        fieldWithPath("thumbnailUrl")
                                                .type(STRING)
                                                .description("썸네일 이미지 URL"),
                                        fieldWithPath("videoUrl").type(STRING).description("동작 영상 URL"))
                                .build()));
    }

    @Test
    @DisplayName("관리자 종목 수정")
    void updateExercise() throws Exception {
        mockMvc.perform(put("/api/v1/admin/exercises/{exerciseId}", BENCH_PRESS_ID)
                        .header(HttpHeaders.AUTHORIZATION, adminBearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                                """
                                {
                                  "name": "벤치 프레스",
                                  "difficulty": "INTERMEDIATE",
                                  "equipmentId": "%s",
                                  "primaryMuscleIds": ["%s"],
                                  "secondaryMuscleIds": ["%s"],
                                  "instructions": [
                                    { "stepOrder": 1, "content": "벤치에 누워 바를 어깨너비보다 약간 넓게 잡는다." },
                                    { "stepOrder": 2, "content": "바를 가슴 중앙까지 내렸다가 밀어 올린다." }
                                  ]
                                }"""
                                        .formatted(BARBELL_ID, CHEST_ID, TRICEPS_ID)))
                .andExpect(status().isNoContent())
                .andDo(document(
                        "admin-exercise-update",
                        ResourceSnippetParameters.builder()
                                .tag(TAG)
                                .summary("종목 수정")
                                .description("이름·난이도·장비·주동근/협력근·동작 설명을 통째로 바꾼다. 기록 방식·썸네일·영상은 바꾸지 않는다. "
                                        + "없는 종목·장비·근육이면 각각 404 EXERCISE_NOT_FOUND·EQUIPMENT_NOT_FOUND·MUSCLE_NOT_FOUND, "
                                        + "주동근이 비거나 주동근과 협력근이 겹치면 400 INVALID_REQUEST.")
                                .pathParameters(parameterWithName("exerciseId").description("종목 ID"))
                                .requestFields(
                                        fieldWithPath("name").type(STRING).description("종목 이름. 필수, 최대 255자"),
                                        fieldWithPath("difficulty")
                                                .type(STRING)
                                                .description("난이도. 필수(BEGINNER·INTERMEDIATE·ADVANCED)"),
                                        fieldWithPath("equipmentId")
                                                .type(STRING)
                                                .description("장비 ID. 필수"),
                                        fieldWithPath("primaryMuscleIds")
                                                .type(ARRAY)
                                                .description("주동근 ID 목록. 필수, 1개 이상"),
                                        fieldWithPath("secondaryMuscleIds")
                                                .type(ARRAY)
                                                .description("협력근 ID 목록. 필수, 비어 있어도 된다"),
                                        fieldWithPath("instructions")
                                                .type(ARRAY)
                                                .description("동작 설명. 필수, 1개 이상"),
                                        fieldWithPath("instructions[].stepOrder")
                                                .type(NUMBER)
                                                .description("단계 번호. 필수"),
                                        fieldWithPath("instructions[].content")
                                                .type(STRING)
                                                .description("단계 설명. 필수"))
                                .build()));
    }

    @Test
    @DisplayName("관리자 종목 썸네일 교체")
    void updateExerciseThumbnail() throws Exception {
        mockMvc.perform(multipart("/api/v1/admin/exercises/{exerciseId}/thumbnail", BENCH_PRESS_ID)
                        .file(THUMBNAIL)
                        .with(request -> {
                            request.setMethod("PUT");
                            return request;
                        })
                        .header(HttpHeaders.AUTHORIZATION, adminBearer()))
                .andExpect(status().isNoContent())
                .andDo(document(
                        "admin-exercise-thumbnail-update",
                        ResourceSnippetParameters.builder()
                                .tag(TAG)
                                .summary("종목 썸네일 교체")
                                .description(THUMBNAIL_DESCRIPTION + " 없는 종목이면 404 EXERCISE_NOT_FOUND.")
                                .pathParameters(parameterWithName("exerciseId").description("종목 ID"))
                                .build()));
    }
}
