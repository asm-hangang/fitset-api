package com.fitset.core.training.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.core.support.RepositoryTestSupport;
import com.fitset.core.training.domain.Routine;
import com.fitset.fixture.training.RoutineFixture;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;

@DisplayName("루틴 리포지토리")
class RoutineRepositoryTest extends RepositoryTestSupport {

    private final UUID me = UUID.randomUUID();

    @Test
    @DisplayName("루틴 20건의 종목과 세트를 세 번의 쿼리로 읽는다")
    void batchesRoutinePage() {
        UUID exerciseId = saveBenchPress().getId();
        for (int i = 0; i < 20; i++) {
            Routine routine = RoutineFixture.routine(me, "루틴 " + i);
            routine.addExercise(exerciseId).addSet(BigDecimal.TEN, 10, 0);
            routineRepository.save(routine);
        }
        assertQueryCount(3, () -> assertThat(routineRepository
                        .findActivePage(me, PageRequest.of(0, 20))
                        .getContent())
                .hasSize(20)
                .allSatisfy(routine -> assertThat(routine.setCount()).isPositive()));
    }

    @Nested
    @DisplayName("지우지 않은 루틴을 조회할 때")
    class FindNotDeleted {

        @Test
        @DisplayName("지웠으면 id 로도 찾지 못한다")
        void excludesDeletedById() {
            UUID deleted =
                    routineRepository.save(RoutineFixture.routine(me, "가슴 루틴")).getId();
            routineRepository.findByIdAndDeletedAtIsNull(deleted).orElseThrow().deleteBy(me);

            assertThat(routineRepository.findByIdAndDeletedAtIsNull(deleted)).isEmpty();
        }

        @Test
        @DisplayName("내 루틴만 최근에 고친 순으로 준다")
        void returnsMineOrderByUpdatedDesc() {
            UUID older =
                    routineRepository.save(RoutineFixture.routine(me, "가슴 루틴")).getId();
            UUID deleted =
                    routineRepository.save(RoutineFixture.routine(me, "등 루틴")).getId();
            UUID newer =
                    routineRepository.save(RoutineFixture.routine(me, "하체 루틴")).getId();
            routineRepository.save(RoutineFixture.routine(UUID.randomUUID(), "남의 루틴"));
            routineRepository.findByIdAndDeletedAtIsNull(deleted).orElseThrow().deleteBy(me);

            assertThat(routineRepository.findActivePage(me, PageRequest.of(0, 20)))
                    .extracting(Routine::getId)
                    .containsExactly(newer, older);
        }
    }

    @Nested
    @DisplayName("기준 시각 이후 바뀐 루틴을 조회할 때")
    class FindUpdatedSince {

        @Test
        @DisplayName("기준 시각에 바뀐 루틴은 빠지고 지운 루틴은 오래된 순으로 온다")
        void excludesBoundaryAndIncludesDeleted() {
            UUID boundary =
                    routineRepository.save(RoutineFixture.routine(me, "가슴 루틴")).getId();
            em.flush();
            em.clear();
            Instant since = routineRepository.findById(boundary).orElseThrow().getUpdatedAt();
            UUID changed =
                    routineRepository.save(RoutineFixture.routine(me, "등 루틴")).getId();
            UUID deleted =
                    routineRepository.save(RoutineFixture.routine(me, "하체 루틴")).getId();
            routineRepository.save(RoutineFixture.routine(UUID.randomUUID(), "남의 루틴"));
            routineRepository.findByIdAndDeletedAtIsNull(deleted).orElseThrow().deleteBy(me);

            assertThat(routineRepository.findChangesSince(me, since, PageRequest.of(0, 20)))
                    .extracting(Routine::getId)
                    .containsExactly(changed, deleted);
        }
    }
}
