/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {openModal} from 'frontend-js-components-web';

import openInUseModal from '../../../src/main/resources/META-INF/resources/js/commands/openInUseModal';

jest.mock('frontend-js-components-web', () => ({
	...jest.requireActual('frontend-js-components-web'),
	openModal: jest.fn(),
}));

describe('openInUseModal', () => {
	beforeEach(() => {
		(Liferay.Language.get as jest.Mock).mockImplementation(
			(key: string) => `${key} {0}`
		);
	});

	afterEach(() => {
		(Liferay.Language.get as jest.Mock).mockImplementation(
			(key: string) => key
		);
	});

	it('shows the asset type as text in the modal body', () => {
		openInUseModal({
			assetType: '<b>Asset Type</b>',
			status: 'warning',
			viewUsagesURL: '/view-usages-url',
		});

		const [[{bodyHTML}]] = (openModal as jest.Mock).mock.calls;

		expect(bodyHTML).not.toContain('<b>Asset Type</b>');
		expect(bodyHTML).toContain('&lt;b&gt;Asset Type&lt;&#047;b&gt;');
	});
});
