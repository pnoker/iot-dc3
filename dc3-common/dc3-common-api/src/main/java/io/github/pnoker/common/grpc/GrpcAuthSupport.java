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

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/** Signature and tenant-credential primitives shared by gRPC client and server interceptors. */
public final class GrpcAuthSupport {

    public static final String DRIVER_SERVICE = "driver";
    public static final String DRIVER_CREDENTIAL_ENV = "DC3_DRIVER_CREDENTIAL";
    public static final String DRIVER_TENANT_PROPERTY = "dc3.driver.tenant";
    public static final Duration MAX_SKEW = Duration.ofMinutes(5);
    private static final String CREDENTIAL_DOMAIN = "dc3-driver-credential-v1\n";
    private static final String HMAC_ALGORITHM = "HmacSHA256";

    private GrpcAuthSupport() {
        throw new IllegalStateException("Utility class");
    }

    /** Derive a tenant-scoped driver credential from the server-held platform root key. */
    public static String driverCredential(String rootKey, String tenantCode) {
        if (rootKey == null || rootKey.isBlank() || tenantCode == null || tenantCode.isBlank()) {
            throw new IllegalArgumentException("Driver credential root key and tenant code are required");
        }
        return hmac(rootKey, CREDENTIAL_DOMAIN + tenantCode);
    }

    /** Sign one gRPC invocation, binding its method, caller identity, tenant and timestamp. */
    public static String sign(
            String credential, String fullMethodName, String service, String tenantCode, String timestamp) {
        return hmac(credential, payload(fullMethodName, service, tenantCode, timestamp));
    }

    /** Verify a signature and its freshness without ever accepting a missing credential. */
    public static boolean verify(
            String credential,
            String fullMethodName,
            String service,
            String tenantCode,
            String timestamp,
            String signature) {
        if (!fresh(timestamp)) {
            return false;
        }
        String expected = hmac(credential, payload(fullMethodName, service, tenantCode, timestamp));
        return expected != null
                && signature != null
                && MessageDigest.isEqual(
                        expected.getBytes(StandardCharsets.UTF_8), signature.getBytes(StandardCharsets.UTF_8));
    }

    /** Build the signed payload for a trusted center-to-center invocation. */
    public static String payloadForCenter(String fullMethodName, String service, String timestamp) {
        return payload(fullMethodName, service, null, timestamp);
    }

    private static String payload(String fullMethodName, String service, String tenantCode, String timestamp) {
        return fullMethodName + '\n' + service + '\n' + nullToEmpty(tenantCode) + '\n' + timestamp;
    }

    private static boolean fresh(String timestamp) {
        try {
            return Duration.between(Instant.parse(timestamp), Instant.now())
                            .abs()
                            .compareTo(MAX_SKEW)
                    <= 0;
        } catch (RuntimeException error) {
            return false;
        }
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    private static String hmac(String credential, String payload) {
        if (credential == null || credential.isBlank()) {
            return null;
        }
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            mac.init(new SecretKeySpec(credential.getBytes(StandardCharsets.UTF_8), HMAC_ALGORITHM));
            return HexFormat.of().formatHex(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException error) {
            throw new IllegalStateException("Failed to compute gRPC credential signature", error);
        }
    }
}
