package com.fitset.admin.dto;

import com.fitset.auth.domain.AdminAccount;
import java.util.UUID;

public record AdminResponse(
        UUID id,
        String loginId,
        String name
) {

    public static AdminResponse of(AdminAccount admin) {
        return new AdminResponse(admin.getId(), admin.getLoginId(), admin.getName());
    }
}
