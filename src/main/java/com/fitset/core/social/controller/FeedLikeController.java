package com.fitset.core.social.controller;

import com.fitset.core.social.service.FeedLikeService;
import com.fitset.global.security.LoginUser;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class FeedLikeController {

    private final FeedLikeService feedLikeService;

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PostMapping("/api/v1/feeds/{feedId}/likes")
    public void likeFeed(
            @LoginUser UUID loginUserId,
            @PathVariable UUID feedId
    ) {
        feedLikeService.likeFeed(loginUserId, feedId);
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @DeleteMapping("/api/v1/feeds/{feedId}/likes")
    public void unlikeFeed(
            @LoginUser UUID loginUserId,
            @PathVariable UUID feedId
    ) {
        feedLikeService.unlikeFeed(loginUserId, feedId);
    }
}
