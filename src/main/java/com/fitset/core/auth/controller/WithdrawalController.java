package com.fitset.core.auth.controller;

import com.fitset.core.auth.service.AccountService;
import com.fitset.global.security.web.LoginUser;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class WithdrawalController {

    private final AccountService accountService;

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @DeleteMapping("/api/v1/users/me")
    public void withdraw(@LoginUser UUID loginUserId) {
        accountService.withdraw(loginUserId);
    }
}
