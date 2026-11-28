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
package io.github.pnoker.common.driver.grpc.client.config;

import io.github.pnoker.api.common.driver.DeviceApiGrpc;
import io.github.pnoker.api.common.driver.DriverApiGrpc;
import io.github.pnoker.api.common.driver.PointApiGrpc;
import io.github.pnoker.common.constant.service.ManagerConstant;
import io.github.pnoker.common.grpc.AuthGrpcClientInterceptor;
import io.github.pnoker.common.grpc.DriverCredentialProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.grpc.client.GrpcChannelFactory;

/**
 * Spring configuration for asynchronous gRPC calls from the driver SDK to manager
 * center.
 *
 * @author pnoker
 * @since 2016.10.1
 */
@Configuration
@Import({AuthGrpcClientInterceptor.class, DriverCredentialProvider.class})
public class DriverClientStubConfig {

    /** Create the driver SDK's blocking stub for the manager Driver API. */
    @Bean
    public DriverApiGrpc.DriverApiStub driverApiStub(GrpcChannelFactory channels) {
        return DriverApiGrpc.newStub(channels.createChannel(ManagerConstant.SERVICE_NAME));
    }

    /** Create the driver SDK's blocking stub for the manager Device API. */
    @Bean
    public DeviceApiGrpc.DeviceApiStub deviceApiStub(GrpcChannelFactory channels) {
        return DeviceApiGrpc.newStub(channels.createChannel(ManagerConstant.SERVICE_NAME));
    }

    /** Create the driver SDK's blocking stub for the manager Point API. */
    @Bean
    public PointApiGrpc.PointApiStub pointApiStub(GrpcChannelFactory channels) {
        return PointApiGrpc.newStub(channels.createChannel(ManagerConstant.SERVICE_NAME));
    }
}
