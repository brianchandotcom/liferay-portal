/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.client.extension.web.internal.display.context;

import com.liferay.client.extension.type.CET;
import com.liferay.frontend.taglib.clay.servlet.taglib.util.SelectOption;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.language.LanguageUtil;
import com.liferay.portal.kernel.model.PortletCategory;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.HtmlUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.LiferayUnitTestRule;
import com.liferay.portal.util.WebAppPool;

import jakarta.portlet.PortletRequest;

import jakarta.servlet.http.HttpServletRequest;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.Mockito;
import org.mockito.stubbing.Answer;

/**
 * @author Brian Wulbern
 */
public class EditClientExtensionEntryDisplayContextTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() {
		LanguageUtil languageUtil = new LanguageUtil();

		Language language = Mockito.mock(Language.class);

		Mockito.when(
			language.get(Mockito.any(Locale.class), Mockito.anyString())
		).thenAnswer(
			(Answer<String>)invocationOnMock -> invocationOnMock.getArgument(
				1, String.class)
		);

		languageUtil.setLanguage(language);
	}

	@After
	public void tearDown() {
		WebAppPool.remove(_COMPANY_ID, WebKeys.PORTLET_CATEGORY);
	}

	@Test
	@TestInfo("LPD-118209")
	public void testGetPortletCategoryNameSelectOptions() {
		PortalUtil portalUtil = new PortalUtil();

		String portletCategoryName =
			"<b>" + RandomTestUtil.randomString() + "</b>";

		PortletCategory portletCategory = new PortletCategory();

		portletCategory.addCategory(new PortletCategory(portletCategoryName));

		WebAppPool.put(_COMPANY_ID, WebKeys.PORTLET_CATEGORY, portletCategory);

		Portal portal = Mockito.mock(Portal.class);

		PortletRequest portletRequest = Mockito.mock(PortletRequest.class);

		HttpServletRequest httpServletRequest = Mockito.mock(
			HttpServletRequest.class);

		ThemeDisplay themeDisplay = Mockito.mock(ThemeDisplay.class);

		Mockito.when(
			themeDisplay.getCompanyId()
		).thenReturn(
			_COMPANY_ID
		);

		Mockito.when(
			themeDisplay.getLocale()
		).thenReturn(
			LocaleUtil.US
		);

		Mockito.when(
			httpServletRequest.getAttribute(WebKeys.THEME_DISPLAY)
		).thenReturn(
			themeDisplay
		);

		Mockito.when(
			portletRequest.getAttribute(WebKeys.THEME_DISPLAY)
		).thenReturn(
			themeDisplay
		);

		Mockito.when(
			portal.getHttpServletRequest(portletRequest)
		).thenReturn(
			httpServletRequest
		);

		portalUtil.setPortal(portal);

		EditClientExtensionEntryDisplayContext<CET>
			editClientExtensionEntryDisplayContext =
				new EditClientExtensionEntryDisplayContext<>(
					true, Mockito.mock(CET.class), portletRequest);

		List<SelectOption> selectOptions =
			editClientExtensionEntryDisplayContext.
				getPortletCategoryNameSelectOptions(null);

		boolean found = false;

		for (SelectOption selectOption : selectOptions) {
			Assert.assertFalse(
				selectOption.getLabel(
				).contains(
					"<"
				));
			Assert.assertFalse(
				selectOption.getValue(
				).contains(
					"<"
				));

			if (!Objects.equals(
					HtmlUtil.escape(portletCategoryName),
					selectOption.getLabel())) {

				continue;
			}

			Assert.assertEquals(
				HtmlUtil.escapeAttribute(portletCategoryName),
				selectOption.getValue());

			found = true;
		}

		Assert.assertTrue(found);
	}

	private static final long _COMPANY_ID = RandomTestUtil.randomLong();

}