package com.fitset.core.domain.routine;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.core.domain.RepositoryTestSupport;
import com.fitset.core.domain.fixture.routine.RoutineFixture;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;

class RoutineRepositoryTest extends RepositoryTestSupport {

    private final UUID me = UUID.randomUUID();

    @Nested
    class 지운_루틴은_조회와_목록에서_빠진다 {

        @Test
        void 지웠으면_id_로도_찾지_못한다() {
            UUID deleted = routineRepository.save(RoutineFixture.routine(me, "가슴 루틴")).getId();
            routineRepository.getByIdAndDeletedAtIsNull(deleted).delete();

            assertThat(routineRepository.findByIdAndDeletedAtIsNull(deleted)).isEmpty();
        }

        @Test
        void 내_루틴만_최근에_고친_순으로_준다() {
            UUID older = routineRepository.save(RoutineFixture.routine(me, "가슴 루틴")).getId();
            UUID deleted = routineRepository.save(RoutineFixture.routine(me, "등 루틴")).getId();
            UUID newer = routineRepository.save(RoutineFixture.routine(me, "하체 루틴")).getId();
            routineRepository.save(RoutineFixture.routine(UUID.randomUUID(), "남의 루틴"));
            routineRepository.getByIdAndDeletedAtIsNull(deleted).delete();

            assertThat(routineRepository.findAllByUserIdAndDeletedAtIsNullOrderByUpdatedAtDescIdDesc(me, PageRequest.of(0, 20)))
                    .extracting(Routine::getId)
                    .containsExactly(newer, older);
        }
    }

    @Nested
    class 동기화는_기준_시각보다_나중에_바뀐_내_루틴을_지운_것까지_오래된_순으로_준다 {

        @Test
        void 기준_시각에_바뀐_루틴은_빠지고_지운_루틴은_온다() {
            UUID boundary = routineRepository.save(RoutineFixture.routine(me, "가슴 루틴")).getId();
            em.flush();
            em.clear();
            Instant since = routineRepository.findById(boundary).orElseThrow().getUpdatedAt();
            UUID changed = routineRepository.save(RoutineFixture.routine(me, "등 루틴")).getId();
            UUID deleted = routineRepository.save(RoutineFixture.routine(me, "하체 루틴")).getId();
            routineRepository.save(RoutineFixture.routine(UUID.randomUUID(), "남의 루틴"));
            routineRepository.getByIdAndDeletedAtIsNull(deleted).delete();

            assertThat(routineRepository.findAllByUserIdAndUpdatedAtGreaterThanOrderByUpdatedAtAscIdAsc(
                    me, since, PageRequest.of(0, 20)))
                    .extracting(Routine::getId)
                    .containsExactly(changed, deleted);
        }
    }
}
