package com.fitset.api.social.block.controller;

import com.fitset.api.config.LoginUser;
import com.fitset.api.social.block.CreateBlockUseCase;
import com.fitset.api.social.block.DeleteBlockUseCase;
import com.fitset.api.social.block.GetBlocksUseCase;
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

    private final GetBlocksUseCase getBlocksUseCase;
    private final CreateBlockUseCase createBlockUseCase;
    private final DeleteBlockUseCase deleteBlockUseCase;

    @ResponseStatus(HttpStatus.OK)
    @GetMapping("/api/v1/users/me/blocks")
    public GetBlocksUseCase.Output getBlocks(
            @LoginUser UUID loginUserId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int limit
    ) {
        return getBlocksUseCase.execute(new GetBlocksUseCase.Input(loginUserId, page, limit));
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PutMapping("/api/v1/users/me/blocks/{userId}")
    public void createBlock(
            @LoginUser UUID loginUserId,
            @PathVariable UUID userId
    ) {
        createBlockUseCase.execute(new CreateBlockUseCase.Input(loginUserId, userId));
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @DeleteMapping("/api/v1/users/me/blocks/{userId}")
    public void deleteBlock(
            @LoginUser UUID loginUserId,
            @PathVariable UUID userId
    ) {
        deleteBlockUseCase.execute(new DeleteBlockUseCase.Input(loginUserId, userId));
    }
}
