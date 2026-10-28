package com.fitset.api.auth.usecase;

import com.fitset.api.auth.service.ConsentRecordService;
import com.fitset.api.auth.usecase.input.ConsentInput;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional
public class UpdateConsentsUseCase {

    private final ConsentRecordService consentRecordService;

    public record Input(
            UUID loginUserId,
            ConsentInput consent
    ) {
    }

    public void execute(Input input) {
        consentRecordService.record(input.loginUserId(), input.consent());
    }
}
