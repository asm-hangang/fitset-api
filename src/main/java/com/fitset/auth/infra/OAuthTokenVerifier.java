package com.fitset.auth.infra;

import com.fitset.auth.domain.SocialUser;
import com.fitset.common.DataAccess;
import com.fitset.user.domain.AuthProvider;

@DataAccess
public interface OAuthTokenVerifier {

    boolean supports(AuthProvider provider);

    SocialUser verify(String providerToken);
}
