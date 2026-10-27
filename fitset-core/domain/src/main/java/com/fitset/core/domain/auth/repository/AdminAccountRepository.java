package com.fitset.core.domain.auth.repository;

import com.fitset.core.domain.auth.AdminAccount;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface AdminAccountRepository extends Repository<AdminAccount, UUID> {

    Optional<AdminAccount> findById(UUID id);

    Optional<AdminAccount> findByLoginId(String loginId);
}
