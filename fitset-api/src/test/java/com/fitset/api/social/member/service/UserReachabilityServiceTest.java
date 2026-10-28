package com.fitset.api.social.member.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

import com.fitset.core.domain.social.block.Block;
import com.fitset.core.domain.social.block.BlockRepository;
import com.fitset.core.domain.user.profile.UserProfileRepository;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class UserReachabilityServiceTest {

    @Mock UserProfileRepository userProfileRepository;
    @Mock BlockRepository blockRepository;
    @InjectMocks UserReachabilityService userReachabilityService;

    private final UUID me = UUID.randomUUID();

    @Nested
    class 차단_관계인_사용자는_서로_닿을_수_없다 {

        @Test
        void 내가_차단한_사용자와_나를_차단한_사용자를_모두_돌려준다() {
            // given
            UUID blockedByMe = UUID.randomUUID();
            UUID blockingMe = UUID.randomUUID();
            given(blockRepository.findAllByBlockerIdOrBlockedId(me, me))
                    .willReturn(List.of(new Block(me, blockedByMe), new Block(blockingMe, me)));

            // when
            List<UUID> unreachableUserIds = userReachabilityService.findUnreachableUserIds(me);

            // then
            assertThat(unreachableUserIds).containsExactly(blockedByMe, blockingMe);
        }

        @Test
        void 차단_관계가_없으면_빈_목록이다() {
            given(blockRepository.findAllByBlockerIdOrBlockedId(me, me)).willReturn(List.of());

            assertThat(userReachabilityService.findUnreachableUserIds(me)).isEmpty();
        }
    }
}