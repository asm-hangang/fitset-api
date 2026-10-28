package com.fitset.admin.user.controller;

import com.fitset.admin.user.usecase.AdminGetUserUseCase;
import com.fitset.admin.user.usecase.AdminGetUsersUseCase;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class AdminUserController {

    private final AdminGetUsersUseCase adminGetUsersUseCase;
    private final AdminGetUserUseCase adminGetUserUseCase;

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/admin/users")
    public AdminGetUsersUseCase.Output getUsers(
            @RequestParam @Nullable String keyword,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int limit
    ) {
        return adminGetUsersUseCase.execute(new AdminGetUsersUseCase.Input(keyword, page, limit));
    }

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/admin/users/{userId}")
    public AdminGetUserUseCase.Output getUser(@PathVariable UUID userId) {
        return adminGetUserUseCase.execute(new AdminGetUserUseCase.Input(userId));
    }
}
