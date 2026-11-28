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
package io.github.pnoker.common.security;

import static org.mockito.Mockito.when;

import io.github.pnoker.common.constant.common.RequestConstant;
import io.github.pnoker.common.entity.common.RequestHeader;
import io.github.pnoker.common.utils.HmacAuthSigner;
import io.github.pnoker.common.utils.JsonUtil;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

@ExtendWith(MockitoExtension.class)
class GatewayJwtConverterTest {

    @Mock
    private PermissionProvider permissionProvider;

    @Test
    void unsignedPrincipalIsRejectedWhenSignerIsDisabled() {
        String principal = principalJson();
        MockServerWebExchange exchange = exchange(principal, null);

        StepVerifier.create(new GatewayJwtConverter(new HmacAuthSigner(null), permissionProvider).convert(exchange))
                .verifyComplete();
    }

    @Test
    void signedPrincipalIsAccepted() {
        HmacAuthSigner signer = new HmacAuthSigner("test-secret");
        String principal = principalJson();
        when(permissionProvider.listPermissionCodes(7L, 9L)).thenReturn(Mono.just(Set.of("tenant:update")));

        StepVerifier.create(new GatewayJwtConverter(signer, permissionProvider)
                        .convert(exchange(principal, signer.sign(principal))))
                .expectNextMatches(authentication -> authentication instanceof GatewayAuthenticationToken token
                        && token.getTenantId().equals(7L)
                        && token.getPrincipalId().equals(9L))
                .verifyComplete();
    }

    private static String principalJson() {
        RequestHeader.PrincipalHeader principal = new RequestHeader.PrincipalHeader();
        principal.setPrincipalId(9L);
        principal.setTenantId(7L);
        return JsonUtil.toJsonString(principal);
    }

    private static MockServerWebExchange exchange(String principal, String signature) {
        MockServerHttpRequest.BaseBuilder<?> request =
                MockServerHttpRequest.post("/tenant/update").header(RequestConstant.Header.X_AUTH_PRINCIPAL, principal);
        if (signature != null) {
            request.header(RequestConstant.Header.X_AUTH_SIGN, signature);
        }
        return MockServerWebExchange.from(request);
    }
}
