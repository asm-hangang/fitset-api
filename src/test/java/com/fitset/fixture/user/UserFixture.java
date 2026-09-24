package com.fitset.fixture.user;

import com.fitset.auth.domain.AuthProvider;
import com.fitset.auth.domain.SocialUser;
import java.util.UUID;

public final class UserFixture {

    private UserFixture() {}

    public static SocialUser userEntity() {
        return userEntity("kakao-" + UUID.randomUUID());
    }

    public static SocialUser userEntity(String providerUserId) {
        return new SocialUser(AuthProvider.KAKAO, providerUserId, "tester@fitset.app");
    }
}
