/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {expect, mergeTests} from '@playwright/test';

import {loginTest} from '../../../fixtures/loginTest';
import {serverAdministrationPageTest} from '../../../fixtures/serverAdministrationPageTest';
import {getRandomInt} from '../../../utils/getRandomInt';
import {databaseMigrationPagesTest} from './fixtures/databaseMigrationPagesTest';

export const test = mergeTests(
	databaseMigrationPagesTest,
	loginTest(),
	serverAdministrationPageTest
);

test(
	'LPD-102471 - The database migration section states what the export produces.',
	{tag: '@LPD-102471'},
	async ({databaseMigrationPage}) => {
		await databaseMigrationPage.goto();

		await expect(databaseMigrationPage.description).toContainText(
			'Exports the current database schema as SQL files for use with the DB Migration Importer Tool.'
		);
	}
);

test(
	'LPD-92611 - Exporting the database schema to a writable path shows a success message.',
	{tag: '@LPD-92611'},
	async ({databaseMigrationPage, serverAdministrationPage}) => {

		// Get the Liferay home path from the server because the database
		// schema is only exported inside it

		await serverAdministrationPage.goto();

		const script = `
			import com.liferay.portal.kernel.util.PropsValues;

			File liferayHomeDir = new File(PropsValues.LIFERAY_HOME);

			out.println(liferayHomeDir.getCanonicalPath());
		`;

		await serverAdministrationPage.executeScript(script);

		const liferayHome = (
			await serverAdministrationPage.getScriptOutput()
		).trim();

		// Export the database schema

		await databaseMigrationPage.goto();

		await expect(databaseMigrationPage.tabLink).toBeVisible();

		const exportFilesPath = `${liferayHome}/db-migration-schema-export-${getRandomInt()}`;

		await databaseMigrationPage.exportSchema(exportFilesPath);

		await expect(databaseMigrationPage.successToast).toContainText(
			`The database schema was exported successfully to ${exportFilesPath}`
		);

		// Delete the exported files

		await serverAdministrationPage.goto();

		const deleteScript = `
			import com.liferay.portal.kernel.util.FileUtil;

			FileUtil.deltree("${exportFilesPath}");
		`;

		await serverAdministrationPage.executeScript(deleteScript);
	}
);

test(
	'LPD-92611 - Exporting the database schema to an unwritable path shows an error message.',
	{tag: '@LPD-92611'},
	async ({databaseMigrationPage}) => {
		await databaseMigrationPage.goto();

		// A path segment longer than the file system limit cannot be created,
		// so the export fails regardless of the process privileges.

		await databaseMigrationPage.exportSchema(`/tmp/${'a'.repeat(300)}`);

		await expect(databaseMigrationPage.errorAlert).toContainText(
			'Unable to export the database schema'
		);
	}
);
