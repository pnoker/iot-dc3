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
import io.grpc.CallOptions;
import io.grpc.Channel;
import io.grpc.ClientCall;
import io.grpc.ClientInterceptor;
import io.grpc.ForwardingClientCall;
import io.grpc.Metadata;
import io.grpc.MethodDescriptor;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.core.env.Environment;
import org.springframework.grpc.client.GlobalClientInterceptor;
import org.springframework.stereotype.Component;

/** Attaches an authenticated center or tenant-scoped driver identity to every gRPC call. */
@Component
@GlobalClientInterceptor
@RequiredArgsConstructor
public class AuthGrpcClientInterceptor implements ClientInterceptor {

    private final HmacAuthSigner hmacAuthSigner;
    private final DriverCredentialProvider driverCredentialProvider;
    private final Environment environment;

    @Override
    public <ReqT, RespT> ClientCall<ReqT, RespT> interceptCall(
            MethodDescriptor<ReqT, RespT> method, CallOptions callOptions, Channel next) {
        String tenantCode = environment.getProperty(GrpcAuthSupport.DRIVER_TENANT_PROPERTY);
        boolean driver = tenantCode != null && !tenantCode.isBlank();
        String service =
                driver ? GrpcAuthSupport.DRIVER_SERVICE : environment.getProperty("spring.application.name", "unknown");
        String timestamp = Instant.now().toString();
        String credential = driver ? driverCredentialProvider.credentialForTenant(tenantCode) : null;
        String signature = driver
                ? GrpcAuthSupport.sign(credential, method.getFullMethodName(), service, tenantCode, timestamp)
                : hmacAuthSigner.sign(GrpcAuthSupport.payloadForCenter(method.getFullMethodName(), service, timestamp));

        return new ForwardingClientCall.SimpleForwardingClientCall<>(next.newCall(method, callOptions)) {
            @Override
            public void start(Listener<RespT> responseListener, Metadata headers) {
                headers.put(GrpcAuthMetadata.SERVICE, service);
                headers.put(GrpcAuthMetadata.TIMESTAMP, timestamp);
                if (signature != null) {
                    headers.put(GrpcAuthMetadata.SIGNATURE, signature);
                }
                if (driver) {
                    headers.put(GrpcAuthMetadata.TENANT, tenantCode);
                }
                super.start(responseListener, headers);
            }
        };
    }
}
