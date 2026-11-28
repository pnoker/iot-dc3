#!/usr/bin/env python3

#
# Copyright 2016-present the IoT DC3 original author or authors.
#
# This program is free software: you can redistribute it and/or modify
# it under the terms of the GNU Affero General Public License as
# published by the Free Software Foundation, either version 3 of the
# License, or (at your option) any later version.
#
# This program is distributed in the hope that it will be useful,
# but WITHOUT ANY WARRANTY; without even the implied warranty of
# MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
#
# You should have received a copy of the GNU Affero General Public License
# along with this program. If not, see <https://www.gnu.org/licenses/>.
#

"""Derive the tenant-scoped credential expected by the driver gRPC interceptor."""

from __future__ import annotations

import hashlib
import hmac
import os
import sys


def main() -> int:
    if len(sys.argv) != 2 or not sys.argv[1].strip():
        print("Usage: DC3_SECURITY_KEY=<root-key> python3 dc3/bin/driver_credential.py <tenant-code>", file=sys.stderr)
        return 2
    root_key = os.environ.get("DC3_SECURITY_KEY", "")
    if not root_key.strip():
        print("DC3_SECURITY_KEY is required", file=sys.stderr)
        return 2
    tenant_code = sys.argv[1].strip()
    credential = hmac.new(
        root_key.encode("utf-8"),
        f"dc3-driver-credential-v1\n{tenant_code}".encode("utf-8"),
        hashlib.sha256,
    ).hexdigest()
    print(credential)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
