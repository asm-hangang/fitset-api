package com.fitset.api.social.usecase;

import static org.mockito.Mockito.verify;

import com.fitset.core.domain.social.repository.BlockRepository;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DeleteBlockUseCaseTest {

    @Mock BlockRepository blockRepository;
    @InjectMocks DeleteBlockUseCase deleteBlockUseCase;

    private final UUID me = UUID.randomUUID();
    private final UUID target = UUID.randomUUID();

    @Nested
    class 사용자는_차단을_해제할_수_있다 {

        @Test
        void 요청하면_차단_관계를_지운다() {
            deleteBlockUseCase.execute(new DeleteBlockUseCase.Input(me, target));

            verify(blockRepository).deleteByBlockerIdAndBlockedId(me, target);
        }
    }
}
