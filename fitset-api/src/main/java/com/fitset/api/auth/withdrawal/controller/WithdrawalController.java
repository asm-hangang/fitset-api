package com.fitset.api.auth.withdrawal.controller;

import com.fitset.api.auth.withdrawal.WithdrawUseCase;
import com.fitset.api.config.LoginUser;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class WithdrawalController {

    private final WithdrawUseCase withdrawUseCase;

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @DeleteMapping("/api/v1/users/me")
    public void withdraw(@LoginUser UUID loginUserId) {
        withdrawUseCase.execute(new WithdrawUseCase.Input(loginUserId));
    }
}
