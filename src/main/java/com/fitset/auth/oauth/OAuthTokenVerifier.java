package com.fitset.auth.oauth;

import com.fitset.auth.domain.AuthProvider;
import com.fitset.auth.domain.SocialUser;

/**
 * 소셜 공급자 토큰을 공급자에 검증하고 사용자 정보를 얻는다. 공급자별 구현을 두고 {@link #supports}로 선택한다.
 */
public interface OAuthTokenVerifier {

    boolean supports(AuthProvider provider);

    SocialUser verify(String providerToken);
}
