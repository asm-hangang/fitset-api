package com.fitset.core.domain.routine;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.core.domain.RepositoryTestSupport;
import com.fitset.core.domain.fixture.routine.RoutinePersister;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;

class RoutineRepositoryTest extends RepositoryTestSupport {

    @Autowired
    RoutineRepository routineRepository;

    private final UUID me = UUID.randomUUID();

    @Nested
    class 지운_루틴은_조회와_목록에서_빠진다 {

        @Test
        void 지웠으면_id_로도_찾지_못한다() {
            UUID deleted = RoutinePersister.persistRoutine(em, me, "가슴 루틴").getId();
            RoutinePersister.deleteRoutine(em, deleted);

            assertThat(routineRepository.findByIdAndDeletedAtIsNull(deleted)).isEmpty();
        }

        @Test
        void 내_루틴만_최근에_고친_순으로_준다() {
            UUID older = RoutinePersister.persistRoutine(em, me, "가슴 루틴").getId();
            UUID deleted = RoutinePersister.persistRoutine(em, me, "등 루틴").getId();
            UUID newer = RoutinePersister.persistRoutine(em, me, "하체 루틴").getId();
            RoutinePersister.persistRoutine(em, UUID.randomUUID(), "남의 루틴");
            RoutinePersister.deleteRoutine(em, deleted);

            assertThat(routineRepository.findAllByUserIdAndDeletedAtIsNullOrderByUpdatedAtDescIdDesc(me, PageRequest.of(0, 20)))
                    .extracting(Routine::getId)
                    .containsExactly(newer, older);
        }
    }

    @Nested
    class 동기화는_기준_시각보다_나중에_바뀐_내_루틴을_지운_것까지_오래된_순으로_준다 {

        @Test
        void 기준_시각에_바뀐_루틴은_빠지고_지운_루틴은_온다() {
            Routine boundary = RoutinePersister.persistRoutine(em, me, "가슴 루틴");
            UUID changed = RoutinePersister.persistRoutine(em, me, "등 루틴").getId();
            UUID deleted = RoutinePersister.persistRoutine(em, me, "하체 루틴").getId();
            RoutinePersister.persistRoutine(em, UUID.randomUUID(), "남의 루틴");
            RoutinePersister.deleteRoutine(em, deleted);

            assertThat(routineRepository.findAllByUserIdAndUpdatedAtGreaterThanOrderByUpdatedAtAscIdAsc(
                    me, boundary.getUpdatedAt(), PageRequest.of(0, 20)))
                    .extracting(Routine::getId)
                    .containsExactly(changed, deleted);
        }
    }
}
