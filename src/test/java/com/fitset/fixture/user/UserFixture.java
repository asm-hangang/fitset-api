package com.fitset.fixture.user;

import com.fitset.auth.domain.AuthProvider;
import com.fitset.auth.entity.SocialUserEntity;
import java.util.UUID;

public final class UserFixture {

    private UserFixture() {}

    public static SocialUserEntity userEntity() {
        return new SocialUserEntity(AuthProvider.KAKAO, "kakao-" + UUID.randomUUID(), "tester@fitset.app");
    }
}
