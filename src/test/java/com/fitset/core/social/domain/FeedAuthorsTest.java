package com.fitset.core.social.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.fitset.fixture.user.UserProfileFixture;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("피드 작성자 목록")
class FeedAuthorsTest {

    private final UUID cached = UUID.randomUUID();
    private final UUID loaded = UUID.randomUUID();
    private final FeedAuthors cachedAuthors = FeedAuthors.from(List.of(UserProfileFixture.profile(cached)));

    @Nested
    @DisplayName("쥐고 있지 않은 작성자를 고를 때")
    class MissingIdsAmong {

        @Test
        @DisplayName("목록에 없는 작성자만 돌려준다")
        void returnsIdsNotHeld() {
            assertThat(cachedAuthors.missingIdsAmong(List.of(cached, loaded))).containsExactly(loaded);
        }
    }

    @Nested
    @DisplayName("다른 작성자 목록과 합칠 때")
    class MergedWith {

        @Test
        @DisplayName("두 목록의 작성자를 모두 가진다")
        void holdsAuthorsOfBoth() {
            FeedAuthors loadedAuthors = FeedAuthors.from(List.of(UserProfileFixture.profile(loaded)));

            assertThat(cachedAuthors.mergedWith(loadedAuthors).values())
                    .extracting(FeedAuthor::userId)
                    .containsExactly(cached, loaded);
        }
    }
}
