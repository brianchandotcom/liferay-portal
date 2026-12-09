/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.asset.categories.admin.web.internal.item.selector;

import com.liferay.asset.categories.admin.web.internal.display.context.AssetCategoriesDisplayContext;
import com.liferay.asset.kernel.model.AssetVocabulary;
import com.liferay.item.selector.TableItemView;
import com.liferay.portal.kernel.dao.search.SearchEntry;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.HtmlUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;
import com.liferay.taglib.search.TextSearchEntry;

import java.util.List;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.MockedStatic;
import org.mockito.Mockito;

/**
 * @author Brian Wulbern
 */
public class AssetVocabularyTableItemViewTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	@TestInfo("LPD-119547")
	public void testGetSearchEntries() {
		AssetCategoriesDisplayContext assetCategoriesDisplayContext =
			Mockito.mock(AssetCategoriesDisplayContext.class);
		String assetType = RandomTestUtil.randomString();
		AssetVocabulary assetVocabulary = Mockito.mock(AssetVocabulary.class);

		Mockito.when(
			assetCategoriesDisplayContext.getAssetType(assetVocabulary)
		).thenReturn(
			assetType
		);

		try (MockedStatic<HtmlUtil> htmlUtilMockedStatic = Mockito.mockStatic(
				HtmlUtil.class)) {

			String escapedAssetType = RandomTestUtil.randomString();

			htmlUtilMockedStatic.when(
				() -> HtmlUtil.escape(assetType)
			).thenReturn(
				escapedAssetType
			);

			TableItemView tableItemView = new AssetVocabularyTableItemView(
				assetCategoriesDisplayContext, assetVocabulary);

			List<SearchEntry> searchEntries = tableItemView.getSearchEntries(
				LocaleUtil.US);

			TextSearchEntry assetTypeTextSearchEntry =
				(TextSearchEntry)searchEntries.get(4);

			Assert.assertEquals(
				escapedAssetType, assetTypeTextSearchEntry.getName());
		}
	}

}