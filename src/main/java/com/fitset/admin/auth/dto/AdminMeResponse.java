package com.fitset.admin.auth.dto;

import com.fitset.admin.auth.domain.AdminAccount;
import java.util.UUID;

public record AdminMeResponse(
        UUID id,
        String loginId,
        String name
) {

    public static AdminMeResponse from(AdminAccount admin) {
        return new AdminMeResponse(admin.getId(), admin.getLoginId(), admin.getName());
    }
}
