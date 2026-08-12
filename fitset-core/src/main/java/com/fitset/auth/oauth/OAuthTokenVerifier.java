package com.fitset.auth.oauth;

import com.fitset.auth.domain.AuthProvider;
import com.fitset.auth.domain.SocialUser;

public interface OAuthTokenVerifier {

    boolean supports(AuthProvider provider);

    SocialUser verify(String providerToken);
}
