/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {DefaultAssetTypes} from '../../default_permission/DefaultPermissionTypes';
import BaseDefaultPermissionsSection, {
	DefaultPermissionsSectionParams,
} from './BaseDefaultPermissionsSection';

export default class SubfoldersDefaultPermissionSection extends BaseDefaultPermissionsSection {
	readonly description = Liferay.Language.get(
		'default-permissions-for-subfolders-in-this-folder.-new-subfolders-get-them-automatically.-to-update-existing-subfolders,-use-save-and-apply-to-items'
	);
	readonly key = 'subfolders';
	readonly label = Liferay.Language.get('subfolders');

	constructor(params: DefaultPermissionsSectionParams) {
		super({...params, assetType: DefaultAssetTypes.OBJECT_ENTRY_FOLDERS});
	}
}
