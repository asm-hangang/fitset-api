package com.fitset.auth;

import com.fitset.common.DataAccess;
import com.fitset.user.AuthProvider;

@DataAccess
public interface OAuthTokenVerifier {

    boolean supports(AuthProvider provider);

    SocialUser verify(String providerToken);
}
