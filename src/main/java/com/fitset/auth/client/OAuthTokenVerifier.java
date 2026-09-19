package com.fitset.auth.client;

import com.fitset.auth.domain.AuthProvider;
import com.fitset.auth.domain.SocialIdentity;

public interface OAuthTokenVerifier {

    boolean supports(AuthProvider provider);

    SocialIdentity verify(String providerToken);
}
