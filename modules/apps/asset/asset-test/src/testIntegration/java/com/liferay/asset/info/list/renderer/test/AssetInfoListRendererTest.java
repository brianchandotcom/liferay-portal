/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.asset.info.list.renderer.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.asset.kernel.model.AssetEntry;
import com.liferay.asset.kernel.service.AssetEntryLocalService;
import com.liferay.info.list.renderer.DefaultInfoListRendererContext;
import com.liferay.info.list.renderer.InfoListRenderer;
import com.liferay.info.list.renderer.InfoListRendererRegistry;
import com.liferay.journal.constants.JournalFolderConstants;
import com.liferay.journal.model.JournalArticle;
import com.liferay.journal.service.JournalArticleLocalService;
import com.liferay.journal.test.util.JournalTestUtil;
import com.liferay.journal.util.JournalContent;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.petra.io.unsync.UnsyncStringWriter;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.LayoutSet;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.servlet.HttpMethods;
import com.liferay.portal.kernel.servlet.PipingServletResponse;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletRenderResponse;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.Constants;
import com.liferay.portal.kernel.util.HtmlUtil;
import com.liferay.portal.kernel.util.JavaConstants;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import jakarta.servlet.http.HttpServletRequest;

import java.util.Arrays;
import java.util.List;

import org.hamcrest.CoreMatchers;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * @author Pavel Savinov
 */
@RunWith(Arquillian.class)
public class AssetInfoListRendererTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Test
	public void testRender() throws Exception {
		Group group = GroupTestUtil.addGroup();

		Layout layout = LayoutTestUtil.addTypePortletLayout(group);

		_testRenderWithAssetEntryAbstractInfoItemRenderer(layout);
		_testRenderWithAssetEntryFullContentInfoItemRenderer(layout);
		_testRenderWithAssetEntryTitleInfoItemRenderer(layout);
		_testRenderWithoutListItemRendererKey(layout);
	}

	private AssetEntry _addAssetEntry(long groupId, String title)
		throws Exception {

		JournalArticle article = JournalTestUtil.addArticle(
			groupId, JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID, title,
			RandomTestUtil.randomString());

		return _assetEntryLocalService.getEntry(
			JournalArticle.class.getName(), article.getResourcePrimKey());
	}

	private void _assertContentTitleExists(
		List<AssetEntry> assetEntries, String content) {

		for (AssetEntry assetEntry : assetEntries) {
			Assert.assertThat(
				content,
				CoreMatchers.containsString(
					HtmlUtil.escape(
						assetEntry.getTitle(
							assetEntry.getDefaultLanguageId()))));
		}
	}

	private HttpServletRequest _getHttpServletRequest(Layout layout)
		throws Exception {

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setAttribute(
			JavaConstants.JAKARTA_PORTLET_RESPONSE,
			new MockLiferayPortletRenderResponse());

		ThemeDisplay themeDisplay = new ThemeDisplay();

		themeDisplay.setCompany(
			_companyLocalService.getCompany(layout.getCompanyId()));
		themeDisplay.setLayout(layout);

		Group group = layout.getGroup();

		LayoutSet layoutSet = group.getPublicLayoutSet();

		themeDisplay.setLayoutSet(layoutSet);
		themeDisplay.setLookAndFeel(
			layoutSet.getTheme(), layoutSet.getColorScheme());

		themeDisplay.setRealUser(TestPropsValues.getUser());
		themeDisplay.setRequest(mockHttpServletRequest);
		themeDisplay.setResponse(new MockHttpServletResponse());
		themeDisplay.setScopeGroupId(group.getGroupId());
		themeDisplay.setUser(TestPropsValues.getUser());

		mockHttpServletRequest.setAttribute(
			WebKeys.THEME_DISPLAY, themeDisplay);

		mockHttpServletRequest.setMethod(HttpMethods.GET);

		return mockHttpServletRequest;
	}

	private String _render(
			List<AssetEntry> assetEntries, Layout layout,
			String listItemRendererKey)
		throws Exception {

		UnsyncStringWriter unsyncStringWriter = new UnsyncStringWriter();

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		DefaultInfoListRendererContext defaultInfoListRendererContext =
			new DefaultInfoListRendererContext(
				_getHttpServletRequest(layout),
				new PipingServletResponse(
					mockHttpServletResponse, unsyncStringWriter));

		defaultInfoListRendererContext.setListItemRendererKey(
			listItemRendererKey);

		InfoListRenderer<AssetEntry> infoListRenderer =
			(InfoListRenderer<AssetEntry>)
				_infoListRendererRegistry.getInfoListRenderer(
					"com.liferay.asset.info.internal.list.renderer." +
						"UnstyledAssetEntryBasicInfoListRenderer");

		infoListRenderer.render(assetEntries, defaultInfoListRendererContext);

		return unsyncStringWriter.toString();
	}

	private void _testRenderWithAssetEntryAbstractInfoItemRenderer(
			Layout layout)
		throws Exception {

		List<AssetEntry> assetEntries = Arrays.asList(
			_addAssetEntry(layout.getGroupId(), RandomTestUtil.randomString()),
			_addAssetEntry(layout.getGroupId(), RandomTestUtil.randomString()));

		String content = _render(
			assetEntries, layout,
			"com.liferay.asset.internal.info.renderer." +
				"AssetEntryAbstractInfoItemRenderer");

		for (AssetEntry assetEntry : assetEntries) {
			Assert.assertThat(
				content,
				CoreMatchers.containsString(
					assetEntry.getSummary(assetEntry.getDefaultLanguageId())));
		}
	}

	private void _testRenderWithAssetEntryFullContentInfoItemRenderer(
			Layout layout)
		throws Exception {

		List<AssetEntry> assetEntries = Arrays.asList(
			_addAssetEntry(layout.getGroupId(), RandomTestUtil.randomString()),
			_addAssetEntry(layout.getGroupId(), RandomTestUtil.randomString()));

		String content = _render(
			assetEntries, layout,
			"com.liferay.asset.internal.info.renderer." +
				"AssetEntryFullContentInfoItemRenderer");

		for (AssetEntry assetEntry : assetEntries) {
			JournalArticle article =
				_journalArticleLocalService.fetchLatestArticle(
					assetEntry.getClassPK());

			String articleContent = _journalContent.getContent(
				article.getGroupId(), article.getArticleId(), Constants.VIEW,
				article.getDefaultLanguageId());

			Assert.assertThat(
				content, CoreMatchers.containsString(articleContent));
		}
	}

	private void _testRenderWithAssetEntryTitleInfoItemRenderer(Layout layout)
		throws Exception {

		List<AssetEntry> assetEntries = Arrays.asList(
			_addAssetEntry(layout.getGroupId(), RandomTestUtil.randomString()),
			_addAssetEntry(layout.getGroupId(), RandomTestUtil.randomString()),
			_addAssetEntry(
				layout.getGroupId(),
				"<b>" + RandomTestUtil.randomString() + "</b>"));

		_assertContentTitleExists(
			assetEntries,
			_render(
				assetEntries, layout,
				"com.liferay.asset.info.internal.item.renderer." +
					"AssetEntryTitleInfoItemRenderer"));
	}

	private void _testRenderWithoutListItemRendererKey(Layout layout)
		throws Exception {

		List<AssetEntry> assetEntries = Arrays.asList(
			_addAssetEntry(layout.getGroupId(), RandomTestUtil.randomString()),
			_addAssetEntry(layout.getGroupId(), RandomTestUtil.randomString()),
			_addAssetEntry(
				layout.getGroupId(),
				"<b>" + RandomTestUtil.randomString() + "</b>"));

		_assertContentTitleExists(
			assetEntries, _render(assetEntries, layout, null));
	}

	@Inject
	private AssetEntryLocalService _assetEntryLocalService;

	@Inject
	private CompanyLocalService _companyLocalService;

	@Inject
	private InfoListRendererRegistry _infoListRendererRegistry;

	@Inject
	private JournalArticleLocalService _journalArticleLocalService;

	@Inject
	private JournalContent _journalContent;

}