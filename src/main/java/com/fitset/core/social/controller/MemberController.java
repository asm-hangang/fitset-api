package com.fitset.core.social.controller;

import com.fitset.core.social.dto.SocialProfileResponse;
import com.fitset.core.social.dto.UserListResponse;
import com.fitset.core.social.service.MemberService;
import com.fitset.global.common.PageQuery;
import com.fitset.global.security.LoginUser;
import jakarta.validation.constraints.NotBlank;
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
public class MemberController {

    private final MemberService memberService;

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/users/{userId}/profile")
    public SocialProfileResponse getProfile(
            @LoginUser UUID loginUserId,
            @PathVariable UUID userId
    ) {
        return memberService.getProfile(loginUserId, userId);
    }

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/users")
    public UserListResponse getUsers(
            @LoginUser UUID loginUserId,
            @RequestParam @NotBlank String nickname,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int limit
    ) {
        return memberService.getUsers(loginUserId, nickname, PageQuery.of(page, limit));
    }

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/users/recommendations")
    public UserListResponse getRecommendedUsers(
            @LoginUser UUID loginUserId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int limit
    ) {
        return memberService.getRecommendedUsers(loginUserId, PageQuery.of(page, limit));
    }
}
