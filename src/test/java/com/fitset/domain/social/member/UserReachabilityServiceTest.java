package com.fitset.domain.social.member;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;

import com.fitset.domain.social.block.Block;
import com.fitset.domain.social.block.BlockRepository;
import com.fitset.domain.user.profile.UserProfileRepository;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("사용자 도달 가능 서비스")
class UserReachabilityServiceTest {

    @Mock UserProfileRepository userProfileRepository;
    @Mock BlockRepository blockRepository;
    @InjectMocks UserReachabilityService userReachabilityService;

    private final UUID me = UUID.randomUUID();

    @Nested
    @DisplayName("닿을 수 없는 사용자를 찾을 때")
    class FindUnreachableUserIds {

        @Test
        @DisplayName("내가 차단한 사용자와 나를 차단한 사용자를 모두 돌려준다")
        void returnsBlockedAndBlockingUsers() {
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
        @DisplayName("차단 관계가 없으면 빈 목록을 돌려준다")
        void returnsEmptyWhenNoBlock() {
            given(blockRepository.findAllByBlockerIdOrBlockedId(me, me)).willReturn(List.of());

            assertThat(userReachabilityService.findUnreachableUserIds(me)).isEmpty();
        }
    }
}