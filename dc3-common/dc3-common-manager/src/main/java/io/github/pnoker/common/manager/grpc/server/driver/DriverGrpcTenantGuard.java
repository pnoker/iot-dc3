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
package io.github.pnoker.common.manager.grpc.server.driver;

import io.github.pnoker.common.facade.api.TenantFacade;
import io.github.pnoker.common.grpc.GrpcAuthContext;
import io.grpc.Status;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

/** Ensures the request selector matches the tenant authenticated by the gRPC interceptor. */
@Component
@RequiredArgsConstructor
public class DriverGrpcTenantGuard {

    private final TenantFacade tenantFacade;

    /** Require an exact match for registration's tenant-code selector. */
    public Mono<Void> requireTenantCode(String requestTenantCode) {
        String verified = GrpcAuthContext.currentTenantCode();
        if (verified == null || verified.isBlank()) {
            return Mono.error(Status.UNAUTHENTICATED
                    .withDescription("Driver tenant is not authenticated")
                    .asRuntimeException());
        }
        return Objects.equals(verified, requestTenantCode)
                ? Mono.empty()
                : Mono.error(Status.PERMISSION_DENIED
                        .withDescription("Driver tenant selector does not match credentials")
                        .asRuntimeException());
    }

    /** Resolve the verified code and require an exact match for a numeric tenant selector. */
    public Mono<Void> requireTenantId(Long requestTenantId) {
        String verified = GrpcAuthContext.currentTenantCode();
        if (verified == null || verified.isBlank()) {
            return Mono.error(Status.UNAUTHENTICATED
                    .withDescription("Driver tenant is not authenticated")
                    .asRuntimeException());
        }
        return tenantFacade
                .getByCode(verified)
                .switchIfEmpty(Mono.error(Status.UNAUTHENTICATED
                        .withDescription("Driver tenant is not active")
                        .asRuntimeException()))
                .flatMap(tenant -> Objects.equals(tenant.getId(), requestTenantId)
                        ? Mono.<Void>empty()
                        : Mono.error(Status.PERMISSION_DENIED
                                .withDescription("Driver tenant selector does not match credentials")
                                .asRuntimeException()));
    }
}
