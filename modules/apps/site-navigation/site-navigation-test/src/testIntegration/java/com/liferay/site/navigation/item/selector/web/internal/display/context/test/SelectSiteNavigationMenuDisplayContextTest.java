/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.navigation.item.selector.web.internal.display.context.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.item.selector.ItemSelectorView;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletURL;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.site.navigation.item.selector.SiteNavigationMenuItemSelectorCriterion;

import java.util.Collections;
import java.util.List;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * @author Jonathan McCann
 */
@RunWith(Arquillian.class)
public class SelectSiteNavigationMenuDisplayContextTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();
	}

	@Test
	public void testGetCurrentLevelTitle() throws Exception {
		Layout layout = LayoutTestUtil.addTypePortletLayout(_group, true);

		Assert.assertEquals(
			layout.getName(LocaleUtil.getDefault()),
			ReflectionTestUtil.invoke(
				_getSelectSiteNavigationMenuDisplayContext(layout.getPlid(), 0),
				"getCurrentLevelTitle", new Class<?>[0]));

		PermissionThreadLocal.setPermissionChecker(
			PermissionCheckerFactoryUtil.create(UserTestUtil.addUser()));

		Object selectSiteNavigationMenuDisplayContext =
			_getSelectSiteNavigationMenuDisplayContext(layout.getPlid(), 0);

		Assert.assertThrows(
			PrincipalException.class,
			() -> ReflectionTestUtil.invoke(
				selectSiteNavigationMenuDisplayContext, "getCurrentLevelTitle",
				new Class<?>[0]));
	}

	@Test
	public void testGetLayouts() throws Exception {
		Layout layout = LayoutTestUtil.addTypePortletLayout(_group);

		Layout childLayout = LayoutTestUtil.addTypePortletLayout(
			_group, layout.getPlid());

		Layout restrictedChildLayout = LayoutTestUtil.addTypePortletLayout(
			_group, layout.getPlid());

		RoleTestUtil.removeResourcePermission(
			RoleConstants.GUEST, Layout.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(restrictedChildLayout.getPlid()), ActionKeys.VIEW);

		PermissionThreadLocal.setPermissionChecker(
			PermissionCheckerFactoryUtil.create(UserTestUtil.addUser()));

		List<Layout> layouts = ReflectionTestUtil.invoke(
			_getSelectSiteNavigationMenuDisplayContext(layout.getPlid(), 0),
			"_getLayouts", new Class<?>[0]);

		Assert.assertEquals(
			Collections.singletonList(childLayout.getPlid()),
			TransformUtil.transform(layouts, Layout::getPlid));
	}

	private Object _getSelectSiteNavigationMenuDisplayContext(
			long parentSiteNavigationMenuItemId, long siteNavigationMenuId)
		throws Exception {

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setAttribute(
			WebKeys.THEME_DISPLAY, _getThemeDisplay());
		mockHttpServletRequest.setParameter(
			"parentSiteNavigationMenuItemId",
			String.valueOf(parentSiteNavigationMenuItemId));
		mockHttpServletRequest.setParameter(
			"siteNavigationMenuId", String.valueOf(siteNavigationMenuId));

		_itemSelectorView.renderHTML(
			mockHttpServletRequest, new MockHttpServletResponse(),
			new SiteNavigationMenuItemSelectorCriterion(),
			new MockLiferayPortletURL(), RandomTestUtil.randomString(),
			RandomTestUtil.randomBoolean());

		return mockHttpServletRequest.getAttribute(
			"SELECT_SITE_NAVIGATION_ITEM_SELECTOR_DISPLAY_CONTEXT");
	}

	private ThemeDisplay _getThemeDisplay() throws Exception {
		ThemeDisplay themeDisplay = new ThemeDisplay();

		themeDisplay.setCompany(
			_companyLocalService.getCompany(_group.getCompanyId()));
		themeDisplay.setLocale(LocaleUtil.getDefault());
		themeDisplay.setScopeGroupId(_group.getGroupId());
		themeDisplay.setUser(TestPropsValues.getUser());

		return themeDisplay;
	}

	@Inject
	private CompanyLocalService _companyLocalService;

	private Group _group;

	@Inject(
		filter = "component.name=com.liferay.site.navigation.item.selector.web.internal.SelectSiteNavigationMenuItemSelectorView",
		type = ItemSelectorView.class
	)
	private ItemSelectorView<SiteNavigationMenuItemSelectorCriterion>
		_itemSelectorView;

}