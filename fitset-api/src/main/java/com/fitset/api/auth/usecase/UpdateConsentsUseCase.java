package com.fitset.api.auth.usecase;

import com.fitset.api.auth.service.ConsentService;
import com.fitset.api.auth.usecase.input.ConsentInput;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional
public class UpdateConsentsUseCase {

    private final ConsentService consentService;

    public record Input(
            UUID loginUserId,
            ConsentInput consent
    ) {
    }

    public void execute(Input input) {
        consentService.record(input.loginUserId(), input.consent());
    }
}
