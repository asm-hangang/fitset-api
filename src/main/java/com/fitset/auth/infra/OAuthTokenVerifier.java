package com.fitset.auth.infra;

import com.fitset.auth.domain.SocialUser;
import com.fitset.user.domain.AuthProvider;

public interface OAuthTokenVerifier {

    boolean supports(AuthProvider provider);

    SocialUser verify(String providerToken);
}
