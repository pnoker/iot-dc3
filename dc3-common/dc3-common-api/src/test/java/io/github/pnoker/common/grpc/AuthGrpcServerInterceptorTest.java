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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.github.pnoker.common.utils.HmacAuthSigner;
import io.grpc.Metadata;
import io.grpc.MethodDescriptor;
import io.grpc.ServerCall;
import io.grpc.ServerCallHandler;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AuthGrpcServerInterceptorTest {

    private static final String METHOD = "dc3.driver.DriverApi/Register";
    private static final String CENTER_SECRET = "center-secret";
    private static final String DRIVER_SECRET = "driver-secret";

    @Mock
    private ServerCall<String, String> call;

    @Mock
    private ServerCallHandler<String, String> next;

    @Mock
    private MethodDescriptor<String, String> methodDescriptor;

    @Mock
    private ServerCall.Listener<String> listener;

    @Mock
    private DriverCredentialProvider credentialProvider;

    @BeforeEach
    void setUp() {
        lenient().when(call.getMethodDescriptor()).thenReturn(methodDescriptor);
        lenient().when(methodDescriptor.getFullMethodName()).thenReturn(METHOD);
    }

    @Test
    void anonymousCallIsRejectedBeforeServiceInvocation() {
        interceptor().interceptCall(call, new Metadata(), next);

        verify(call).close(any(), any());
        verify(next, never()).startCall(any(), any());
    }

    @Test
    void validCenterSignatureIsAccepted() {
        String timestamp = Instant.now().toString();
        Metadata headers = new Metadata();
        headers.put(GrpcAuthMetadata.SERVICE, "dc3-center-manager");
        headers.put(GrpcAuthMetadata.TIMESTAMP, timestamp);
        headers.put(
                GrpcAuthMetadata.SIGNATURE,
                new HmacAuthSigner(CENTER_SECRET)
                        .sign(GrpcAuthSupport.payloadForCenter(METHOD, "dc3-center-manager", timestamp)));
        when(next.startCall(call, headers)).thenReturn(listener);

        interceptor().interceptCall(call, headers, next);

        verify(next).startCall(call, headers);
        verify(call, never()).close(any(), any());
    }

    @Test
    void validDriverSignaturePublishesVerifiedTenantContext() {
        String timestamp = Instant.now().toString();
        Metadata headers = new Metadata();
        headers.put(GrpcAuthMetadata.SERVICE, GrpcAuthSupport.DRIVER_SERVICE);
        headers.put(GrpcAuthMetadata.TENANT, "tenant-a");
        headers.put(GrpcAuthMetadata.TIMESTAMP, timestamp);
        headers.put(
                GrpcAuthMetadata.SIGNATURE,
                GrpcAuthSupport.sign(DRIVER_SECRET, METHOD, GrpcAuthSupport.DRIVER_SERVICE, "tenant-a", timestamp));
        when(credentialProvider.credentialForTenant("tenant-a")).thenReturn(DRIVER_SECRET);
        when(next.startCall(call, headers)).thenAnswer(invocation -> {
            assertThat(GrpcAuthContext.currentTenantCode()).isEqualTo("tenant-a");
            return listener;
        });

        interceptor().interceptCall(call, headers, next);

        verify(next).startCall(call, headers);
        verify(call, never()).close(any(), any());
    }

    @Test
    void invalidDriverSignatureIsRejected() {
        Metadata headers = new Metadata();
        headers.put(GrpcAuthMetadata.SERVICE, GrpcAuthSupport.DRIVER_SERVICE);
        headers.put(GrpcAuthMetadata.TENANT, "tenant-a");
        headers.put(GrpcAuthMetadata.TIMESTAMP, Instant.now().toString());
        headers.put(GrpcAuthMetadata.SIGNATURE, "invalid");
        when(credentialProvider.credentialForTenant("tenant-a")).thenReturn(DRIVER_SECRET);

        interceptor().interceptCall(call, headers, next);

        verify(call).close(any(), any());
        verify(next, never()).startCall(any(), any());
    }

    private AuthGrpcServerInterceptor interceptor() {
        return new AuthGrpcServerInterceptor(new HmacAuthSigner(CENTER_SECRET), credentialProvider);
    }
}
