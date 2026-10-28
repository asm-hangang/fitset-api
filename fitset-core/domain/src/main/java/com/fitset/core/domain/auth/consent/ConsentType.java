package com.fitset.core.domain.auth.consent;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum ConsentType {

    AGE_OVER_14(true),
    TERMS(true),
    SENSITIVE_HEALTH(true),
    ANALYTICS(false);

    private final boolean required;
}
