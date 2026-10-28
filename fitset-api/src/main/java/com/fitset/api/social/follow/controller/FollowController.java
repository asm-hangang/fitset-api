package com.fitset.api.social.follow.controller;

import com.fitset.api.config.LoginUser;
import com.fitset.api.social.follow.CreateFollowUseCase;
import com.fitset.api.social.follow.DeleteFollowUseCase;
import com.fitset.api.social.follow.GetFollowersUseCase;
import com.fitset.api.social.follow.GetFollowingsUseCase;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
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

    private final CreateFollowUseCase createFollowUseCase;
    private final DeleteFollowUseCase deleteFollowUseCase;
    private final GetFollowersUseCase getFollowersUseCase;
    private final GetFollowingsUseCase getFollowingsUseCase;

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PostMapping("/api/v1/users/{userId}/followers")
    public void createFollow(
            @LoginUser UUID loginUserId,
            @PathVariable UUID userId
    ) {
        createFollowUseCase.execute(new CreateFollowUseCase.Input(loginUserId, userId));
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @DeleteMapping("/api/v1/users/{userId}/followers")
    public void deleteFollow(
            @LoginUser UUID loginUserId,
            @PathVariable UUID userId
    ) {
        deleteFollowUseCase.execute(new DeleteFollowUseCase.Input(loginUserId, userId));
    }

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/users/{userId}/followers")
    public GetFollowersUseCase.Output getFollowers(
            @LoginUser UUID loginUserId,
            @PathVariable UUID userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int limit
    ) {
        return getFollowersUseCase.execute(new GetFollowersUseCase.Input(loginUserId, userId, page, limit));
    }

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/users/{userId}/followings")
    public GetFollowingsUseCase.Output getFollowings(
            @LoginUser UUID loginUserId,
            @PathVariable UUID userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int limit
    ) {
        return getFollowingsUseCase.execute(new GetFollowingsUseCase.Input(loginUserId, userId, page, limit));
    }
}
