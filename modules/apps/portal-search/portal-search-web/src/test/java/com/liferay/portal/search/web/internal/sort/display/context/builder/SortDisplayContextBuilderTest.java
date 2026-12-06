/**
 * SPDX-FileCopyrightText: (c) 2025 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.web.internal.sort.display.context.builder;

import com.liferay.frontend.taglib.clay.servlet.taglib.util.DropdownItem;
import com.liferay.portal.configuration.module.configuration.ConfigurationProviderUtil;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.service.GroupLocalServiceUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.theme.PortletDisplay;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.language.LanguageImpl;
import com.liferay.portal.search.web.internal.sort.configuration.SortPortletInstanceConfiguration;
import com.liferay.portal.search.web.internal.sort.display.context.SortDisplayContext;
import com.liferay.portal.search.web.internal.sort.portlet.SortPortletPreferences;
import com.liferay.portal.search.web.internal.sort.portlet.SortPortletPreferencesImpl;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import jakarta.portlet.RenderRequest;

import java.util.List;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Test;

import org.mockito.MockedStatic;
import org.mockito.Mockito;

/**
 * @author Joshua Cords
 */
public class SortDisplayContextBuilderTest {

	@ClassRule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	@TestInfo("LPD-119285")
	public void testBuildWithNonlocalCurrentURL() throws Exception {
		Group group = _getGroup();

		_setUpGroupLocalServiceUtil(group);

		_setUpPortletDisplayStyleGroupExternalReferenceCode(null);

		SortPortletPreferences sortPortletPreferences = Mockito.mock(
			SortPortletPreferences.class);

		JSONArray jsonArray = Mockito.mock(JSONArray.class);

		JSONObject jsonObject = Mockito.mock(JSONObject.class);

		Mockito.when(
			jsonObject.getString("field")
		).thenReturn(
			RandomTestUtil.randomString()
		);

		Mockito.when(
			jsonArray.length()
		).thenReturn(
			1
		);

		Mockito.when(
			jsonArray.getJSONObject(0)
		).thenReturn(
			jsonObject
		);

		Mockito.when(
			sortPortletPreferences.getFieldsJSONArray()
		).thenReturn(
			jsonArray
		);

		SortDisplayContextBuilder sortDisplayContextBuilder =
			new SortDisplayContextBuilder(
				Mockito.mock(Language.class), _portal, _getRenderRequest(group),
				sortPortletPreferences);

		String currentURL = "http://" + RandomTestUtil.randomString() + ".com";

		SortDisplayContext sortDisplayContext =
			sortDisplayContextBuilder.currentURL(
				currentURL
			).parameterName(
				RandomTestUtil.randomString()
			).build();

		List<DropdownItem> dropdownItems =
			sortDisplayContext.getActionDropdownItems();

		DropdownItem dropdownItem = dropdownItems.get(0);

		Assert.assertFalse(
			StringUtil.startsWith(
				String.valueOf(dropdownItem.get("href")), currentURL));
	}

	@Test
	public void testGetDisplayStyleGroup() throws Exception {
		_setUpGroupLocalServiceUtil(_getGroup());
		_setUpPortletDisplayStyleGroupExternalReferenceCode(null);

		_assertDisplayContext(_getGroup());

		_groupLocalServiceUtilMockedStatic.verifyNoInteractions();
	}

	@Test
	public void testGetDisplayStyleGroupWithConfiguration() throws Exception {
		Group group = _getGroup();

		_setUpGroupLocalServiceUtil(group);
		_setUpPortletDisplayStyleGroupExternalReferenceCode(
			group.getExternalReferenceCode());

		_assertDisplayContext(group);

		_groupLocalServiceUtilMockedStatic.verify(
			() -> GroupLocalServiceUtil.fetchGroupByExternalReferenceCode(
				group.getExternalReferenceCode(), 0L),
			Mockito.times(1));
	}

	private void _assertDisplayContext(Group group) throws Exception {
		SortDisplayContextBuilder sortDisplayContextBuilder =
			new SortDisplayContextBuilder(
				new LanguageImpl(), _portal, _getRenderRequest(group),
				new SortPortletPreferencesImpl(null));

		SortDisplayContext sortDisplayContext =
			sortDisplayContextBuilder.build();

		Assert.assertEquals(
			group.getGroupId(), sortDisplayContext.getDisplayStyleGroupId());
	}

	private Group _getGroup() {
		Group group = Mockito.mock(Group.class);

		Mockito.when(
			group.getExternalReferenceCode()
		).thenReturn(
			RandomTestUtil.randomString()
		);

		Mockito.when(
			group.getGroupId()
		).thenReturn(
			RandomTestUtil.randomLong()
		);

		return group;
	}

	private PortletDisplay _getPortletDisplay() {
		PortletDisplay portletDisplay = Mockito.mock(PortletDisplay.class);

		Mockito.when(
			portletDisplay.getPortletResource()
		).thenReturn(
			"test"
		);

		return portletDisplay;
	}

	private RenderRequest _getRenderRequest(Group group) {
		RenderRequest renderRequest = Mockito.mock(RenderRequest.class);

		Mockito.doReturn(
			_getThemeDisplay(group)
		).when(
			renderRequest
		).getAttribute(
			WebKeys.THEME_DISPLAY
		);

		return renderRequest;
	}

	private ThemeDisplay _getThemeDisplay(Group group) {
		ThemeDisplay themeDisplay = Mockito.mock(ThemeDisplay.class);

		Mockito.doReturn(
			LocaleUtil.getDefault()
		).when(
			themeDisplay
		).getLocale();

		Mockito.doReturn(
			_getPortletDisplay()
		).when(
			themeDisplay
		).getPortletDisplay();

		if (group != null) {
			Mockito.doReturn(
				group
			).when(
				themeDisplay
			).getScopeGroup();
		}

		return themeDisplay;
	}

	private void _setUpGroupLocalServiceUtil(Group group) throws Exception {
		_groupLocalServiceUtilMockedStatic.reset();

		Mockito.when(
			GroupLocalServiceUtil.fetchGroupByExternalReferenceCode(
				group.getExternalReferenceCode(), 0L)
		).thenReturn(
			group
		);
	}

	private void _setUpPortletDisplayStyleGroupExternalReferenceCode(
		String externalReferenceCode) {

		SortPortletInstanceConfiguration sortPortletInstanceConfiguration =
			Mockito.mock(SortPortletInstanceConfiguration.class);

		Mockito.when(
			sortPortletInstanceConfiguration.
				displayStyleGroupExternalReferenceCode()
		).thenReturn(
			externalReferenceCode
		);

		_configurationProviderUtilMockedStatic.when(
			() -> ConfigurationProviderUtil.getPortletInstanceConfiguration(
				Mockito.any(), Mockito.any())
		).thenReturn(
			sortPortletInstanceConfiguration
		);
	}

	private static final MockedStatic<ConfigurationProviderUtil>
		_configurationProviderUtilMockedStatic = Mockito.mockStatic(
			ConfigurationProviderUtil.class);
	private static final MockedStatic<GroupLocalServiceUtil>
		_groupLocalServiceUtilMockedStatic = Mockito.mockStatic(
			GroupLocalServiceUtil.class);

	private final Portal _portal = Mockito.mock(Portal.class);

}