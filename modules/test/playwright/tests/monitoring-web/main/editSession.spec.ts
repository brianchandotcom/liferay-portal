/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {expect, mergeTests} from '@playwright/test';

import {loginTest} from '../../../fixtures/loginTest';
import getRandomString from '../../../utils/getRandomString';

const test = mergeTests(loginTest());

test(
	'Ensure the accessed URLs are shown as text',
	{
		tag: '@LPD-119940',
	},
	async ({page}) => {
		const randomString = getRandomString();

		const path = `/<b>${randomString}</b>`;

		await test.step('Access a path with markup', async () => {
			await page.request.get(`/c${encodeURI(path)}`);
		});

		await test.step('Ensure the accessed URL is shown as text', async () => {
			const cookies = await page.context().cookies();

			const sessionId = cookies.find(
				(cookie) => cookie.name === 'JSESSIONID'
			).value;

			await page.goto(
				'/group/guest/~/control_panel/manage?p_p_id=com_liferay_monitoring_web_portlet_MonitoringPortlet&_com_liferay_monitoring_web_portlet_MonitoringPortlet_mvcRenderCommandName=%2Fmonitoring%2Fedit_session&_com_liferay_monitoring_web_portlet_MonitoringPortlet_sessionId=' +
					sessionId
			);

			await page.getByRole('button', {name: 'Accessed URLs'}).click();

			await expect(
				page.locator('dt', {hasText: randomString})
			).toHaveText(path);

			await expect(
				page.locator('b', {hasText: randomString})
			).toHaveCount(0);
		});
	}
);
