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

import io.grpc.Metadata;

/** Canonical metadata keys for authenticated gRPC calls. */
public final class GrpcAuthMetadata {

    public static final Metadata.Key<String> SERVICE =
            Metadata.Key.of("x-dc3-service", Metadata.ASCII_STRING_MARSHALLER);
    public static final Metadata.Key<String> TENANT = Metadata.Key.of("x-dc3-tenant", Metadata.ASCII_STRING_MARSHALLER);
    public static final Metadata.Key<String> TIMESTAMP =
            Metadata.Key.of("x-dc3-timestamp", Metadata.ASCII_STRING_MARSHALLER);
    public static final Metadata.Key<String> SIGNATURE =
            Metadata.Key.of("x-dc3-sign", Metadata.ASCII_STRING_MARSHALLER);

    private GrpcAuthMetadata() {
        throw new IllegalStateException("Utility class");
    }
}
