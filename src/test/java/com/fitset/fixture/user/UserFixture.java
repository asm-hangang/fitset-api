package com.fitset.fixture.user;

import com.fitset.auth.account.AuthProvider;
import com.fitset.auth.account.SocialUser;
import java.util.UUID;

public final class UserFixture {

    private UserFixture() {}

    public static SocialUser user() {
        return SocialUser.create(AuthProvider.KAKAO, "kakao-" + UUID.randomUUID(), "tester@fitset.app");
    }
}
