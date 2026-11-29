package com.fitset.core.social.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.fitset.core.social.domain.FeedAuthor;
import com.fitset.core.social.repository.FeedAuthorRedisRepository;
import com.fitset.core.user.repository.UserProfileRepository;
import com.fitset.fixture.user.UserProfileFixture;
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
@DisplayName("피드 작성자 리더")
class FeedAuthorReaderTest {

    @Mock
    FeedAuthorRedisRepository feedAuthorRedisRepository;

    @Mock
    UserProfileRepository userProfileRepository;

    @InjectMocks
    FeedAuthorReader feedAuthorReader;

    @Nested
    @DisplayName("작성자를 읽을 때")
    class ReadAll {

        private final UUID cachedUserId = UUID.randomUUID();
        private final UUID missingUserId = UUID.randomUUID();
        private final FeedAuthor cachedAuthor = FeedAuthor.from(UserProfileFixture.profile(cachedUserId));

        @Test
        @DisplayName("모두 캐시에 있으면 프로필을 DB 에서 읽지 않는다")
        void returnsCachedAuthorsWithoutDatabase() {
            given(feedAuthorRedisRepository.findAllByUserIdIn(List.of(cachedUserId)))
                    .willReturn(List.of(cachedAuthor));

            List<FeedAuthor> authors = feedAuthorReader.readAll(List.of(cachedUserId));

            assertThat(authors).containsExactly(cachedAuthor);
            verify(userProfileRepository, never()).findAllByUserIdIn(any());
        }

        @Test
        @DisplayName("캐시에 없는 작성자만 프로필에서 읽어 캐시에 채운다")
        void loadsOnlyMissingAuthorsAndCachesThem() {
            // given
            List<UUID> userIds = List.of(cachedUserId, missingUserId);
            FeedAuthor loadedAuthor = FeedAuthor.from(UserProfileFixture.profile(missingUserId));
            given(feedAuthorRedisRepository.findAllByUserIdIn(userIds)).willReturn(List.of(cachedAuthor));
            given(userProfileRepository.findAllByUserIdIn(List.of(missingUserId)))
                    .willReturn(List.of(UserProfileFixture.profile(missingUserId)));

            // when
            List<FeedAuthor> authors = feedAuthorReader.readAll(userIds);

            // then
            assertThat(authors).containsExactlyInAnyOrder(cachedAuthor, loadedAuthor);
            verify(feedAuthorRedisRepository).saveAllIfAbsent(List.of(loadedAuthor));
        }
    }

    @Nested
    @DisplayName("작성자 캐시를 무효화할 때")
    class Invalidate {

        @Test
        @DisplayName("주어진 사용자의 작성자 정보를 캐시에서 지운다")
        void invalidatesAuthor() {
            UUID userId = UUID.randomUUID();

            feedAuthorReader.invalidate(userId);

            verify(feedAuthorRedisRepository).invalidate(userId);
        }
    }
}
