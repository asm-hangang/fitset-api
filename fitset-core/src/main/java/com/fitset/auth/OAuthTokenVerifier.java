package com.fitset.auth;

import com.fitset.common.DataAccess;

@DataAccess
public interface OAuthTokenVerifier {

    boolean supports(AuthProvider provider);

    SocialUser verify(String providerToken);
}
