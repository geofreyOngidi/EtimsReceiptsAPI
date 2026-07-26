package com.taxscanner.api.util;

import com.taxscanner.api.entity.TsUserAccount;

/**
 * Translates between the DB's owner/delegate vocabulary (shared with the
 * WhatsApp bot) and the web API contract's owner/manager vocabulary. Keep
 * this the ONLY place that does this translation.
 */
public final class RoleMapper {

    private RoleMapper() {}

    public static String toApiRole(String dbRole) {
        return TsUserAccount.ROLE_OWNER.equals(dbRole) ? "owner" : "manager";
    }
}
