package com.fitset.core.domain.fixture.user;

import com.fitset.core.domain.auth.account.AuthProvider;
import com.fitset.core.domain.auth.account.SocialUser;
import java.util.UUID;

public final class UserFixture {

    private UserFixture() {}

    public static SocialUser userEntity() {
        return userEntity("tester@fitset.app");
    }

    public static SocialUser userEntity(String email) {
        return new SocialUser(AuthProvider.KAKAO, "kakao-" + UUID.randomUUID(), email);
    }
}
