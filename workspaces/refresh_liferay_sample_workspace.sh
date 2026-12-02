#!/usr/bin/env bash

set -o errexit
set -o nounset
set -o pipefail

cd "$(dirname "${BASH_SOURCE[0]}")"

function check_blade {
	BLADE_PATH=$(command -v blade || true)

	if [ -z "${BLADE_PATH}" ] && [ -e ~/jpm/bin/blade ]
	then
		BLADE_PATH=~/jpm/bin/blade
	fi

	if [ -z "${BLADE_PATH}" ] && [ -e ~/Library/PackageManager/bin/blade ]
	then
		BLADE_PATH=~/Library/PackageManager/bin/blade
	fi

	if [ -z "${BLADE_PATH}" ]
	then
		echo "Blade CLI is not available. To install Blade CLI, execute the following command:"
		echo ""

		echo "curl --location https://raw.githubusercontent.com/liferay/liferay-blade-cli/master/cli/installers/local | sh"

		exit 1
	fi
}

function main {
	check_blade

	refresh_liferay_sample_workspace
}

function refresh_liferay_sample_workspace {
	local product=$( \
		"${BLADE_PATH}" init --all --list | \
		grep '^dxp-' | \
		sort --reverse --version-sort | \
		head --lines=1)

	if [ -z "${product}" ]
	then
		echo "Unable to find a DXP product with Blade."

		exit 1
	fi

	_TEMP_DIR=$(mktemp --directory)

	trap 'rm --force --recursive "${_TEMP_DIR}"' EXIT

	(cd "${_TEMP_DIR}" && "${BLADE_PATH}" init --liferay-version "${product}")

	cp "${_TEMP_DIR}/gradlew" "${_TEMP_DIR}/gradlew.bat" liferay-sample-workspace

	rm --force --recursive liferay-sample-workspace/gradle

	cp --recursive "${_TEMP_DIR}/gradle" liferay-sample-workspace

	sed \
		--expression "s/^liferay\.workspace\.product=.*/liferay.workspace.product=${product}/" \
		--in-place \
		liferay-sample-workspace/gradle.properties

	rsync \
		--archive \
		--delete \
		../modules/test/playwright/core/ \
		liferay-sample-workspace/playwright-liferay/core
}

main "${@}"