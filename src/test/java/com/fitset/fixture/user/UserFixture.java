package com.fitset.fixture.user;

import com.fitset.auth.domain.AuthProvider;
import com.fitset.auth.domain.SocialUser;
import java.util.UUID;

public final class UserFixture {

    private UserFixture() {}

    public static SocialUser userEntity() {
        return new SocialUser(AuthProvider.KAKAO, "kakao-" + UUID.randomUUID(), "tester@fitset.app");
    }
}
