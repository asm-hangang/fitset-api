package com.fitset.fixture.user;

import com.fitset.user.domain.AuthProvider;
import com.fitset.user.domain.SocialUser;
import java.util.UUID;

public final class UserFixture {

    private UserFixture() {}

    public static SocialUser user() {
        return SocialUser.create(AuthProvider.KAKAO, "kakao-" + UUID.randomUUID(), "tester@fitset.app");
    }
}
