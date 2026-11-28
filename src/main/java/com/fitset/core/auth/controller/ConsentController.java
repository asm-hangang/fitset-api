package com.fitset.core.auth.controller;

import com.fitset.core.auth.dto.ConsentRequest;
import com.fitset.core.auth.dto.ConsentResponse;
import com.fitset.core.auth.service.ConsentService;
import com.fitset.global.security.LoginUser;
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

    private final ConsentService consentService;

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/users/me/consents")
    public ConsentResponse getConsents(@LoginUser UUID loginUserId) {
        return consentService.getConsents(loginUserId);
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PutMapping("/api/v1/users/me/consents")
    public void updateConsents(
            @LoginUser UUID loginUserId,
            @Valid @RequestBody ConsentRequest request
    ) {
        consentService.updateConsents(loginUserId, request);
    }
}
