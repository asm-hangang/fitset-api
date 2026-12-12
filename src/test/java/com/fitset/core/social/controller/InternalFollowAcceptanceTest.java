package com.fitset.core.social.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fitset.core.social.domain.Follow;
import com.fitset.core.support.AcceptanceTestSupport;
import com.fitset.fixture.user.UserProfileFixture;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("팔로우 내부 주기 작업 기능")
class InternalFollowAcceptanceTest extends AcceptanceTestSupport {

    @Test
    @DisplayName("팔로워 수를 보정하면 204 이고 follow 와 어긋난 팔로워 수가 실제 팔로우 수로 맞춰진다")
    void reconcileFollowerCounts() throws Exception {
        // given
        UUID follower = UUID.randomUUID();
        UUID followee = UUID.randomUUID();
        userProfileRepository.save(UserProfileFixture.profile(follower, "팔로워"));
        userProfileRepository.save(UserProfileFixture.profile(followee, "팔로이"));
        followRepository.save(new Follow(follower, followee));
        followerCountRepository.addFollowerCount(follower, 3);

        // when
        mockMvc.perform(put("/internal/v1/follower-counts")).andExpect(status().isNoContent());

        // then
        assertThat(userProfileRepository.findByUserId(follower).orElseThrow().getFollowerCount())
                .isZero();
        assertThat(userProfileRepository.findByUserId(followee).orElseThrow().getFollowerCount())
                .isEqualTo(1);
    }
}
