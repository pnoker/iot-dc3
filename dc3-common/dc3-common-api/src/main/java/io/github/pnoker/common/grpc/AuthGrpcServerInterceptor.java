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

import io.github.pnoker.common.utils.HmacAuthSigner;
import io.grpc.Context;
import io.grpc.Metadata;
import io.grpc.ServerCall;
import io.grpc.ServerCallHandler;
import io.grpc.ServerInterceptor;
import io.grpc.Status;
import lombok.RequiredArgsConstructor;
import org.springframework.grpc.server.GlobalServerInterceptor;
import org.springframework.stereotype.Component;

/** Rejects anonymous gRPC calls and exposes verified driver identity to application services. */
@Component
@GlobalServerInterceptor
@RequiredArgsConstructor
public class AuthGrpcServerInterceptor implements ServerInterceptor {

    private final HmacAuthSigner hmacAuthSigner;
    private final DriverCredentialProvider driverCredentialProvider;

    @Override
    public <ReqT, RespT> ServerCall.Listener<ReqT> interceptCall(
            ServerCall<ReqT, RespT> call, Metadata headers, ServerCallHandler<ReqT, RespT> next) {
        String service = headers.get(GrpcAuthMetadata.SERVICE);
        String tenantCode = headers.get(GrpcAuthMetadata.TENANT);
        String timestamp = headers.get(GrpcAuthMetadata.TIMESTAMP);
        String signature = headers.get(GrpcAuthMetadata.SIGNATURE);
        boolean driver = GrpcAuthSupport.DRIVER_SERVICE.equals(service);
        boolean verified;
        try {
            if (service == null || service.isBlank() || (driver && (tenantCode == null || tenantCode.isBlank()))) {
                return unauthenticated(call);
            }
            verified = driver
                    ? GrpcAuthSupport.verify(
                            driverCredentialProvider.credentialForTenant(tenantCode),
                            call.getMethodDescriptor().getFullMethodName(),
                            service,
                            tenantCode,
                            timestamp,
                            signature)
                    : hmacAuthSigner.verify(
                            GrpcAuthSupport.payloadForCenter(
                                    call.getMethodDescriptor().getFullMethodName(), service, timestamp),
                            signature);
        } catch (RuntimeException error) {
            return unauthenticated(call);
        }
        if (!verified) {
            return unauthenticated(call);
        }
        if (driver) {
            Context context = GrpcAuthContext.withTenantCode(Context.current(), tenantCode);
            try {
                return context.call(() -> next.startCall(call, headers));
            } catch (RuntimeException error) {
                throw error;
            } catch (Exception error) {
                throw Status.INTERNAL
                        .withDescription("gRPC invocation failed")
                        .withCause(error)
                        .asRuntimeException();
            }
        }
        return next.startCall(call, headers);
    }

    private <ReqT, RespT> ServerCall.Listener<ReqT> unauthenticated(ServerCall<ReqT, RespT> call) {
        call.close(Status.UNAUTHENTICATED.withDescription("Valid gRPC credentials are required"), new Metadata());
        return new ServerCall.Listener<>() {};
    }
}
