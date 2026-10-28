package com.fitset.api.social.member.controller;

import com.fitset.api.config.LoginUser;
import com.fitset.api.social.member.GetRecommendedUsersUseCase;
import com.fitset.api.social.member.GetSocialProfileUseCase;
import com.fitset.api.social.member.GetUsersUseCase;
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

    private final GetSocialProfileUseCase getSocialProfileUseCase;
    private final GetUsersUseCase getUsersUseCase;
    private final GetRecommendedUsersUseCase getRecommendedUsersUseCase;

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/users/{userId}/profile")
    public GetSocialProfileUseCase.Output getProfile(
            @LoginUser UUID loginUserId,
            @PathVariable UUID userId
    ) {
        return getSocialProfileUseCase.execute(new GetSocialProfileUseCase.Input(loginUserId, userId));
    }

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/users")
    public GetUsersUseCase.Output getUsers(
            @LoginUser UUID loginUserId,
            @RequestParam @NotBlank String nickname,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int limit
    ) {
        return getUsersUseCase.execute(new GetUsersUseCase.Input(loginUserId, nickname, page, limit));
    }

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/users/recommendations")
    public GetRecommendedUsersUseCase.Output getRecommendedUsers(
            @LoginUser UUID loginUserId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int limit
    ) {
        return getRecommendedUsersUseCase.execute(new GetRecommendedUsersUseCase.Input(loginUserId, page, limit));
    }
}
