package com.fitset.admin.auth.usecase;

import com.fitset.core.domain.auth.admin.AdminAccount;
import com.fitset.core.domain.auth.admin.AdminAccountRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class AdminGetMeUseCase {

    private final AdminAccountRepository adminAccountRepository;

    public record Input(
            UUID adminId
    ) {
    }

    public record Output(
            UUID id,
            String loginId,
            String name
    ) {
    }

    @Transactional(readOnly = true)
    public Output execute(Input input) {
        AdminAccount admin = adminAccountRepository.getById(input.adminId());

        return new Output(admin.getId(), admin.getLoginId(), admin.getName());
    }
}
