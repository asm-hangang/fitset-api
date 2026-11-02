package com.fitset.global.infra.oauth;

import com.fitset.domain.auth.account.AuthProvider;
import com.fitset.domain.auth.account.SocialIdentity;

public interface OAuthTokenVerifier {

    boolean supports(AuthProvider provider);

    SocialIdentity verify(String providerToken);
}
