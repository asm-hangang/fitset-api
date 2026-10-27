package com.fitset.core.domain;

import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@EntityScan(basePackageClasses = CoreDomainConfig.class)
@EnableJpaRepositories(basePackageClasses = CoreDomainConfig.class)
@ComponentScan(basePackageClasses = CoreDomainConfig.class)
public class CoreDomainConfig {
}
