/**
 * SPDX-FileCopyrightText: (c) 2024 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.locked.layouts.web.internal.portlet.action.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.layout.manager.LayoutLockManager;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.lock.LockManager;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCActionCommand;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.servlet.SessionMessages;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionResponse;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import jakarta.portlet.ActionRequest;
import jakarta.portlet.ActionResponse;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Eudaldo Alonso
 */
@RunWith(Arquillian.class)
public class UnlockLayoutsMVCActionCommandTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();

		_layout = _addDraftLayout(_group);
	}

	@Test
	public void testDoProcessAction() throws Exception {
		_testDoProcessAction();
		_testDoProcessActionWithLayoutFromDifferentGroup();
		_testDoProcessActionWithoutPermissions();
	}

	private Layout _addDraftLayout(Group group) throws Exception {
		Layout layout = LayoutTestUtil.addTypeContentLayout(group);

		return layout.fetchDraftLayout();
	}

	private MockLiferayPortletActionRequest _processAction(
			String name, String... values)
		throws Exception {

		MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
			new MockLiferayPortletActionRequest();

		ThemeDisplay themeDisplay = new ThemeDisplay();

		themeDisplay.setLocale(LocaleUtil.getSiteDefault());
		themeDisplay.setPermissionChecker(
			PermissionThreadLocal.getPermissionChecker());
		themeDisplay.setScopeGroupId(_group.getGroupId());

		mockLiferayPortletActionRequest.setAttribute(
			WebKeys.THEME_DISPLAY, themeDisplay);

		mockLiferayPortletActionRequest.setParameter(name, values);

		ReflectionTestUtil.invoke(
			_mvcActionCommand, "doProcessAction",
			new Class<?>[] {ActionRequest.class, ActionResponse.class},
			mockLiferayPortletActionRequest,
			new MockLiferayPortletActionResponse());

		return mockLiferayPortletActionRequest;
	}

	private void _testDoProcessAction() throws Exception {
		_layoutLockManager.getLock(_layout, TestPropsValues.getUserId());

		Assert.assertTrue(
			_lockManager.isLocked(Layout.class.getName(), _layout.getPlid()));

		MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
			_processAction("plid", String.valueOf(_layout.getPlid()));

		Assert.assertFalse(
			_lockManager.isLocked(Layout.class.getName(), _layout.getPlid()));
		Assert.assertNotNull(
			SessionMessages.get(
				mockLiferayPortletActionRequest,
				"unlockLayoutsRequestProcessed"));
	}

	private void _testDoProcessActionWithLayoutFromDifferentGroup()
		throws Exception {

		_layoutLockManager.getLock(_layout, TestPropsValues.getUserId());

		Layout layout = _addDraftLayout(GroupTestUtil.addGroup());

		_layoutLockManager.getLock(layout, TestPropsValues.getUserId());

		MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
			_processAction(
				"rowIds", String.valueOf(_layout.getPlid()),
				String.valueOf(layout.getPlid()));

		Assert.assertFalse(
			_lockManager.isLocked(Layout.class.getName(), _layout.getPlid()));
		Assert.assertTrue(
			_lockManager.isLocked(Layout.class.getName(), layout.getPlid()));
		Assert.assertEquals(
			_language.format(
				LocaleUtil.getSiteDefault(),
				"x-pages-were-successfully-unlocked", new String[] {"1"}),
			SessionMessages.get(
				mockLiferayPortletActionRequest,
				"unlockLayoutsRequestProcessed"));
	}

	private void _testDoProcessActionWithoutPermissions() throws Exception {
		_layoutLockManager.getLock(_layout, TestPropsValues.getUserId());

		User user = UserTestUtil.addUser(_group.getGroupId());

		PermissionChecker permissionChecker =
			PermissionThreadLocal.getPermissionChecker();

		PermissionThreadLocal.setPermissionChecker(
			PermissionCheckerFactoryUtil.create(user));

		Assert.assertThrows(
			PrincipalException.MustHavePermission.class,
			() -> _processAction("plid", String.valueOf(_layout.getPlid())));

		PermissionThreadLocal.setPermissionChecker(permissionChecker);

		Assert.assertTrue(
			_lockManager.isLocked(Layout.class.getName(), _layout.getPlid()));
	}

	private Group _group;

	@Inject
	private Language _language;

	private Layout _layout;

	@Inject
	private LayoutLockManager _layoutLockManager;

	@Inject
	private LockManager _lockManager;

	@Inject(filter = "mvc.command.name=/layout_locked_layouts/unlock_layouts")
	private MVCActionCommand _mvcActionCommand;

}