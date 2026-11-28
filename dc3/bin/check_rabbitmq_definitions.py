#!/usr/bin/env python3
"""Validate the RabbitMQ service-user and tenant-topic ACL contract."""

from __future__ import annotations

import json
import re
import sys
from pathlib import Path
from typing import Any

ROOT = Path(__file__).resolve().parents[2]
DEFINITIONS = ROOT / "dc3" / "dependencies" / "rabbitmq" / "definitions.json"

SERVICE_USERS = {
    "manager": "@RABBITMQ_MANAGER_USERNAME@",
    "data": "@RABBITMQ_DATA_USERNAME@",
    "driver": "@RABBITMQ_DRIVER_USERNAME@",
    "single": "@RABBITMQ_SINGLE_USERNAME@",
}

DRIVER_READ_EXCHANGES = {
    "dc3.e.command": r"^dc3\.r\.command\.[0-9]+\..*$",
    "dc3.e.point_command": r"^dc3\.r\.point_command\.[0-9]+\..*$",
    "dc3.e.metadata": r"^dc3\.r\.metadata\.driver\.[0-9]+\..*$",
}

DRIVER_WRITE_EXCHANGES = {
    "dc3.e.command": r"^$",
    "dc3.e.point_command": r"^$",
    "dc3.e.metadata": r"^$",
    "dc3.e.state": r"^dc3\.r\.state\.(driver|device)\.[0-9]+\..*$",
    "dc3.e.alarm": r"^dc3\.r\.alarm\.(driver|device)\.[0-9]+\..*$",
    "dc3.e.value": r"^dc3\.r\.value\.point\.[0-9]+\..*$",
    "dc3.e.event": r"^dc3\.r\.event\.[0-9]+\..*$",
    "dc3.e.command_result": r"^dc3\.r\.command_result\.[0-9]+\..*$",
    "dc3.e.point_command_result": r"^dc3\.r\.point_command_result\.[0-9]+\..*$",
}

MANAGER_EXCHANGES = {
    "dc3.e.metadata": r"^dc3\.r\.metadata\.driver\.[0-9]+\..*$",
}

DATA_EXCHANGES = {
    "dc3.e.command": r"^dc3\.r\.command\.[0-9]+\..*$",
    "dc3.e.point_command": r"^dc3\.r\.point_command\.[0-9]+\..*$",
}


def fail(message: str) -> None:
    print(f"RabbitMQ definitions check failed: {message}", file=sys.stderr)


def topic_permissions(definitions: dict[str, Any], user: str) -> dict[str, dict[str, str]]:
    return {
        item["exchange"]: item
        for item in definitions.get("topic_permissions", [])
        if item.get("user") == user
    }


def check_topic_rules(
    rules: dict[str, dict[str, str]], expected: dict[str, str], field: str, user: str
) -> list[str]:
    errors: list[str] = []
    for exchange, pattern in expected.items():
        rule = rules.get(exchange)
        if rule is None:
            errors.append(f"{user} has no topic permission for {exchange}")
            continue
        actual = rule.get(field, "")
        if actual != pattern:
            errors.append(f"{user} {field} permission for {exchange} is {actual!r}, expected {pattern!r}")
    return errors


def main() -> int:
    try:
        definitions = json.loads(DEFINITIONS.read_text(encoding="utf-8"))
    except (OSError, json.JSONDecodeError) as error:
        fail(str(error))
        return 1

    users = {item.get("name"): item for item in definitions.get("users", [])}
    errors: list[str] = []

    for role, user in SERVICE_USERS.items():
        if user not in users:
            errors.append(f"{role} user placeholder {user} is missing")
            continue
        if "administrator" in users[user].get("tags", []):
            errors.append(f"{role} user must not be a RabbitMQ administrator")

    permissions = {
        (item.get("user"), item.get("vhost")): item
        for item in definitions.get("permissions", [])
    }
    vhost = "@RABBITMQ_DEFAULT_VHOST@"
    for role, user in SERVICE_USERS.items():
        rule = permissions.get((user, vhost))
        if rule is None:
            errors.append(f"{role} user has no vhost permissions")
            continue
        for field in ("configure", "write", "read"):
            pattern = rule.get(field, "")
            if not pattern or pattern == ".*":
                errors.append(f"{role} user has unrestricted {field} permission")

    manager_rules = topic_permissions(definitions, SERVICE_USERS["manager"])
    data_rules = topic_permissions(definitions, SERVICE_USERS["data"])
    driver_rules = topic_permissions(definitions, SERVICE_USERS["driver"])
    single_rules = topic_permissions(definitions, SERVICE_USERS["single"])

    errors.extend(check_topic_rules(manager_rules, MANAGER_EXCHANGES, "write", "manager"))
    errors.extend(check_topic_rules(data_rules, DATA_EXCHANGES, "write", "data"))
    errors.extend(check_topic_rules(driver_rules, DRIVER_READ_EXCHANGES, "read", "driver"))
    errors.extend(check_topic_rules(driver_rules, DRIVER_WRITE_EXCHANGES, "write", "driver"))

    expected_single = {
        **MANAGER_EXCHANGES,
        **DATA_EXCHANGES,
        **{key: value for key, value in DRIVER_WRITE_EXCHANGES.items() if value != r"^$"},
    }
    errors.extend(check_topic_rules(single_rules, expected_single, "write", "single"))

    tenant_pattern = re.compile(r"\[0-9\]\+")
    for item in definitions.get("topic_permissions", []):
        user = item.get("user", "")
        if user not in SERVICE_USERS.values():
            continue
        for field in ("write", "read"):
            pattern = item.get(field, "")
            if pattern == r"^$":
                continue
            if field == "read" and user == SERVICE_USERS["single"] and pattern == r".*":
                continue
            if not tenant_pattern.search(pattern):
                errors.append(f"{user} {field} permission for {item.get('exchange')} has no tenant segment")

    if errors:
        for error in errors:
            print(f"- {error}", file=sys.stderr)
        return 1

    print(
        "RabbitMQ definitions check passed: "
        f"serviceUsers={len(SERVICE_USERS)}, topicRules={len(definitions.get('topic_permissions', []))}"
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
