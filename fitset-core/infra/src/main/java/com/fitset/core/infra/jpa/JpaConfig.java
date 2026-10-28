package com.fitset.core.infra.jpa;

import com.fitset.core.infra.FitsetConfig;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@EntityScan(basePackages = JpaConfig.DOMAIN_PACKAGE)
@EnableJpaRepositories(basePackages = JpaConfig.DOMAIN_PACKAGE)
@ComponentScan(basePackages = JpaConfig.DOMAIN_PACKAGE)
public class JpaConfig implements FitsetConfig {

    static final String DOMAIN_PACKAGE = "com.fitset.core.domain";
}
