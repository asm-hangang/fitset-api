package com.fitset.core.domain.fixture.auth;

import com.fitset.core.domain.auth.admin.AdminAccount;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

public final class AdminAccountFixture {

    public static final String LOGIN_ID = "operator";
    public static final String PASSWORD = "correct-horse-battery";
    public static final String NAME = "운영자";
    public static final PasswordEncoder PASSWORD_ENCODER = new BCryptPasswordEncoder(4);

    private AdminAccountFixture() {}

    public static AdminAccount admin() {
        return new AdminAccount(LOGIN_ID, PASSWORD_ENCODER.encode(PASSWORD), NAME);
    }
}
