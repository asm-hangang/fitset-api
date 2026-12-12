package com.fitset.core.ranking.controller;

import com.fitset.core.ranking.service.RankingBoardService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class InternalRankingController {

    private final RankingBoardService rankingBoardService;

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PutMapping("/internal/v1/ranking-boards")
    public void rebuildBoards() {
        rankingBoardService.rebuildBoards();
    }
}
