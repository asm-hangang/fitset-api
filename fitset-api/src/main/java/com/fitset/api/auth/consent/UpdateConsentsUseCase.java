package com.fitset.api.auth.consent;

import com.fitset.api.auth.consent.service.ConsentRecordService;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class UpdateConsentsUseCase {

    private final ConsentRecordService consentRecordService;

    public record Input(
            UUID loginUserId,
            String version,
            boolean ageOver14,
            boolean terms,
            boolean sensitiveHealth,
            boolean analytics
    ) {
    }

    @Transactional
    public void execute(Input input) {
        consentRecordService.record(
                input.loginUserId(),
                input.version(),
                input.ageOver14(),
                input.terms(),
                input.sensitiveHealth(),
                input.analytics());
    }
}
