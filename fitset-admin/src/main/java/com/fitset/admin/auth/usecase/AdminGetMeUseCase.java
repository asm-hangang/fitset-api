package com.fitset.admin.auth.usecase;

import com.fitset.core.domain.auth.AdminAccount;
import com.fitset.core.domain.auth.repository.AdminAccountRepository;
import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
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

        static Output of(AdminAccount admin) {
            return new Output(admin.getId(), admin.getLoginId(), admin.getName());
        }
    }

    public Output execute(Input input) {
        return Output.of(adminAccountRepository.findById(input.adminId())
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.ADMIN_NOT_FOUND)));
    }
}
