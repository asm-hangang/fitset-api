package com.fitset.core.social.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.core.social.cache.RedisFeedAuthorCache;
import com.fitset.core.social.domain.FeedAuthor;
import com.fitset.core.user.service.ProfileService;
import com.fitset.fixture.user.UserProfileFixture;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("피드 작성자 조회")
class FeedAuthorServiceTest {
    @Mock
    RedisFeedAuthorCache cache;

    @Mock
    ProfileService profiles;

    @InjectMocks
    FeedAuthorService authors;

    @Test
    @DisplayName("캐시에 없는 작성자만 조회하고 저장한다")
    void loadsOnlyMissingAuthors() {
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();
        var ids = List.of(first, second);
        FeedAuthor cached = FeedAuthor.from(UserProfileFixture.profile(first));
        var profile = UserProfileFixture.profile(second);
        given(cache.findAllByUserIdIn(ids)).willReturn(List.of(cached));
        given(profiles.getProfilesByUserIds(List.of(second))).willReturn(List.of(profile));

        assertThat(authors.getAuthors(ids).values()).containsExactlyInAnyOrder(cached, FeedAuthor.from(profile));
        verify(cache).saveAllIfAbsent(List.of(FeedAuthor.from(profile)));
    }

    @Test
    @DisplayName("캐시에 모두 있으면 프로필을 조회하지 않는다")
    void usesCachedAuthors() {
        UUID id = UUID.randomUUID();
        FeedAuthor cached = FeedAuthor.from(UserProfileFixture.profile(id));
        given(cache.findAllByUserIdIn(List.of(id))).willReturn(List.of(cached));
        assertThat(authors.getAuthors(List.of(id)).values()).containsExactly(cached);
        verify(profiles, never()).getProfilesByUserIds(any());
    }

    @Test
    @DisplayName("프로필이 사라진 작성자는 빈 결과를 돌려준다")
    void missingAuthor() {
        UUID id = UUID.randomUUID();
        given(cache.findAllByUserIdIn(List.of(id))).willReturn(List.of());
        given(profiles.getProfilesByUserIds(List.of(id))).willReturn(List.of());

        assertThat(authors.findAuthor(id)).isEmpty();
    }
}
