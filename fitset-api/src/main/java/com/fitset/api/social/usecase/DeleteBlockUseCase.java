package com.fitset.api.social.usecase;

import com.fitset.core.domain.social.repository.BlockRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional
public class DeleteBlockUseCase {

    private final BlockRepository blockRepository;

    public record Input(
            UUID loginUserId,
            UUID userId
    ) {
    }

    public void execute(Input input) {
        blockRepository.deleteByBlockerIdAndBlockedId(input.loginUserId(), input.userId());
    }
}
