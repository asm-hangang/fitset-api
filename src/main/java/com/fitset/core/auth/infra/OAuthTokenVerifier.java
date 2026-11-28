package com.fitset.core.auth.infra;

import com.fitset.core.auth.domain.AuthProvider;
import com.fitset.core.auth.domain.SocialIdentity;

public interface OAuthTokenVerifier {

    boolean supports(AuthProvider provider);

    SocialIdentity verify(String providerToken);
}
