package com.fitset.api.auth.client;

import com.fitset.core.domain.auth.AuthProvider;
import com.fitset.core.domain.auth.SocialIdentity;
public interface OAuthTokenVerifier {

    boolean supports(AuthProvider provider);

    SocialIdentity verify(String providerToken);
}
