package com.fitset.core.infra;

import com.fitset.core.infra.firebase.FcmConfig;
import com.fitset.core.infra.jpa.JpaConfig;
import com.fitset.core.infra.jwt.JwtConfig;
import com.fitset.core.infra.media.MediaStorageConfig;
import com.fitset.core.infra.mlmodel.MlModelClientConfig;
import com.fitset.core.infra.oauth.OAuthClientConfig;
import com.fitset.core.infra.querydsl.QuerydslConfig;
import com.fitset.core.infra.slack.SlackClientConfig;
import com.fitset.core.infra.web.WebConfig;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum FitsetConfigGroup {

    JPA(JpaConfig.class),
    QUERYDSL(QuerydslConfig.class),
    JWT(JwtConfig.class),
    SLACK(SlackClientConfig.class),
    WEB(WebConfig.class),
    OAUTH(OAuthClientConfig.class),
    FIREBASE(FcmConfig.class),
    ML_MODEL(MlModelClientConfig.class),
    MEDIA_STORAGE(MediaStorageConfig.class),
    ;

    private final Class<? extends FitsetConfig> configClass;
}
