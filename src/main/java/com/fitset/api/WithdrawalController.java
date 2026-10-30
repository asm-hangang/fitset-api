package com.fitset.api;

import com.fitset.domain.auth.account.WithdrawalService;
import com.fitset.global.security.LoginUser;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class WithdrawalController {

    private final WithdrawalService withdrawalService;

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @DeleteMapping("/api/v1/users/me")
    public void withdraw(@LoginUser UUID loginUserId) {
        withdrawalService.withdraw(loginUserId);
    }
}
