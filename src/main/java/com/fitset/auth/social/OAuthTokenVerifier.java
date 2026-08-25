package com.fitset.auth.social;

import com.fitset.auth.social.dto.SocialUser;
import com.fitset.user.domain.AuthProvider;

public interface OAuthTokenVerifier {

    boolean supports(AuthProvider provider);

    SocialUser verify(String providerToken);
}
