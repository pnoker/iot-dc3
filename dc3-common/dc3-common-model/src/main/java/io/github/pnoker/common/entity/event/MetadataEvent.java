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
package io.github.pnoker.common.entity.event;

import io.github.pnoker.common.enums.MetadataOperateTypeEnum;
import io.github.pnoker.common.enums.MetadataTypeEnum;
import java.util.Collection;
import java.util.Collections;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.Getter;
import org.springframework.context.ApplicationEvent;

/**
 * Metadata-change event published to drivers so they refresh their cached configuration.
 *
 * @author zhangzi
 * @since 2016.10.1
 */
@Getter
public class MetadataEvent extends ApplicationEvent {

    private final Long id;

    private final Long tenantId;

    private final MetadataTypeEnum metadataType;

    private final MetadataOperateTypeEnum operateType;

    private final Set<String> targetServices;

    /** metadata event. */
    public MetadataEvent(
            Object source, Long tenantId, Long id, MetadataTypeEnum metadataType, MetadataOperateTypeEnum operateType) {
        this(source, tenantId, id, metadataType, operateType, Collections.emptySet());
    }

    /** metadata event. */
    public MetadataEvent(
            Object source,
            Long tenantId,
            Long id,
            MetadataTypeEnum metadataType,
            MetadataOperateTypeEnum operateType,
            Collection<String> targetServices) {
        super(source);
        if (tenantId == null || tenantId <= 0) {
            throw new IllegalArgumentException("Metadata event tenant must be a positive identifier");
        }
        this.tenantId = tenantId;
        this.id = id;
        this.metadataType = metadataType;
        this.operateType = operateType;
        this.targetServices = Objects.isNull(targetServices)
                ? Collections.emptySet()
                : targetServices.stream()
                        .filter(Objects::nonNull)
                        .filter(service -> !service.isBlank())
                        .collect(Collectors.toUnmodifiableSet());
    }
}
