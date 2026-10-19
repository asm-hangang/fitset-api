package com.fitset.auth.repository;

import com.fitset.auth.domain.AdminAccount;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface AdminAccountRepository extends Repository<AdminAccount, UUID> {

    Optional<AdminAccount> findById(UUID id);

    Optional<AdminAccount> findByLoginId(String loginId);
}
