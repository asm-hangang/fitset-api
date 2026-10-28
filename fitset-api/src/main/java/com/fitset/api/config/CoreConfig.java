package com.fitset.api.config;

import com.fitset.core.domain.CoreDomainConfig;
import com.fitset.core.infra.EnableFitsetConfig;
import com.fitset.core.infra.FitsetConfigGroup;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

@Configuration(proxyBeanMethods = false)
@Import(CoreDomainConfig.class)
@EnableFitsetConfig({
        FitsetConfigGroup.QUERYDSL,
        FitsetConfigGroup.JWT,
        FitsetConfigGroup.SLACK,
        FitsetConfigGroup.WEB,
        FitsetConfigGroup.OAUTH,
        FitsetConfigGroup.FIREBASE,
        FitsetConfigGroup.ML_MODEL,
})
public class CoreConfig {
}
