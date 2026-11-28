package com.fitset.global.infra.oauth;

import com.fitset.core.auth.domain.AuthProvider;
import com.fitset.core.auth.domain.SocialIdentity;

public interface OAuthTokenVerifier {

    boolean supports(AuthProvider provider);

    SocialIdentity verify(String providerToken);
}
