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

import static org.mockito.Mockito.when;

import io.github.pnoker.common.facade.api.TenantFacade;
import io.github.pnoker.common.facade.entity.bo.FacadeTenantBO;
import io.github.pnoker.common.grpc.GrpcAuthContext;
import io.grpc.Context;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

@ExtendWith(MockitoExtension.class)
class DriverGrpcTenantGuardTest {

    @Mock
    private TenantFacade tenantFacade;

    @Test
    void registrationRejectsTenantCodeTampering() throws Exception {
        DriverGrpcTenantGuard guard = new DriverGrpcTenantGuard(tenantFacade);

        StepVerifier.create(GrpcAuthContext.withTenantCode(Context.current(), "tenant-a")
                        .call(() -> guard.requireTenantCode("tenant-b")))
                .expectErrorMatches(error -> error instanceof StatusRuntimeException status
                        && status.getStatus().getCode() == Status.Code.PERMISSION_DENIED)
                .verify();
    }

    @Test
    void requestRejectsNumericTenantTampering() throws Exception {
        FacadeTenantBO tenant = new FacadeTenantBO();
        tenant.setId(7L);
        when(tenantFacade.getByCode("tenant-a")).thenReturn(Mono.just(tenant));
        DriverGrpcTenantGuard guard = new DriverGrpcTenantGuard(tenantFacade);

        StepVerifier.create(GrpcAuthContext.withTenantCode(Context.current(), "tenant-a")
                        .call(() -> guard.requireTenantId(8L)))
                .expectErrorMatches(error -> error instanceof StatusRuntimeException status
                        && status.getStatus().getCode() == Status.Code.PERMISSION_DENIED)
                .verify();
    }

    @Test
    void requestAcceptsMatchingAuthenticatedTenant() throws Exception {
        FacadeTenantBO tenant = new FacadeTenantBO();
        tenant.setId(7L);
        when(tenantFacade.getByCode("tenant-a")).thenReturn(Mono.just(tenant));
        DriverGrpcTenantGuard guard = new DriverGrpcTenantGuard(tenantFacade);

        StepVerifier.create(GrpcAuthContext.withTenantCode(Context.current(), "tenant-a")
                        .call(() -> guard.requireTenantId(7L)))
                .verifyComplete();
    }

    @Test
    void centerCallWithoutDriverTenantIsNotConfusedWithDriverCall() {
        DriverGrpcTenantGuard guard = new DriverGrpcTenantGuard(tenantFacade);

        StepVerifier.create(guard.requireTenantId(7L))
                .expectErrorMatches(error -> error instanceof StatusRuntimeException status
                        && status.getStatus().getCode() == Status.Code.UNAUTHENTICATED)
                .verify();
    }
}
