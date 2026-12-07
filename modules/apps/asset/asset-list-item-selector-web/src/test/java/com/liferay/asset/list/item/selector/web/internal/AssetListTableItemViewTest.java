/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.asset.list.item.selector.web.internal;

import com.liferay.asset.list.item.selector.web.internal.display.context.AssetListEntryItemSelectorDisplayContext;
import com.liferay.asset.list.model.AssetListEntry;
import com.liferay.item.selector.TableItemView;
import com.liferay.portal.kernel.dao.search.SearchEntry;
import com.liferay.portal.kernel.language.LanguageUtil;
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
public class AssetListTableItemViewTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	@TestInfo("LPD-119547")
	public void testGetSearchEntries() {
		AssetListEntry assetListEntry = Mockito.mock(AssetListEntry.class);

		AssetListEntryItemSelectorDisplayContext
			assetListEntryItemSelectorDisplayContext = Mockito.mock(
				AssetListEntryItemSelectorDisplayContext.class);

		String subtype = RandomTestUtil.randomString();

		Mockito.when(
			assetListEntryItemSelectorDisplayContext.getSubtype(assetListEntry)
		).thenReturn(
			subtype
		);

		String type = RandomTestUtil.randomString();

		Mockito.when(
			assetListEntryItemSelectorDisplayContext.getType(
				assetListEntry, LocaleUtil.US)
		).thenReturn(
			type
		);

		try (MockedStatic<HtmlUtil> htmlUtilMockedStatic = Mockito.mockStatic(
				HtmlUtil.class);
			MockedStatic<LanguageUtil> languageUtilMockedStatic =
				Mockito.mockStatic(LanguageUtil.class)) {

			String escapedSubtype = RandomTestUtil.randomString();

			htmlUtilMockedStatic.when(
				() -> HtmlUtil.escape(subtype)
			).thenReturn(
				escapedSubtype
			);

			String escapedType = RandomTestUtil.randomString();

			htmlUtilMockedStatic.when(
				() -> HtmlUtil.escape(type)
			).thenReturn(
				escapedType
			);

			TableItemView tableItemView = new AssetListTableItemView(
				assetListEntry, assetListEntryItemSelectorDisplayContext);

			List<SearchEntry> searchEntries = tableItemView.getSearchEntries(
				LocaleUtil.US);

			TextSearchEntry itemTypeTextSearchEntry =
				(TextSearchEntry)searchEntries.get(3);

			Assert.assertEquals(escapedType, itemTypeTextSearchEntry.getName());

			TextSearchEntry subtypeTextSearchEntry =
				(TextSearchEntry)searchEntries.get(4);

			Assert.assertEquals(
				escapedSubtype, subtypeTextSearchEntry.getName());
		}
	}

}