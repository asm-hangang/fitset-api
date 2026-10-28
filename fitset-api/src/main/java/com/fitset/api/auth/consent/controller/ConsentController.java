package com.fitset.api.auth.consent.controller;

import com.fitset.api.auth.consent.GetConsentsUseCase;
import com.fitset.api.auth.consent.UpdateConsentsUseCase;
import com.fitset.api.auth.consent.controller.dto.ConsentRequest;
import com.fitset.api.config.LoginUser;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class ConsentController {

    private final GetConsentsUseCase getConsentsUseCase;
    private final UpdateConsentsUseCase updateConsentsUseCase;

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/users/me/consents")
    public GetConsentsUseCase.Output getConsents(@LoginUser UUID loginUserId) {
        return getConsentsUseCase.execute(new GetConsentsUseCase.Input(loginUserId));
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PutMapping("/api/v1/users/me/consents")
    public void updateConsents(
            @LoginUser UUID loginUserId,
            @Valid @RequestBody ConsentRequest request
    ) {
        updateConsentsUseCase.execute(request.toInput(loginUserId));
    }
}
