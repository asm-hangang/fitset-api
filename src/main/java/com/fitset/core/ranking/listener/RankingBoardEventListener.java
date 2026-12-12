package com.fitset.core.ranking.listener;

import com.fitset.core.ranking.service.RankingBoardService;
import com.fitset.core.training.event.WorkoutChangedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
public class RankingBoardEventListener {

    private final RankingBoardService rankingBoardService;

    @Async
    @TransactionalEventListener
    public void updateUserRankings(WorkoutChangedEvent event) {
        rankingBoardService.updateUserRankings(event.userId());
    }
}
