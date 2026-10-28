package com.fitset.api.auth.consent;

import static org.mockito.Mockito.verify;

import com.fitset.api.auth.consent.service.ConsentRecordService;
import com.fitset.api.fixture.auth.ConsentFixture;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class UpdateConsentsUseCaseTest {

    @Mock
    ConsentRecordService consentRecordService;

    @InjectMocks
    UpdateConsentsUseCase updateConsentsUseCase;

    @Nested
    class 사용자는_동의_항목을_갱신할_수_있다 {

        @Test
        void 요청한_동의를_그_사용자_이름으로_기록한다() {
            UUID userId = UUID.randomUUID();

            updateConsentsUseCase.execute(ConsentFixture.requiredOnly().toInput(userId));

            verify(consentRecordService).record(userId, ConsentFixture.VERSION, true, true, true, false);
        }
    }
}
