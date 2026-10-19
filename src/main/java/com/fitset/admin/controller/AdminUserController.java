package com.fitset.admin.controller;

import com.fitset._common.dto.PaginationResponse;
import com.fitset.admin.dto.AdminUserDetailResponse;
import com.fitset.admin.dto.AdminUserSummaryResponse;
import com.fitset.user.service.UserProfileService;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class AdminUserController {

    private final UserProfileService userProfileService;

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/admin/users")
    public PaginationResponse<AdminUserSummaryResponse> getUsers(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int limit
    ) {
        return userProfileService.getUsers(keyword, page, limit);
    }

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/admin/users/{userId}")
    public AdminUserDetailResponse getUser(@PathVariable UUID userId) {
        return userProfileService.getUser(userId);
    }
}
