package com.fitset.api.auth.usecase.mapper;

import static java.util.stream.Collectors.toMap;

import com.fitset.api.auth.usecase.GetConsentsUseCase.Output;
import com.fitset.core.domain.auth.ConsentType;
import com.fitset.core.domain.auth.UserConsent;
import java.util.List;
import java.util.Map;

public final class GetConsentsMapper {

    private GetConsentsMapper() {
    }

    public static Output toOutput(String version, boolean consentRequired, List<UserConsent> latestConsents) {
        Map<ConsentType, Boolean> agreed = latestConsents.stream()
                .collect(toMap(UserConsent::getType, UserConsent::isAgreed));

        return new Output(
                version,
                consentRequired,
                agreed.getOrDefault(ConsentType.AGE_OVER_14, false),
                agreed.getOrDefault(ConsentType.TERMS, false),
                agreed.getOrDefault(ConsentType.SENSITIVE_HEALTH, false),
                agreed.getOrDefault(ConsentType.ANALYTICS, false));
    }
}
