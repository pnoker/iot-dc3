/*
 * Copyright 2016-present the IoT DC3 original author or authors.
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as
 * published by the Free Software Foundation, either version 3 of the
 * License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package io.github.pnoker.common.grpc;

import io.grpc.Context;

/** Authenticated identity propagated from the gRPC transport to driver API services. */
public final class GrpcAuthContext {

    private static final Context.Key<String> TENANT_CODE = Context.key("dc3-verified-tenant-code");

    private GrpcAuthContext() {
        throw new IllegalStateException("Utility class");
    }

    /** Attach an authenticated tenant code to the current gRPC context. */
    public static Context withTenantCode(Context context, String tenantCode) {
        return context.withValue(TENANT_CODE, tenantCode);
    }

    /** Return the authenticated tenant code, or null for a trusted center-to-center call. */
    public static String currentTenantCode() {
        return TENANT_CODE.get();
    }
}
