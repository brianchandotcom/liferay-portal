#!/usr/bin/env bash

set -o errexit
set -o nounset
set -o pipefail

cd "$(dirname "${BASH_SOURCE[0]}")"

function main {
	refresh_workspaces "${PWD}"
	refresh_workspaces "${PWD}/../../liferay-portal-master-private/workspaces"
}

function refresh_workspaces {
	local workspaces_dir=${1}

	if [[ ! -d ${workspaces_dir} ]]
	then
		return
	fi

	local workspace_dir

	for workspace_dir in "${workspaces_dir}/"*
	do
		if [[ ${workspace_dir} = "${PWD}/liferay-sample-workspace" ]] ||
		   [[ ! -d ${workspace_dir} ]]
		then
			continue
		fi

		rsync \
			--archive \
			--delete \
			--exclude .DS_Store \
			--exclude .github \
			--exclude .gradle \
			--exclude .idea \
			--exclude /README.md \
			--exclude /package.json \
			--exclude /playwright \
			--exclude /yarn.lock \
			--exclude Jenkinsfile \
			--exclude build.gradle \
			--exclude bundles \
			--exclude client-extensions \
			--exclude docker-compose-*.yaml \
			--exclude gradle-local.properties \
			--exclude gradle.properties \
			--exclude language \
			--exclude modules \
			--exclude node_modules \
			--exclude node_modules_cache \
			--exclude poshi \
			--exclude quickstart \
			--exclude test.properties \
			--exclude themes \
			--filter "risk /.*/liferay-managed-*" \
			--filter "risk /.*/*/liferay-managed-*" \
			--filter "risk /.*/*/liferay-managed-*/**" \
			\
			--filter "protect /.agents/**" \
			--filter "protect /.claude/**" \
			"${PWD}/liferay-sample-workspace/" "${workspace_dir}"

		mkdir -p "${workspace_dir}/playwright"

		rsync \
			--archive \
			--delete \
			--exclude node_modules \
			"${PWD}/liferay-sample-workspace/playwright/liferay" \
			"${workspace_dir}/playwright/"

		rsync \
			--archive \
			--ignore-existing \
			"${PWD}/liferay-sample-workspace/playwright/.gitignore" \
			"${PWD}/liferay-sample-workspace/playwright/package.json" \
			"${PWD}/liferay-sample-workspace/playwright/playwright.config.ts" \
			"${PWD}/liferay-sample-workspace/playwright/tsconfig.json" \
			"${PWD}/liferay-sample-workspace/playwright/yarn.lock" \
			"${workspace_dir}/playwright/"
	done
}

main "${@}"