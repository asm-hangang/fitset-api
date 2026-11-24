package com.fitset.listener;

import com.fitset.domain.ranking.service.RankingService;
import com.fitset.domain.training.workout.domain.WorkoutChangedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
public class RankingBoardEventListener {

    private final RankingService rankingService;

    @Async
    @TransactionalEventListener
    public void updateBoards(WorkoutChangedEvent event) {
        rankingService.updateBoards(event.userId());
    }
}
