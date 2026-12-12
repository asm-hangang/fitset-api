package com.fitset.core.social.cache;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.core.social.domain.FeedAuthor;
import com.fitset.fixture.user.UserProfileFixture;
import com.fitset.global.config.RedisTestContainerConfig;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.data.redis.test.autoconfigure.DataRedisTest;
import org.springframework.boot.jackson.autoconfigure.JacksonAutoConfiguration;
import org.springframework.context.annotation.Import;

@DataRedisTest
@Import({RedisTestContainerConfig.class, RedisFeedAuthorCache.class})
@ImportAutoConfiguration(JacksonAutoConfiguration.class)
@DisplayName("피드 작성자 캐시 캐시")
@Tag("integration")
class RedisFeedAuthorCacheTest {

    @Autowired
    RedisFeedAuthorCache redisFeedAuthorCache;

    @Test
    @DisplayName("저장한 작성자를 읽고, 무효화하면 30초 동안 옛 프로필로 다시 채워지지 않는다")
    void savesAndInvalidates() {
        UUID userId = UUID.randomUUID();
        FeedAuthor author = FeedAuthor.from(UserProfileFixture.profile(userId));
        redisFeedAuthorCache.saveAllIfAbsent(List.of(author));
        assertThat(redisFeedAuthorCache.findAllByUserIdIn(List.of(userId, UUID.randomUUID())))
                .containsExactly(author);

        redisFeedAuthorCache.invalidate(userId);
        redisFeedAuthorCache.saveAllIfAbsent(List.of(author));

        assertThat(redisFeedAuthorCache.findAllByUserIdIn(List.of(userId))).isEmpty();
    }
}
