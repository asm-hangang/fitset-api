package com.fitset.auth.social;

import com.fitset.user.domain.AuthProvider;

public interface OAuthTokenVerifier {

    boolean supports(AuthProvider provider);

    SocialIdentity verify(String providerToken);
}
