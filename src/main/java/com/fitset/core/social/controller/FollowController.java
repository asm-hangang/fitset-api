package com.fitset.core.social.controller;

import com.fitset.core.social.dto.FollowUserListResponse;
import com.fitset.core.social.service.FollowService;
import com.fitset.global.common.PageQuery;
import com.fitset.global.security.web.LoginUser;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.resilience.annotation.Retryable;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class FollowController {

    private final FollowService followService;

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Retryable(includes = DataIntegrityViolationException.class, maxRetries = 1, delay = 0)
    @PostMapping("/api/v1/users/{userId}/followers")
    public void createFollow(@LoginUser UUID loginUserId, @PathVariable UUID userId) {
        followService.createFollow(loginUserId, userId);
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @DeleteMapping("/api/v1/users/{userId}/followers")
    public void deleteFollow(@LoginUser UUID loginUserId, @PathVariable UUID userId) {
        followService.deleteFollow(loginUserId, userId);
    }

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/users/{userId}/followers")
    public FollowUserListResponse getFollowers(
            @LoginUser UUID loginUserId,
            @PathVariable UUID userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int limit) {
        return followService.getFollowers(loginUserId, userId, PageQuery.of(page, limit));
    }

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/users/{userId}/followings")
    public FollowUserListResponse getFollowings(
            @LoginUser UUID loginUserId,
            @PathVariable UUID userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int limit) {
        return followService.getFollowings(loginUserId, userId, PageQuery.of(page, limit));
    }
}
