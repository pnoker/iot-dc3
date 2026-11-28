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
package io.github.pnoker.common.mq.rabbit;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class RabbitNamesTest {

    @Test
    void routingKeysIncludeTenantSegment() {
        assertThat(RabbitNames.routingCommand(42L, "driver.node")).isEqualTo("dc3.r.command.42.driver.node");
        assertThat(RabbitNames.routingPointCommand(42L, "driver.node")).isEqualTo("dc3.r.point_command.42.driver.node");
        assertThat(RabbitNames.routingDriverMetadata(42L, "driver")).isEqualTo("dc3.r.metadata.driver.42.driver");
    }

    @Test
    void driverQueueNamesIncludeTenantSegment() {
        assertThat(RabbitNames.queueCommand(42L, "client")).isEqualTo("dc3.q.command.42.client");
        assertThat(RabbitNames.queuePointCommand(42L, "client")).isEqualTo("dc3.q.point_command.42.client");
        assertThat(RabbitNames.queueDriverMetadata(42L, "client")).isEqualTo("dc3.q.metadata.driver.42.client");
    }
}
