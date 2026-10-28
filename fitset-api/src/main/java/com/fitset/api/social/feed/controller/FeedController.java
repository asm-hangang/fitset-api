package com.fitset.api.social.feed.controller;

import com.fitset.api.config.LoginUser;
import com.fitset.api.social.feed.GetFeedsUseCase;
import com.fitset.api.social.feed.GetUserFeedsUseCase;
import com.fitset.api.social.feed.LikeFeedUseCase;
import com.fitset.api.social.feed.UnlikeFeedUseCase;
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
public class FeedController {

    private final GetFeedsUseCase getFeedsUseCase;
    private final GetUserFeedsUseCase getUserFeedsUseCase;

    private final LikeFeedUseCase likeFeedUseCase;
    private final UnlikeFeedUseCase unlikeFeedUseCase;

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/feeds")
    public GetFeedsUseCase.Output getFeeds(
            @LoginUser UUID loginUserId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int limit
    ) {
        return getFeedsUseCase.execute(new GetFeedsUseCase.Input(loginUserId, page, limit));
    }

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/users/{userId}/feeds")
    public GetUserFeedsUseCase.Output getUserFeeds(
            @LoginUser UUID loginUserId,
            @PathVariable UUID userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int limit
    ) {
        return getUserFeedsUseCase.execute(new GetUserFeedsUseCase.Input(loginUserId, userId, page, limit));
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PostMapping("/api/v1/feeds/{feedId}/likes")
    public void likeFeed(
            @LoginUser UUID loginUserId,
            @PathVariable UUID feedId
    ) {
        likeFeedUseCase.execute(new LikeFeedUseCase.Input(loginUserId, feedId));
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @DeleteMapping("/api/v1/feeds/{feedId}/likes")
    public void unlikeFeed(
            @LoginUser UUID loginUserId,
            @PathVariable UUID feedId
    ) {
        unlikeFeedUseCase.execute(new UnlikeFeedUseCase.Input(loginUserId, feedId));
    }
}
