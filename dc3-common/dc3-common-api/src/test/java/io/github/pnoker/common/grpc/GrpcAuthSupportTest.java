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

import java.time.Instant;
import org.junit.jupiter.api.Test;

class GrpcAuthSupportTest {

    private static final String ROOT = "test-root-key";
    private static final String METHOD = "dc3.driver.DriverApi/Register";

    @Test
    void driverCredentialIsTenantScoped() {
        String first = GrpcAuthSupport.driverCredential(ROOT, "tenant-a");
        String second = GrpcAuthSupport.driverCredential(ROOT, "tenant-b");

        assertThat(first).isNotEqualTo(second);
        assertThat(GrpcAuthSupport.driverCredential(ROOT, "tenant-a")).isEqualTo(first);
    }

    @Test
    void signatureRejectsTenantMethodAndTimestampTampering() {
        String credential = GrpcAuthSupport.driverCredential(ROOT, "tenant-a");
        String timestamp = Instant.now().toString();
        String signature =
                GrpcAuthSupport.sign(credential, METHOD, GrpcAuthSupport.DRIVER_SERVICE, "tenant-a", timestamp);

        assertThat(GrpcAuthSupport.verify(
                        credential, METHOD, GrpcAuthSupport.DRIVER_SERVICE, "tenant-a", timestamp, signature))
                .isTrue();
        assertThat(GrpcAuthSupport.verify(
                        credential, METHOD, GrpcAuthSupport.DRIVER_SERVICE, "tenant-b", timestamp, signature))
                .isFalse();
        assertThat(GrpcAuthSupport.verify(
                        credential, "other.Method", GrpcAuthSupport.DRIVER_SERVICE, "tenant-a", timestamp, signature))
                .isFalse();
        assertThat(GrpcAuthSupport.verify(
                        credential,
                        METHOD,
                        GrpcAuthSupport.DRIVER_SERVICE,
                        "tenant-a",
                        Instant.now().minusSeconds(3600).toString(),
                        signature))
                .isFalse();
    }
}
