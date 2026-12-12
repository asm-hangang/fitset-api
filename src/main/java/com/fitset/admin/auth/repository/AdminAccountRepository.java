package com.fitset.admin.auth.repository;

import com.fitset.admin.auth.domain.AdminAccount;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AdminAccountRepository extends JpaRepository<AdminAccount, UUID> {

    List<AdminAccount> findAllByIdIn(Collection<UUID> ids);

    Optional<AdminAccount> findByLoginId(String loginId);
}
