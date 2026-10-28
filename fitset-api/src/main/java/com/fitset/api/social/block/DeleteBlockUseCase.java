package com.fitset.api.social.block;

import com.fitset.core.domain.social.block.BlockRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class DeleteBlockUseCase {

    private final BlockRepository blockRepository;

    public record Input(
            UUID loginUserId,
            UUID userId
    ) {
    }

    @Transactional
    public void execute(Input input) {
        blockRepository.deleteByBlockerIdAndBlockedId(input.loginUserId(), input.userId());
    }
}
