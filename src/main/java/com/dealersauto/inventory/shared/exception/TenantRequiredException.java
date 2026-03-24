package com.dealersauto.inventory.shared.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.BAD_REQUEST)
public class TenantRequiredException extends RuntimeException {
    public TenantRequiredException() {
        super("Missing required header: X-Tenant-Id");
    }
}
