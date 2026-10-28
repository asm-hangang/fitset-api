package com.fitset.core.domain.auth.admin;

import com.fitset.core.domain.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.jspecify.annotations.Nullable;

@Entity
@Table(name = "admin_access_log")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AdminAccessLog extends BaseEntity {

    private static final int MAX_URI_LENGTH = 500;

    @Column(name = "admin_id", nullable = false)
    private UUID adminId;

    @Column(nullable = false, length = 10)
    private String method;

    @Column(nullable = false, length = MAX_URI_LENGTH)
    private String uri;

    @Column(nullable = false)
    private int status;

    @Column(name = "ip_address", length = 45)
    private @Nullable String ipAddress;

    public AdminAccessLog(UUID adminId, String method, String uri, int status, @Nullable String ipAddress) {
        this.adminId = adminId;
        this.method = method;
        this.uri = uri.length() > MAX_URI_LENGTH ? uri.substring(0, MAX_URI_LENGTH) : uri;
        this.status = status;
        this.ipAddress = ipAddress;
    }
}
