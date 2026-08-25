package com.fitset.auth.social;

import com.fitset.auth.account.AuthProvider;

public interface OAuthTokenVerifier {

    boolean supports(AuthProvider provider);

    SocialIdentity verify(String providerToken);
}
