# DC3 MQ RabbitMQ

`dc3-mq-rabbitmq` adapts the broker-neutral port to RabbitMQ. Exchange and queue names keep the legacy
`dc3.*` families and the optional `dc3.rabbit.tag` prefix, while driver-owned routing keys and queues add a numeric
tenant segment. That keeps a compromised driver from binding to another tenant's command stream.

## Activation

Active when `dc3.mq.type=rabbitmq` — the default (`matchIfMissing = true`).

## Key types

| Type                                                    | Role                                                                    |
|---------------------------------------------------------|-------------------------------------------------------------------------|
| `RabbitMqAdapter`                                       | `BrokerAdapter` implementation (exchanges, queues, listeners, confirms) |
| `RabbitNames` / `RabbitTopology`                        | canonical exchange/queue/routing names and bindings                     |
| `SubscriptionSpec.tenantId`                             | per-listener tenant scope used by queue and binding isolation           |
| `RabbitAcknowledgment`                                  | publisher-confirm handling                                              |
| `ActiveRabbitProfileConfig` / `RabbitEnvironmentConfig` | profile wiring and environment defaults                                 |

## Configuration

Shared connection defaults live in `application-rabbitmq.yml`; runtime addresses use the standard
`spring.rabbitmq.*` properties. The optional `dc3.rabbit.tag` system property prefixes exchange, queue, and routing
names for isolated environments.
RabbitMQ is provisioned with manager/data/driver/single service users in `dc3/dependencies/rabbitmq/definitions.json`;
topic ACLs require a numeric tenant segment on driver command and metadata routing keys.

Adapter tuning is bound by `RabbitMqAdapterProperties`:

| Property                             | Default  | Meaning                                                       |
|--------------------------------------|---------:|---------------------------------------------------------------|
| `dc3.mq.rabbit.queue-expires-millis` | `300000`  | Removes unused per-node command queues after pod churn        |

## Dependencies

`dc3-mq-core`, `spring-boot-starter-amqp`, `dc3-common-constant`, `dc3-common-public`.

## Build Instructions

```bash
mvn -s .mvn/settings.xml -pl dc3-mq/dc3-mq-rabbitmq -am package
```

## Testing

`RabbitNamesTest` covers tenant-scoped routing and queue names. End-to-end behaviour is verified by
`RabbitMqContractIT` in `dc3-mq-tck`, and the definitions gate is `dc3/bin/check_rabbitmq_definitions.py`.

## Related Modules

- `dc3-mq` — broker-neutral port family
- `dc3-mq-tck` — contract suite
