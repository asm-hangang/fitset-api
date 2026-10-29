package com.fitset.core.domain.user.profile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fitset.core.domain.RepositoryTestSupport;
import com.fitset.core.domain.common.exception.custom.FitsetErrorResponseException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.fixture.user.UserProfileFixture;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;

class UserProfileRepositoryTest extends RepositoryTestSupport {

    private final UUID me = UUID.randomUUID();

    @Nested
    class 닉네임_검색은_나와_닿을_수_없는_사람을_빼고_닉네임순으로_준다 {

        @Test
        void 닉네임에_검색어가_들어간_사람만_가나다순으로_온다() {
            UUID second = UUID.randomUUID();
            UUID first = UUID.randomUUID();
            UUID blocked = UUID.randomUUID();
            userProfileRepository.save(UserProfileFixture.profile(me, "득근나"));
            userProfileRepository.save(UserProfileFixture.profile(second, "득근왕"));
            userProfileRepository.save(UserProfileFixture.profile(first, "강득근"));
            userProfileRepository.save(UserProfileFixture.profile(blocked, "득근맨"));
            userProfileRepository.save(UserProfileFixture.profile(UUID.randomUUID(), "헬린이"));

            assertThat(userProfileRepository.findPageByNicknameContaining("득근", me, List.of(blocked), PageRequest.of(0, 20)))
                    .extracting(UserProfile::getUserId)
                    .containsExactly(first, second);
        }

        @Test
        void 닿을_수_없는_사람이_없어도_검색된다() {
            UUID other = UUID.randomUUID();
            userProfileRepository.save(UserProfileFixture.profile(other, "득근왕"));

            assertThat(userProfileRepository.findPageByNicknameContaining("득근", me, List.of(), PageRequest.of(0, 20)))
                    .extracting(UserProfile::getUserId)
                    .containsExactly(other);
        }
    }

    @Nested
    class 없는_사람을_찾으면_누구를_찾았는지에_따라_다른_예외를_던진다 {

        @Test
        void 내_프로필이_없으면_PROFILE_NOT_FOUND_예외() {
            assertThatThrownBy(() -> userProfileRepository.getMyProfile(me))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.PROFILE_NOT_FOUND);
        }

        @Test
        void 상대가_없으면_USER_NOT_FOUND_예외() {
            assertThatThrownBy(() -> userProfileRepository.verifyExistsByUserId(UUID.randomUUID()))
                    .isInstanceOf(FitsetErrorResponseException.class)
                    .extracting("errorCode")
                    .isEqualTo(ClientErrorCode.USER_NOT_FOUND);
        }

        @Test
        void 있으면_예외_없이_지나간다() {
            userProfileRepository.save(UserProfileFixture.profile(me, "득근왕"));

            assertThatCode(() -> userProfileRepository.verifyExistsByUserId(me)).doesNotThrowAnyException();
        }
    }
}
