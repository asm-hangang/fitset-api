package com.fitset.admin.controller;

import com.fitset.admin.dto.UserDetailResponse;
import com.fitset.admin.dto.UserListResponse;
import com.fitset.admin.service.AdminUserService;
import com.fitset.global.common.PageQuery;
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

    private final AdminUserService adminUserService;

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/admin/users")
    public UserListResponse getUsers(
            @RequestParam @Nullable String keyword,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int limit
    ) {
        return adminUserService.getUsers(keyword, PageQuery.of(page, limit));
    }

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/admin/users/{userId}")
    public UserDetailResponse getUser(@PathVariable UUID userId) {
        return adminUserService.getUser(userId);
    }
}
