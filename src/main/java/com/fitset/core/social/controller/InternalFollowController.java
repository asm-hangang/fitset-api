package com.fitset.core.social.controller;

import com.fitset.core.social.service.FollowService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class InternalFollowController {

    private final FollowService followService;

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PutMapping("/internal/v1/follower-counts")
    public void reconcileFollowerCounts() {
        followService.reconcileFollowerCounts();
    }
}
