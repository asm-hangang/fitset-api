package com.fitset.core.social.controller;

import com.fitset.core.social.dto.BlockListResponse;
import com.fitset.core.social.service.BlockService;
import com.fitset.global.common.PageQuery;
import com.fitset.global.security.LoginUser;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class BlockController {

    private final BlockService blockService;

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/users/me/blocks")
    public BlockListResponse getBlocks(
            @LoginUser UUID loginUserId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int limit
    ) {
        return blockService.getBlocks(loginUserId, PageQuery.of(page, limit));
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PutMapping("/api/v1/users/me/blocks/{userId}")
    public void createBlock(
            @LoginUser UUID loginUserId,
            @PathVariable UUID userId
    ) {
        blockService.createBlock(loginUserId, userId);
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @DeleteMapping("/api/v1/users/me/blocks/{userId}")
    public void deleteBlock(
            @LoginUser UUID loginUserId,
            @PathVariable UUID userId
    ) {
        blockService.deleteBlock(loginUserId, userId);
    }
}
