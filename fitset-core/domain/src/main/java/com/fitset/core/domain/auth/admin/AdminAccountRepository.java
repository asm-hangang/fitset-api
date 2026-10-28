package com.fitset.core.domain.auth.admin;

import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AdminAccountRepository extends JpaRepository<AdminAccount, UUID> {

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
