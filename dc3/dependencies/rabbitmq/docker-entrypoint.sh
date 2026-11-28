#!/usr/bin/env bash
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
# MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
# GNU Affero General Public License for more details.
#
# You should have received a copy of the GNU Affero General Public License
# along with this program.  If not, see <https://www.gnu.org/licenses/>.
#

set -euo pipefail

: "${RABBITMQ_DEFAULT_VHOST:=${RABBITMQ_VIRTUAL_HOST:-dc3}}"
: "${RABBITMQ_DEFAULT_USER:=${RABBITMQ_USERNAME:-dc3}}"
: "${RABBITMQ_MQTT_EXCHANGE:=dc3.e.mqtt}"
: "${RABBITMQ_MANAGER_USERNAME:=dc3-manager}"
: "${RABBITMQ_DATA_USERNAME:=dc3-data}"
: "${RABBITMQ_DRIVER_USERNAME:=dc3-driver}"
: "${RABBITMQ_SINGLE_USERNAME:=dc3-single}"
: "${RABBITMQ_MANAGER_PASSWORD:=${RABBITMQ_DEFAULT_PASS}}"
: "${RABBITMQ_DATA_PASSWORD:=${RABBITMQ_DEFAULT_PASS}}"
: "${RABBITMQ_DRIVER_PASSWORD:=${RABBITMQ_DEFAULT_PASS}}"
: "${RABBITMQ_SINGLE_PASSWORD:=${RABBITMQ_DEFAULT_PASS}}"

if [ -z "${RABBITMQ_DEFAULT_PASS:-}" ]; then
	if [ -n "${RABBITMQ_PASSWORD:-}" ]; then
		RABBITMQ_DEFAULT_PASS="$RABBITMQ_PASSWORD"
	else
		echo "RABBITMQ_DEFAULT_PASS or RABBITMQ_PASSWORD must be set" >&2
		exit 1
	fi
fi

export RABBITMQ_DEFAULT_VHOST
export RABBITMQ_DEFAULT_USER
export RABBITMQ_DEFAULT_PASS
export RABBITMQ_MQTT_EXCHANGE
export RABBITMQ_MANAGER_USERNAME
export RABBITMQ_DATA_USERNAME
export RABBITMQ_DRIVER_USERNAME
export RABBITMQ_SINGLE_USERNAME
export RABBITMQ_MANAGER_PASSWORD
export RABBITMQ_DATA_PASSWORD
export RABBITMQ_DRIVER_PASSWORD
export RABBITMQ_SINGLE_PASSWORD

escape_sed_replacement() {
	printf '%s' "$1" | sed -e 's/[\/&]/\\&/g'
}

render_template() {
	local input="$1"
	local output="$2"
	local vhost user pass pass_hash exchange manager_hash data_hash driver_hash single_hash

	vhost="$(escape_sed_replacement "$RABBITMQ_DEFAULT_VHOST")"
	user="$(escape_sed_replacement "$RABBITMQ_DEFAULT_USER")"
	pass="$(escape_sed_replacement "$RABBITMQ_DEFAULT_PASS")"
	pass_hash="$(rabbitmqctl hash_password "$RABBITMQ_DEFAULT_PASS" | tail -n 1)"
	pass_hash="$(escape_sed_replacement "$pass_hash")"
	exchange="$(escape_sed_replacement "$RABBITMQ_MQTT_EXCHANGE")"
	manager_hash="$(rabbitmqctl hash_password "$RABBITMQ_MANAGER_PASSWORD" | tail -n 1)"
	data_hash="$(rabbitmqctl hash_password "$RABBITMQ_DATA_PASSWORD" | tail -n 1)"
	driver_hash="$(rabbitmqctl hash_password "$RABBITMQ_DRIVER_PASSWORD" | tail -n 1)"
	manager_hash="$(escape_sed_replacement "$manager_hash")"
	data_hash="$(escape_sed_replacement "$data_hash")"
	driver_hash="$(escape_sed_replacement "$driver_hash")"
	single_hash="$(rabbitmqctl hash_password "$RABBITMQ_SINGLE_PASSWORD" | tail -n 1)"
	single_hash="$(escape_sed_replacement "$single_hash")"

	sed \
		-e "s/@RABBITMQ_DEFAULT_VHOST@/${vhost}/g" \
		-e "s/@RABBITMQ_DEFAULT_USER@/${user}/g" \
		-e "s/@RABBITMQ_DEFAULT_PASS@/${pass}/g" \
		-e "s/@RABBITMQ_DEFAULT_PASS_HASH@/${pass_hash}/g" \
		-e "s/@RABBITMQ_MQTT_EXCHANGE@/${exchange}/g" \
		-e "s/@RABBITMQ_MANAGER_USERNAME@/$(escape_sed_replacement "$RABBITMQ_MANAGER_USERNAME")/g" \
		-e "s/@RABBITMQ_DATA_USERNAME@/$(escape_sed_replacement "$RABBITMQ_DATA_USERNAME")/g" \
		-e "s/@RABBITMQ_DRIVER_USERNAME@/$(escape_sed_replacement "$RABBITMQ_DRIVER_USERNAME")/g" \
		-e "s/@RABBITMQ_SINGLE_USERNAME@/$(escape_sed_replacement "$RABBITMQ_SINGLE_USERNAME")/g" \
		-e "s/@RABBITMQ_MANAGER_PASSWORD_HASH@/${manager_hash}/g" \
		-e "s/@RABBITMQ_DATA_PASSWORD_HASH@/${data_hash}/g" \
		-e "s/@RABBITMQ_DRIVER_PASSWORD_HASH@/${driver_hash}/g" \
		-e "s/@RABBITMQ_SINGLE_PASSWORD_HASH@/${single_hash}/g" \
		"$input" > "$output"
}

render_template /etc/rabbitmq/rabbitmq.conf.template /etc/rabbitmq/rabbitmq.conf
render_template /etc/rabbitmq/definitions.json.template /etc/rabbitmq/definitions.json

exec docker-entrypoint.sh "$@"
