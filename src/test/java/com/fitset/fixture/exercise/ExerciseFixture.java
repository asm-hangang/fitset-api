package com.fitset.fixture.exercise;

import com.fitset.core.exercise.domain.Difficulty;
import com.fitset.core.exercise.domain.Exercise;
import com.fitset.core.exercise.domain.ExerciseMuscle;
import com.fitset.core.exercise.domain.ExerciseType;
import com.fitset.core.exercise.domain.Instruction;
import com.fitset.core.exercise.domain.MuscleRole;
import java.util.List;
import java.util.UUID;
import org.springframework.test.util.ReflectionTestUtils;

public final class ExerciseFixture {

    public static final String CDN_BASE_URL = "https://cdn.test";
    public static final String MEDIA_BUCKET = "media-test";

    public static final String BENCH_PRESS_NAME = "바벨 벤치프레스";
    public static final String BENCH_PRESS_THUMBNAIL_KEY = "thumbnails/barbell-bench-press.webp";
    public static final String BENCH_PRESS_VIDEO_KEY = "videos/barbell-bench-press.mp4";
    public static final String BENCH_PRESS_THUMBNAIL_URL = url(BENCH_PRESS_THUMBNAIL_KEY);
    public static final String BENCH_PRESS_VIDEO_URL = url(BENCH_PRESS_VIDEO_KEY);

    private ExerciseFixture() {}

    public static Exercise benchPressEntity(UUID equipmentId) {
        return new Exercise(
                BENCH_PRESS_NAME,
                BENCH_PRESS_THUMBNAIL_KEY,
                BENCH_PRESS_VIDEO_KEY,
                Difficulty.INTERMEDIATE,
                ExerciseType.WEIGHT_AND_REPS,
                equipmentId,
                instructions());
    }

    public static Exercise squatEntity(UUID equipmentId) {
        return new Exercise(
                "바벨 스쿼트",
                "thumbnails/barbell-squat.webp",
                "videos/barbell-squat.mp4",
                Difficulty.INTERMEDIATE,
                ExerciseType.WEIGHT_AND_REPS,
                equipmentId,
                List.of(new Instruction(1, "바를 어깨에 얹고 앉았다 일어선다.")));
    }

    public static Exercise pullUpEntity(UUID equipmentId) {
        return new Exercise(
                "턱걸이",
                "thumbnails/pull-up.webp",
                "videos/pull-up.mp4",
                Difficulty.INTERMEDIATE,
                ExerciseType.REPS_ONLY,
                equipmentId,
                List.of(new Instruction(1, "바에 매달려 턱이 바를 넘도록 당긴다.")));
    }

    public static Exercise plankEntity(UUID equipmentId) {
        return new Exercise(
                "플랭크",
                "thumbnails/plank.webp",
                "videos/plank.mp4",
                Difficulty.BEGINNER,
                ExerciseType.DURATION,
                equipmentId,
                List.of(new Instruction(1, "팔꿈치로 상체를 받치고 몸을 일직선으로 버틴다.")));
    }

    public static Exercise benchPressEntity(UUID id, UUID equipmentId) {
        return withId(benchPressEntity(equipmentId), id);
    }

    public static Exercise squatEntity(UUID id, UUID equipmentId) {
        return withId(squatEntity(equipmentId), id);
    }

    private static Exercise withId(Exercise entity, UUID id) {
        ReflectionTestUtils.setField(entity, "id", id);

        return entity;
    }

    public static String url(String key) {
        return CDN_BASE_URL + "/" + key;
    }

    /** 벤치프레스의 주동(가슴)·보조(삼두) 근육 매핑. */
    public static List<ExerciseMuscle> benchPressMuscles(UUID benchPressId, UUID chestId, UUID tricepsId) {
        return List.of(
                new ExerciseMuscle(benchPressId, chestId, MuscleRole.PRIMARY),
                new ExerciseMuscle(benchPressId, tricepsId, MuscleRole.SECONDARY));
    }

    public static List<Instruction> instructions() {
        return List.of(
                new Instruction(1, "벤치에 누워 바를 어깨너비보다 약간 넓게 잡는다."), new Instruction(2, "바를 가슴 중앙까지 내렸다가 밀어 올린다."));
    }
}
