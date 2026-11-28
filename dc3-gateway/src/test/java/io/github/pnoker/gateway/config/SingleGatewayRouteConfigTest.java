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
package io.github.pnoker.gateway.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Method;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.route.RouteDefinition;

class SingleGatewayRouteConfigTest {

    @Test
    @SuppressWarnings("unchecked")
    void oauthRegistrationRequiresAuthenticatedPrincipal() throws Exception {
        Method method = SingleGatewayRouteConfig.class.getDeclaredMethod("buildDefinitions");
        method.setAccessible(true);
        List<RouteDefinition> routes = (List<RouteDefinition>) method.invoke(null);

        RouteDefinition registration = routes.stream()
                .filter(route -> "oauth_registration_route".equals(route.getId()))
                .findFirst()
                .orElseThrow();
        assertThat(registration.getFilters()).anyMatch(filter -> "Authentic".equals(filter.getName()));

        RouteDefinition metadata = routes.stream()
                .filter(route -> "oauth_metadata_route".equals(route.getId()))
                .findFirst()
                .orElseThrow();
        assertThat(metadata.getPredicates().getFirst().getArgs().values())
                .noneMatch(value -> value.contains("/oauth2/register"));
    }
}
