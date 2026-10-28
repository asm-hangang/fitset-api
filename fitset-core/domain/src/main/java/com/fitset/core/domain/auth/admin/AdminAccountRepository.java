package com.fitset.core.domain.auth.admin;

import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface AdminAccountRepository extends Repository<AdminAccount, UUID> {

    Optional<AdminAccount> findById(UUID id);

    default AdminAccount getById(UUID id) {
        return findById(id)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.ADMIN_NOT_FOUND));
    }

    Optional<AdminAccount> findByLoginId(String loginId);

    default AdminAccount getByLoginId(String loginId) {
        return findByLoginId(loginId)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.ADMIN_LOGIN_FAILED));
    }
}
