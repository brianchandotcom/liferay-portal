/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.account.admin.web.internal.portlet.action.test;

import com.liferay.account.constants.AccountActionKeys;
import com.liferay.account.constants.AccountPortletKeys;
import com.liferay.account.model.AccountEntry;
import com.liferay.account.service.AccountEntryUserRelLocalService;
import com.liferay.account.service.test.util.AccountEntryTestUtil;
import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.LayoutTypePortlet;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.portlet.PortletConfigFactoryUtil;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCActionCommand;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.PortletLocalService;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionResponse;
import com.liferay.portal.kernel.test.portlet.MockPortletSession;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.JavaConstants;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Stefano Motta
 */
@RunWith(Arquillian.class)
public class AssignAccountUsersMVCActionCommandTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Test
	public void testProcessAction() throws Exception {
		AccountEntry accountEntry = AccountEntryTestUtil.addAccountEntry();

		Group group = GroupTestUtil.addGroup();

		Layout layout = LayoutTestUtil.addTypePortletLayout(group);

		LayoutTestUtil.addPortletToLayout(
			layout, AccountPortletKeys.ACCOUNT_ENTRIES_MANAGEMENT);

		layout = LayoutTestUtil.updateLayoutPortletPreferences(
			layout, AccountPortletKeys.ACCOUNT_ENTRIES_MANAGEMENT,
			HashMapBuilder.put(
				"enableAutomaticSiteMembership", "true"
			).build());

		Role role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);

		_resourcePermissionLocalService.setResourcePermissions(
			TestPropsValues.getCompanyId(), AccountEntry.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(accountEntry.getAccountEntryId()), role.getRoleId(),
			new String[] {AccountActionKeys.ASSIGN_USERS, ActionKeys.VIEW});

		User user1 = UserTestUtil.addUser();

		_userLocalService.addRoleUsers(
			role.getRoleId(), new long[] {user1.getUserId()});

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user1)) {

			User user2 = UserTestUtil.addUser();

			_mvcActionCommand.processAction(
				_getMockLiferayPortletActionRequest(
					accountEntry, user2, layout, user1),
				new MockLiferayPortletActionResponse());

			Assert.assertTrue(
				_accountEntryUserRelLocalService.hasAccountEntryUserRel(
					accountEntry.getAccountEntryId(), user2.getUserId()));
			Assert.assertTrue(
				_userLocalService.hasGroupUser(
					group.getGroupId(), user2.getUserId()));

			layout = LayoutTestUtil.updateLayoutPortletPreferences(
				layout, AccountPortletKeys.ACCOUNT_ENTRIES_MANAGEMENT,
				HashMapBuilder.put(
					"enableAutomaticSiteMembership", "false"
				).build());

			User user3 = UserTestUtil.addUser();

			_mvcActionCommand.processAction(
				_getMockLiferayPortletActionRequest(
					accountEntry, user3, layout, user1),
				new MockLiferayPortletActionResponse());

			Assert.assertTrue(
				_accountEntryUserRelLocalService.hasAccountEntryUserRel(
					accountEntry.getAccountEntryId(), user3.getUserId()));
			Assert.assertFalse(
				_userLocalService.hasGroupUser(
					group.getGroupId(), user3.getUserId()));

			User user4 = UserTestUtil.addUser();

			MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
				_getMockLiferayPortletActionRequest(
					accountEntry, user4, layout, user1);

			mockLiferayPortletActionRequest.setParameter(
				"enableAutomaticSiteMembership", "true");

			_mvcActionCommand.processAction(
				mockLiferayPortletActionRequest,
				new MockLiferayPortletActionResponse());

			Assert.assertTrue(
				_accountEntryUserRelLocalService.hasAccountEntryUserRel(
					accountEntry.getAccountEntryId(), user4.getUserId()));
			Assert.assertFalse(
				_userLocalService.hasGroupUser(
					group.getGroupId(), user4.getUserId()));
		}
	}

	private MockLiferayPortletActionRequest _getMockLiferayPortletActionRequest(
			AccountEntry accountEntry, User accountUser, Layout layout,
			User user)
		throws Exception {

		MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
			new MockLiferayPortletActionRequest();

		mockLiferayPortletActionRequest.setAttribute(
			JavaConstants.JAKARTA_PORTLET_CONFIG,
			PortletConfigFactoryUtil.create(
				_portletLocalService.getPortletById(
					AccountPortletKeys.ACCOUNT_ENTRIES_MANAGEMENT),
				null));
		mockLiferayPortletActionRequest.setAttribute(
			WebKeys.PORTLET_ID, AccountPortletKeys.ACCOUNT_ENTRIES_MANAGEMENT);
		mockLiferayPortletActionRequest.setAttribute(
			WebKeys.THEME_DISPLAY, _getThemeDisplay(layout, user));
		mockLiferayPortletActionRequest.setParameter(
			"accountEntryId", String.valueOf(accountEntry.getAccountEntryId()));
		mockLiferayPortletActionRequest.setParameter(
			"accountUserIds", String.valueOf(accountUser.getUserId()));
		mockLiferayPortletActionRequest.setPortletSession(
			new MockPortletSession());

		return mockLiferayPortletActionRequest;
	}

	private ThemeDisplay _getThemeDisplay(Layout layout, User user)
		throws Exception {

		ThemeDisplay themeDisplay = new ThemeDisplay();

		themeDisplay.setCompany(
			_companyLocalService.getCompany(layout.getCompanyId()));
		themeDisplay.setLayout(layout);
		themeDisplay.setLayoutSet(layout.getLayoutSet());
		themeDisplay.setLayoutTypePortlet(
			(LayoutTypePortlet)layout.getLayoutType());
		themeDisplay.setPermissionChecker(
			PermissionThreadLocal.getPermissionChecker());
		themeDisplay.setPlid(layout.getPlid());
		themeDisplay.setScopeGroupId(layout.getGroupId());
		themeDisplay.setSiteGroupId(layout.getGroupId());
		themeDisplay.setUser(user);

		return themeDisplay;
	}

	@Inject
	private AccountEntryUserRelLocalService _accountEntryUserRelLocalService;

	@Inject
	private CompanyLocalService _companyLocalService;

	@Inject(filter = "mvc.command.name=/account_admin/assign_account_users")
	private MVCActionCommand _mvcActionCommand;

	@Inject
	private PortletLocalService _portletLocalService;

	@Inject
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	@Inject
	private UserLocalService _userLocalService;

}