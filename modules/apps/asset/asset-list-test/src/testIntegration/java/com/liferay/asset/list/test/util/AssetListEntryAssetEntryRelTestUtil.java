/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.asset.list.test.util;

import com.liferay.asset.list.service.persistence.AssetListEntryAssetEntryRelUtil;
import com.liferay.portal.kernel.test.util.TransactionTestUtil;

/**
 * @author Shuyang Zhou
 */
public class AssetListEntryAssetEntryRelTestUtil {

	public static int getAssetListEntryAssetEntryRelsCount(
			long assetListEntryId)
		throws Exception {

		return TransactionTestUtil.invoke(
			AssetListEntryAssetEntryRelUtil.getPersistence(),
			assetListEntryAssetEntryRelPersistence ->
				assetListEntryAssetEntryRelPersistence.countByAssetListEntryId(
					assetListEntryId));
	}

}