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

import lombok.RequiredArgsConstructor;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/** Resolves tenant-scoped driver credentials without exposing the platform root key to drivers. */
@Component
@RequiredArgsConstructor
public class DriverCredentialProvider {

    private final Environment environment;

    /** Resolve the configured credential for a driver, or derive it on the manager server. */
    public String credentialForTenant(String tenantCode) {
        String currentTenant = environment.getProperty(GrpcAuthSupport.DRIVER_TENANT_PROPERTY);
        String configured = environment.getProperty(GrpcAuthSupport.DRIVER_CREDENTIAL_ENV);
        if (tenantCode != null && tenantCode.equals(currentTenant) && configured != null && !configured.isBlank()) {
            return configured;
        }
        String rootKey = environment.getProperty("DC3_SECURITY_KEY", environment.getProperty("dc3.security.key"));
        return GrpcAuthSupport.driverCredential(rootKey, tenantCode);
    }
}
