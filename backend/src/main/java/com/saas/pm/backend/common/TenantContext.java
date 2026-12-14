package com.saas.pm.backend.common;

import java.util.UUID;

/**
 * Thread-local holder for the current request's tenant context.
 * Populated by TenantFilter and cleared after every request.
 */
public final class TenantContext {

    private static final ThreadLocal<CurrentTenant> CURRENT = new ThreadLocal<>();

    private TenantContext() {
    }

    public static void set(CurrentTenant tenant) {
        CURRENT.set(tenant);
    }

    public static CurrentTenant get() {
        return CURRENT.get();
    }

    public static UUID organizationId() {
        CurrentTenant tenant = CURRENT.get();
        return tenant == null ? null : tenant.organizationId();
    }

    public static UUID userId() {
        CurrentTenant tenant = CURRENT.get();
        return tenant == null ? null : tenant.userId();
    }

    public static boolean hasOrganization() {
        return CURRENT.get() != null;
    }

    public static void clear() {
        CURRENT.remove();
    }
}
