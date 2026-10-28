package com.fitset.api.config;

import com.fitset.core.infra.EnableFitsetConfig;
import com.fitset.core.infra.FitsetConfigGroup;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
@EnableFitsetConfig({
        FitsetConfigGroup.JPA,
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
