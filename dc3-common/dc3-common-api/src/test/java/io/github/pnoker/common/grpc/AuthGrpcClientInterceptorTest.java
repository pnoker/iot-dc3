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
import static org.mockito.Mockito.when;

import io.github.pnoker.common.utils.HmacAuthSigner;
import io.grpc.CallOptions;
import io.grpc.Channel;
import io.grpc.ClientCall;
import io.grpc.Metadata;
import io.grpc.MethodDescriptor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.env.Environment;

@ExtendWith(MockitoExtension.class)
class AuthGrpcClientInterceptorTest {

    private static final String METHOD = "dc3.driver.DriverApi/Register";

    @Mock
    private MethodDescriptor<String, String> methodDescriptor;

    @Mock
    private Channel channel;

    @Mock
    private ClientCall<String, String> clientCall;

    @Mock
    private ClientCall.Listener<String> listener;

    @Mock
    private DriverCredentialProvider credentialProvider;

    @Mock
    private Environment environment;

    @Test
    void centerCallCarriesVerifiableServiceSignature() {
        HmacAuthSigner signer = new HmacAuthSigner("center-secret");
        when(methodDescriptor.getFullMethodName()).thenReturn(METHOD);
        when(environment.getProperty(GrpcAuthSupport.DRIVER_TENANT_PROPERTY)).thenReturn(null);
        when(environment.getProperty("spring.application.name", "unknown")).thenReturn("dc3-center-manager");
        when(channel.newCall(methodDescriptor, CallOptions.DEFAULT)).thenReturn(clientCall);

        Metadata headers = new Metadata();
        new AuthGrpcClientInterceptor(signer, credentialProvider, environment)
                .interceptCall(methodDescriptor, CallOptions.DEFAULT, channel)
                .start(listener, headers);

        assertThat(headers.get(GrpcAuthMetadata.SERVICE)).isEqualTo("dc3-center-manager");
        assertThat(signer.verify(
                        GrpcAuthSupport.payloadForCenter(
                                METHOD, "dc3-center-manager", headers.get(GrpcAuthMetadata.TIMESTAMP)),
                        headers.get(GrpcAuthMetadata.SIGNATURE)))
                .isTrue();
    }

    @Test
    void driverCallCarriesTenantScopedSignature() {
        when(methodDescriptor.getFullMethodName()).thenReturn(METHOD);
        when(environment.getProperty(GrpcAuthSupport.DRIVER_TENANT_PROPERTY)).thenReturn("tenant-a");
        when(credentialProvider.credentialForTenant("tenant-a")).thenReturn("driver-secret");
        when(channel.newCall(methodDescriptor, CallOptions.DEFAULT)).thenReturn(clientCall);

        Metadata headers = new Metadata();
        new AuthGrpcClientInterceptor(new HmacAuthSigner(null), credentialProvider, environment)
                .interceptCall(methodDescriptor, CallOptions.DEFAULT, channel)
                .start(listener, headers);

        assertThat(headers.get(GrpcAuthMetadata.TENANT)).isEqualTo("tenant-a");
        assertThat(GrpcAuthSupport.verify(
                        "driver-secret",
                        METHOD,
                        GrpcAuthSupport.DRIVER_SERVICE,
                        "tenant-a",
                        headers.get(GrpcAuthMetadata.TIMESTAMP),
                        headers.get(GrpcAuthMetadata.SIGNATURE)))
                .isTrue();
    }
}
