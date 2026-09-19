package com.fitset.fixture.exercise;

import com.fitset.exercise.domain.Difficulty;
import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.domain.ExerciseMuscle;
import com.fitset.exercise.domain.ExerciseType;
import com.fitset.exercise.domain.Instruction;
import com.fitset.exercise.entity.ExerciseEntity;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

public final class ExerciseFixture {

    /** src/test/resources/application.yaml 의 fitset.media.base-url 과 같은 값이다. */
    public static final String CDN_BASE_URL = "https://cdn.test";

    public static final String BENCH_PRESS_NAME = "바벨 벤치프레스";
    public static final String BENCH_PRESS_THUMBNAIL_KEY = "thumbnails/barbell-bench-press.webp";
    public static final String BENCH_PRESS_VIDEO_KEY = "videos/barbell-bench-press.mp4";
    public static final String BENCH_PRESS_THUMBNAIL_URL = url(BENCH_PRESS_THUMBNAIL_KEY);
    public static final String BENCH_PRESS_VIDEO_URL = url(BENCH_PRESS_VIDEO_KEY);

    private ExerciseFixture() {}

    public static Exercise benchPress(UUID equipmentId) {
        return benchPress(UUID.randomUUID(), equipmentId, List.of());
    }

    public static Exercise benchPress(UUID id, UUID equipmentId, List<ExerciseMuscle> muscles) {
        return new Exercise(id, BENCH_PRESS_NAME, BENCH_PRESS_THUMBNAIL_URL, BENCH_PRESS_VIDEO_URL,
                Difficulty.INTERMEDIATE, ExerciseType.WEIGHT_AND_REPS, equipmentId, instructions(), muscles);
    }

    /** 호출부가 만든 종목 ID 로 실물을 맞춰 준다. 기록에 종목을 붙이는 자리가 이 형태를 쓴다. */
    public static List<Exercise> exercisesOf(Collection<UUID> exerciseIds) {
        return exerciseIds.stream().distinct()
                .map(id -> benchPress(id, UUID.randomUUID(), List.of()))
                .toList();
    }

    public static ExerciseEntity benchPressEntity(UUID equipmentId) {
        return new ExerciseEntity(BENCH_PRESS_NAME, BENCH_PRESS_THUMBNAIL_KEY, BENCH_PRESS_VIDEO_KEY,
                Difficulty.INTERMEDIATE, ExerciseType.WEIGHT_AND_REPS, equipmentId, instructions());
    }

    public static ExerciseEntity squatEntity(UUID equipmentId) {
        return new ExerciseEntity("바벨 스쿼트", "thumbnails/barbell-squat.webp", "videos/barbell-squat.mp4",
                Difficulty.INTERMEDIATE, ExerciseType.WEIGHT_AND_REPS, equipmentId,
                List.of(new Instruction(1, "바를 어깨에 얹고 앉았다 일어선다.")));
    }

    public static ExerciseEntity pullUpEntity(UUID equipmentId) {
        return new ExerciseEntity("턱걸이", "thumbnails/pull-up.webp", "videos/pull-up.mp4",
                Difficulty.INTERMEDIATE, ExerciseType.REPS_ONLY, equipmentId,
                List.of(new Instruction(1, "바에 매달려 턱이 바를 넘도록 당긴다.")));
    }

    public static ExerciseEntity plankEntity(UUID equipmentId) {
        return new ExerciseEntity("플랭크", "thumbnails/plank.webp", "videos/plank.mp4",
                Difficulty.BEGINNER, ExerciseType.DURATION, equipmentId,
                List.of(new Instruction(1, "팔꿈치로 상체를 받치고 몸을 일직선으로 버틴다.")));
    }

    public static String url(String key) {
        return CDN_BASE_URL + "/" + key;
    }

    public static List<Instruction> instructions() {
        return List.of(
                new Instruction(1, "벤치에 누워 바를 어깨너비보다 약간 넓게 잡는다."),
                new Instruction(2, "바를 가슴 중앙까지 내렸다가 밀어 올린다."));
    }
}
