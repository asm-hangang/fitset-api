package com.fitset.admin.auth.repository;

import com.fitset.admin.auth.domain.AdminAccount;
import com.fitset.global.error.ClientErrorCode;
import com.fitset.global.error.FitsetClientErrorException;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AdminAccountRepository extends JpaRepository<AdminAccount, UUID> {

    default AdminAccount getById(UUID id) {
        return findById(id)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.ADMIN_NOT_FOUND));
    }

    List<AdminAccount> findAllByIdIn(Collection<UUID> ids);

    Optional<AdminAccount> findByLoginId(String loginId);

    default AdminAccount getByLoginId(String loginId) {
        return findByLoginId(loginId)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.ADMIN_LOGIN_FAILED));
    }
}
