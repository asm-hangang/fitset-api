package com.fitset.fixture.user;

import com.fitset.core.user.domain.Gender;
import com.fitset.core.user.domain.Level;
import com.fitset.core.user.domain.Nickname;
import com.fitset.core.user.domain.ProfileImageUrl;
import com.fitset.core.user.domain.UserProfile;
import com.fitset.core.user.domain.WorkoutGoal;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.test.util.ReflectionTestUtils;

public final class UserProfileFixture {

    public static final String NICKNAME = "헬창러";
    public static final String PROFILE_IMAGE_URL = "https://placehold.co/200x200?text=FitSet";
    public static final LocalDate BIRTH_DATE = LocalDate.of(1998, 3, 21);
    public static final BigDecimal HEIGHT = new BigDecimal("175.5");

    private UserProfileFixture() {}

    /** 한 테스트가 여러 사용자를 심어도 유일 제약에 걸리지 않게 사용자마다 다른 닉네임을 준다. */
    public static String nicknameOf(UUID userId) {
        return NICKNAME + userId.toString().substring(0, 6);
    }

    public static UserProfile profile(UUID userId) {
        return profile(userId, nicknameOf(userId));
    }

    public static UserProfile profile(UUID userId, String nickname) {
        return new UserProfile(
                userId,
                new UserProfile.Details(
                        new Nickname(nickname),
                        new ProfileImageUrl(PROFILE_IMAGE_URL),
                        Gender.MALE,
                        BIRTH_DATE,
                        HEIGHT,
                        WorkoutGoal.HYPERTROPHY,
                        Level.INTERMEDIATE),
                LocalDate.of(2026, 12, 1));
    }

    /** 팔로워 수는 팔로우 때 DB 에서만 바뀌는 컬럼이라, 저장 없이 그 값이 필요한 단위 테스트가 심는다. */
    public static UserProfile profileWithFollowers(UUID userId, String nickname, long followerCount) {
        UserProfile profile = profile(userId, nickname);
        ReflectionTestUtils.setField(profile, "followerCount", followerCount);
        return profile;
    }
}
