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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

class DriverCredentialProviderTest {

    @Test
    void driverUsesOnlyItsConfiguredTenantCredential() {
        MockEnvironment environment = new MockEnvironment()
                .withProperty(GrpcAuthSupport.DRIVER_TENANT_PROPERTY, "tenant-a")
                .withProperty(GrpcAuthSupport.DRIVER_CREDENTIAL_ENV, "configured-secret");

        assertThat(new DriverCredentialProvider(environment).credentialForTenant("tenant-a"))
                .isEqualTo("configured-secret");
    }

    @Test
    void serverDerivesCredentialWithoutSharingRootWithDriver() {
        MockEnvironment environment = new MockEnvironment().withProperty("DC3_SECURITY_KEY", "test-root");

        assertThat(new DriverCredentialProvider(environment).credentialForTenant("tenant-a"))
                .isEqualTo(GrpcAuthSupport.driverCredential("test-root", "tenant-a"));
    }

    @Test
    void missingCredentialAndRootFailsClosed() {
        MockEnvironment environment =
                new MockEnvironment().withProperty(GrpcAuthSupport.DRIVER_TENANT_PROPERTY, "tenant-a");

        assertThatThrownBy(() -> new DriverCredentialProvider(environment).credentialForTenant("tenant-a"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
