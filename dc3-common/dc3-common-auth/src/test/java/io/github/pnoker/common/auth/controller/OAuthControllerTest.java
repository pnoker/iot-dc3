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
package io.github.pnoker.common.auth.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import io.github.pnoker.common.auth.biz.ReactiveOAuthMcpRuntimeService;
import io.github.pnoker.common.auth.entity.bo.OAuthClientRegistrationBO;
import io.github.pnoker.common.auth.entity.builder.OAuthClientBuilder;
import io.github.pnoker.common.auth.entity.vo.OAuthClientRegistrationRequestVO;
import io.github.pnoker.common.auth.entity.vo.OAuthClientRegistrationResponseVO;
import io.github.pnoker.common.entity.common.RequestHeader;
import io.github.pnoker.common.exception.UnAuthorizedException;
import io.github.pnoker.common.security.GatewayAuthenticationToken;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.core.context.SecurityContextImpl;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

@ExtendWith(MockitoExtension.class)
class OAuthControllerTest {

    @Mock
    private ReactiveOAuthMcpRuntimeService runtimeService;

    @Mock
    private OAuthClientBuilder clientBuilder;

    @Test
    void registrationUsesAuthenticatedSecurityContext() {
        OAuthController controller = new OAuthController(runtimeService, clientBuilder);
        OAuthClientRegistrationRequestVO request = new OAuthClientRegistrationRequestVO();
        OAuthClientRegistrationBO registration = new OAuthClientRegistrationBO();
        RequestHeader.PrincipalHeader principal = principal();
        OAuthClientRegistrationResponseVO registered =
                OAuthClientRegistrationResponseVO.builder().clientId("client-1").build();
        when(clientBuilder.isUnknownClientType(request)).thenReturn(false);
        when(clientBuilder.buildBOByRequestVO(request)).thenReturn(registration);
        when(runtimeService.registerClient(registration, principal)).thenReturn(Mono.just(registered));

        StepVerifier.create(controller
                        .register(request)
                        .contextWrite(ReactiveSecurityContextHolder.withSecurityContext(Mono.just(
                                new SecurityContextImpl(new GatewayAuthenticationToken(principal, Set.of()))))))
                .assertNext(response -> {
                    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
                    assertThat(response.getBody()).isSameAs(registered);
                })
                .verifyComplete();
        verify(runtimeService).registerClient(registration, principal);
    }

    @Test
    void anonymousRegistrationIsRejected() {
        OAuthController controller = new OAuthController(runtimeService, clientBuilder);
        OAuthClientRegistrationRequestVO request = new OAuthClientRegistrationRequestVO();
        when(clientBuilder.isUnknownClientType(request)).thenReturn(false);

        StepVerifier.create(controller.register(request))
                .expectError(UnAuthorizedException.class)
                .verify();
    }

    private static RequestHeader.PrincipalHeader principal() {
        RequestHeader.PrincipalHeader principal = new RequestHeader.PrincipalHeader();
        principal.setPrincipalId(9L);
        principal.setTenantId(7L);
        return principal;
    }
}
