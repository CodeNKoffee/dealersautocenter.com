package com.dealersauto.inventory.shared.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.FORBIDDEN)
public class CrossTenantAccessException extends RuntimeException {
    public CrossTenantAccessException() {
        super("Access to a resource belonging to a different tenant is not allowed.");
    }
    public CrossTenantAccessException(String msg) { super(msg); }
}
