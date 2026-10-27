package com.fitset.api.exercise.controller;

import static com.epages.restdocs.apispec.ResourceDocumentation.parameterWithName;
import static org.mockito.BDDMockito.given;
import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.get;
import static org.springframework.restdocs.payload.JsonFieldType.ARRAY;
import static org.springframework.restdocs.payload.JsonFieldType.NUMBER;
import static org.springframework.restdocs.payload.JsonFieldType.OBJECT;
import static org.springframework.restdocs.payload.JsonFieldType.STRING;
import static org.springframework.restdocs.payload.PayloadDocumentation.fieldWithPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.epages.restdocs.apispec.ResourceSnippetParameters;
import com.fitset.api.ApiDocumentTestSupport;
import com.fitset.api.exercise.usecase.GetEquipmentsUseCase;
import com.fitset.api.exercise.usecase.GetExerciseUseCase;
import com.fitset.api.exercise.usecase.GetExercisesUseCase;
import com.fitset.api.exercise.usecase.GetMusclesUseCase;
import com.fitset.api.exercise.usecase.output.EquipmentOutput;
import com.fitset.api.exercise.usecase.output.EquipmentSummaryOutput;
import com.fitset.api.exercise.usecase.output.ExerciseOutput;
import com.fitset.api.exercise.usecase.output.InstructionOutput;
import com.fitset.api.exercise.usecase.output.MuscleOutput;
import com.fitset.api.exercise.usecase.output.MuscleSummaryOutput;
import com.fitset.core.domain.exercise.Difficulty;
import com.fitset.core.domain.exercise.ExerciseType;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ExerciseApiDocumentTest extends ApiDocumentTestSupport {

    private static final String TAG = "종목 라이브러리";
    private static final String MEDIA_BASE_URL = "https://media.fitset.kro.kr";
    private static final UUID BENCH_PRESS_ID = UUID.fromString("0199a1b2-0000-7000-8000-000000000201");
    private static final UUID CHEST_ID = UUID.fromString("0199a1b2-0000-7000-8000-000000000501");
    private static final UUID TRICEPS_ID = UUID.fromString("0199a1b2-0000-7000-8000-000000000502");
    private static final UUID BARBELL_ID = UUID.fromString("0199a1b2-0000-7000-8000-000000000601");

    private static final EquipmentSummaryOutput BARBELL =
            new EquipmentSummaryOutput(BARBELL_ID, "바벨", MEDIA_BASE_URL + "/equipments/barbell.png");

    @Test
    void 운동_종목_목록_조회() throws Exception {
        given(getExercisesUseCase.execute()).willReturn(new GetExercisesUseCase.Output(List.of(new ExerciseOutput(
                BENCH_PRESS_ID, "벤치 프레스", Difficulty.INTERMEDIATE, ExerciseType.WEIGHT_AND_REPS,
                List.of(new MuscleSummaryOutput(CHEST_ID, "가슴")),
                List.of(new MuscleSummaryOutput(TRICEPS_ID, "삼두")),
                BARBELL,
                MEDIA_BASE_URL + "/exercises/bench-press.png",
                MEDIA_BASE_URL + "/exercises/bench-press.mp4"))));

        mockMvc.perform(get("/api/v1/exercises"))
                .andExpect(status().isOk())
                .andDo(document("exercise-list", ResourceSnippetParameters.builder()
                        .tag(TAG)
                        .summary("운동 종목 목록 조회")
                        .description("운동 종목 라이브러리 전체 목록을 조회한다. 응답에 ETag 를 붙이고, If-None-Match 가 같으면 304 와 빈 본문으로 답한다.")
                        .responseFields(
                                fieldWithPath("items").type(ARRAY).description("운동 종목 목록"),
                                fieldWithPath("items[].id").type(STRING).description("운동 종목 ID"),
                                fieldWithPath("items[].name").type(STRING).description("종목 이름"),
                                fieldWithPath("items[].difficulty").type(STRING).description("난이도 (BEGINNER·INTERMEDIATE·ADVANCED)"),
                                fieldWithPath("items[].exerciseType").type(STRING).description("종목 기록 방식 (WEIGHT_AND_REPS·REPS_ONLY·DURATION)"),
                                fieldWithPath("items[].primaryMuscles").type(ARRAY).description("주 자극 근육"),
                                fieldWithPath("items[].primaryMuscles[].id").type(STRING).description("근육 ID"),
                                fieldWithPath("items[].primaryMuscles[].name").type(STRING).description("근육 이름"),
                                fieldWithPath("items[].secondaryMuscles").type(ARRAY).description("보조 자극 근육"),
                                fieldWithPath("items[].secondaryMuscles[].id").type(STRING).description("근육 ID"),
                                fieldWithPath("items[].secondaryMuscles[].name").type(STRING).description("근육 이름"),
                                fieldWithPath("items[].equipment").type(OBJECT).description("사용 장비"),
                                fieldWithPath("items[].equipment.id").type(STRING).description("장비 ID"),
                                fieldWithPath("items[].equipment.name").type(STRING).description("장비 이름"),
                                fieldWithPath("items[].equipment.thumbnailUrl").type(STRING).description("장비 썸네일 URL"),
                                fieldWithPath("items[].thumbnailUrl").type(STRING).description("종목 썸네일 URL"),
                                fieldWithPath("items[].videoUrl").type(STRING).description("종목 시연 영상 URL"))
                        .build()));
    }

    @Test
    void 운동_종목_상세_조회() throws Exception {
        given(getExerciseUseCase.execute(new GetExerciseUseCase.Input(BENCH_PRESS_ID))).willReturn(new GetExerciseUseCase.Output(
                BENCH_PRESS_ID, "벤치 프레스", Difficulty.INTERMEDIATE, ExerciseType.WEIGHT_AND_REPS,
                List.of(new MuscleSummaryOutput(CHEST_ID, "가슴")),
                List.of(new MuscleSummaryOutput(TRICEPS_ID, "삼두")),
                BARBELL,
                List.of(new InstructionOutput(1, "벤치에 누워 어깨너비보다 조금 넓게 바를 잡는다."),
                        new InstructionOutput(2, "바를 가슴 중앙까지 천천히 내린 뒤 밀어 올린다.")),
                MEDIA_BASE_URL + "/exercises/bench-press.png",
                MEDIA_BASE_URL + "/exercises/bench-press.mp4"));

        mockMvc.perform(get("/api/v1/exercises/{exerciseId}", BENCH_PRESS_ID))
                .andExpect(status().isOk())
                .andDo(document("exercise-detail", ResourceSnippetParameters.builder()
                        .tag(TAG)
                        .summary("운동 종목 상세 조회")
                        .description("운동 종목 ID로 단건 상세(근육·장비·수행 절차 포함)를 조회한다.")
                        .pathParameters(parameterWithName("exerciseId").description("운동 종목 ID"))
                        .responseFields(
                                fieldWithPath("id").type(STRING).description("운동 종목 ID"),
                                fieldWithPath("name").type(STRING).description("종목 이름"),
                                fieldWithPath("difficulty").type(STRING).description("난이도 (BEGINNER·INTERMEDIATE·ADVANCED)"),
                                fieldWithPath("exerciseType").type(STRING).description("종목 기록 방식 (WEIGHT_AND_REPS·REPS_ONLY·DURATION)"),
                                fieldWithPath("primaryMuscles").type(ARRAY).description("주 자극 근육"),
                                fieldWithPath("primaryMuscles[].id").type(STRING).description("근육 ID"),
                                fieldWithPath("primaryMuscles[].name").type(STRING).description("근육 이름"),
                                fieldWithPath("secondaryMuscles").type(ARRAY).description("보조 자극 근육"),
                                fieldWithPath("secondaryMuscles[].id").type(STRING).description("근육 ID"),
                                fieldWithPath("secondaryMuscles[].name").type(STRING).description("근육 이름"),
                                fieldWithPath("equipment").type(OBJECT).description("사용 장비"),
                                fieldWithPath("equipment.id").type(STRING).description("장비 ID"),
                                fieldWithPath("equipment.name").type(STRING).description("장비 이름"),
                                fieldWithPath("equipment.thumbnailUrl").type(STRING).description("장비 썸네일 URL"),
                                fieldWithPath("instructions").type(ARRAY).description("수행 절차(stepOrder 오름차순)"),
                                fieldWithPath("instructions[].stepOrder").type(NUMBER).description("절차 순서"),
                                fieldWithPath("instructions[].content").type(STRING).description("절차 내용"),
                                fieldWithPath("thumbnailUrl").type(STRING).description("종목 썸네일 URL"),
                                fieldWithPath("videoUrl").type(STRING).description("종목 시연 영상 URL"))
                        .build()));
    }

    @Test
    void 근육_그룹_목록_조회() throws Exception {
        given(getMusclesUseCase.execute()).willReturn(new GetMusclesUseCase.Output(List.of(new MuscleOutput(
                CHEST_ID, "가슴", "대흉근과 소흉근으로 이루어진 상체 앞쪽 근육", MEDIA_BASE_URL + "/muscles/chest.png"))));

        mockMvc.perform(get("/api/v1/muscles"))
                .andExpect(status().isOk())
                .andDo(document("exercise-muscle-list", ResourceSnippetParameters.builder()
                        .tag(TAG)
                        .summary("근육 그룹 목록 조회")
                        .description("근육 그룹 라이브러리 전체 목록을 조회한다. 응답에 ETag 를 붙이고, If-None-Match 가 같으면 304 와 빈 본문으로 답한다.")
                        .responseFields(
                                fieldWithPath("items").type(ARRAY).description("근육 그룹 목록"),
                                fieldWithPath("items[].id").type(STRING).description("근육 ID"),
                                fieldWithPath("items[].name").type(STRING).description("근육 이름"),
                                fieldWithPath("items[].description").type(STRING).description("근육 설명"),
                                fieldWithPath("items[].thumbnailUrl").type(STRING).description("근육 썸네일 URL"))
                        .build()));
    }

    @Test
    void 운동_장비_목록_조회() throws Exception {
        given(getEquipmentsUseCase.execute()).willReturn(new GetEquipmentsUseCase.Output(List.of(new EquipmentOutput(
                BARBELL_ID, "바벨", "양쪽에 원판을 끼워 쓰는 긴 봉", MEDIA_BASE_URL + "/equipments/barbell.png"))));

        mockMvc.perform(get("/api/v1/equipments"))
                .andExpect(status().isOk())
                .andDo(document("exercise-equipment-list", ResourceSnippetParameters.builder()
                        .tag(TAG)
                        .summary("운동 장비 목록 조회")
                        .description("운동 장비 라이브러리 전체 목록을 조회한다. 응답에 ETag 를 붙이고, If-None-Match 가 같으면 304 와 빈 본문으로 답한다.")
                        .responseFields(
                                fieldWithPath("items").type(ARRAY).description("운동 장비 목록"),
                                fieldWithPath("items[].id").type(STRING).description("장비 ID"),
                                fieldWithPath("items[].name").type(STRING).description("장비 이름"),
                                fieldWithPath("items[].description").type(STRING).description("장비 설명"),
                                fieldWithPath("items[].thumbnailUrl").type(STRING).description("장비 썸네일 URL"))
                        .build()));
    }
}
