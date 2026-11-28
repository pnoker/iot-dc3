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
package io.github.pnoker.common.mq.core;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.github.pnoker.common.constant.mq.MqTopic;
import io.github.pnoker.common.mq.MqHeaders;
import io.github.pnoker.common.mq.message.MqMessage;
import io.github.pnoker.common.mq.message.WireMqMessage;
import org.junit.jupiter.api.Test;

class EnvelopeCodecTest {

    @Test
    void stampsTenantHeaderFromRecordPayload() {
        WireMqMessage wire = EnvelopeCodec.prepare(MqMessage.of(MqTopic.COMMAND, "driver.node", new Payload(42L)));

        assertThat(wire.headers()).containsEntry(MqHeaders.TENANT_ID, "42");
    }

    @Test
    void stampsTenantHeaderFromGetterPayload() {
        WireMqMessage wire = EnvelopeCodec.prepare(MqMessage.of(MqTopic.EVENT, "driver", new GetterPayload(7L)));

        assertThat(wire.headers()).containsEntry(MqHeaders.TENANT_ID, "7");
    }

    @Test
    void rejectsConflictingTenantHeader() {
        MqMessage message = MqMessage.builder()
                .topic(MqTopic.COMMAND)
                .partitionKey("driver.node")
                .payload(new Payload(42L))
                .header(MqHeaders.TENANT_ID, "43")
                .build();

        assertThatThrownBy(() -> EnvelopeCodec.prepare(message))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("conflicts");
    }

    @Test
    void leavesNonTenantPayloadWithoutTenantHeader() {
        WireMqMessage wire = EnvelopeCodec.prepare(MqMessage.of(MqTopic.EVENT, "driver", new Object()));

        assertThat(wire.headers()).doesNotContainKey(MqHeaders.TENANT_ID);
    }

    private record Payload(Long tenantId) {}

    private static final class GetterPayload {
        private final Long tenantId;

        private GetterPayload(Long tenantId) {
            this.tenantId = tenantId;
        }

        private Long getTenantId() {
            return tenantId;
        }
    }
}
