/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.account.admin.web.internal.portlet.action.test;

import com.liferay.account.constants.AccountActionKeys;
import com.liferay.account.constants.AccountPortletKeys;
import com.liferay.account.model.AccountEntry;
import com.liferay.account.service.test.util.AccountEntryTestUtil;
import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.document.library.kernel.model.DLFileEntry;
import com.liferay.document.library.kernel.model.DLFolderConstants;
import com.liferay.document.library.kernel.service.DLAppLocalService;
import com.liferay.document.library.test.util.DLTestUtil;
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
import com.liferay.portal.kernel.repository.model.FileEntry;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.PortletLocalService;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionResponse;
import com.liferay.portal.kernel.test.portlet.MockPortletSession;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.ContentTypes;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.JavaConstants;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import jakarta.portlet.PortletException;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Balazs Breier
 */
@RunWith(Arquillian.class)
public class AddAccountUserMVCActionCommandTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Test
	public void testProcessAction() throws Exception {
		Group group = GroupTestUtil.addGroup();

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(group.getGroupId());

		serviceContext.setAddGroupPermissions(false);
		serviceContext.setAddGuestPermissions(false);

		FileEntry fileEntry = _dlAppLocalService.addFileEntry(
			null, TestPropsValues.getUserId(), group.getGroupId(),
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			RandomTestUtil.randomString() + ".png", ContentTypes.IMAGE_PNG,
			DLTestUtil.getImageBytes("png"), null, null, null, serviceContext);

		AccountEntry accountEntry = AccountEntryTestUtil.addAccountEntry();
		Role role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);

		_resourcePermissionLocalService.setResourcePermissions(
			TestPropsValues.getCompanyId(), AccountEntry.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(accountEntry.getAccountEntryId()), role.getRoleId(),
			new String[] {
				AccountActionKeys.ADD_USER, AccountActionKeys.ASSIGN_USERS,
				ActionKeys.VIEW
			});

		User user1 = UserTestUtil.addUser();

		_userLocalService.addRoleUsers(
			role.getRoleId(), new long[] {user1.getUserId()});

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user1)) {

			String screenName = StringUtil.toLowerCase(
				RandomTestUtil.randomString());

			MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
				_getMockLiferayPortletActionRequest(
					accountEntry, fileEntry,
					LayoutTestUtil.addTypePortletLayout(group),
					AccountPortletKeys.ACCOUNT_ENTRIES_ADMIN, screenName,
					user1);

			try {
				_mvcActionCommand.processAction(
					mockLiferayPortletActionRequest,
					new MockLiferayPortletActionResponse());

				Assert.fail();
			}
			catch (PortletException portletException) {
				PrincipalException.MustHavePermission mustHavePermission =
					(PrincipalException.MustHavePermission)
						portletException.getCause();

				Assert.assertEquals(
					fileEntry.getFileEntryId(), mustHavePermission.resourceId);
			}

			_resourcePermissionLocalService.setResourcePermissions(
				TestPropsValues.getCompanyId(), DLFileEntry.class.getName(),
				ResourceConstants.SCOPE_INDIVIDUAL,
				String.valueOf(fileEntry.getFileEntryId()), role.getRoleId(),
				new String[] {ActionKeys.VIEW});

			_mvcActionCommand.processAction(
				mockLiferayPortletActionRequest,
				new MockLiferayPortletActionResponse());

			User user2 = _userLocalService.getUserByScreenName(
				TestPropsValues.getCompanyId(), screenName);

			Assert.assertNotEquals(0, user2.getPortraitId());

			Layout layout = LayoutTestUtil.addTypePortletLayout(group);

			LayoutTestUtil.addPortletToLayout(
				layout, AccountPortletKeys.ACCOUNT_ENTRIES_MANAGEMENT);

			layout = LayoutTestUtil.updateLayoutPortletPreferences(
				layout, AccountPortletKeys.ACCOUNT_ENTRIES_MANAGEMENT,
				HashMapBuilder.put(
					"enableAutomaticSiteMembership", "false"
				).build());

			screenName = StringUtil.toLowerCase(RandomTestUtil.randomString());

			mockLiferayPortletActionRequest =
				_getMockLiferayPortletActionRequest(
					accountEntry, fileEntry, layout,
					AccountPortletKeys.ACCOUNT_ENTRIES_MANAGEMENT, screenName,
					user1);

			mockLiferayPortletActionRequest.setParameter(
				"enableAutomaticSiteMembership", "true");

			_mvcActionCommand.processAction(
				mockLiferayPortletActionRequest,
				new MockLiferayPortletActionResponse());

			User user3 = _userLocalService.getUserByScreenName(
				TestPropsValues.getCompanyId(), screenName);

			Assert.assertFalse(
				_userLocalService.hasGroupUser(
					group.getGroupId(), user3.getUserId()));

			layout = LayoutTestUtil.updateLayoutPortletPreferences(
				layout, AccountPortletKeys.ACCOUNT_ENTRIES_MANAGEMENT,
				HashMapBuilder.put(
					"enableAutomaticSiteMembership", "true"
				).build());

			screenName = StringUtil.toLowerCase(RandomTestUtil.randomString());

			_mvcActionCommand.processAction(
				_getMockLiferayPortletActionRequest(
					accountEntry, fileEntry, layout,
					AccountPortletKeys.ACCOUNT_ENTRIES_MANAGEMENT, screenName,
					user1),
				new MockLiferayPortletActionResponse());

			User user4 = _userLocalService.getUserByScreenName(
				TestPropsValues.getCompanyId(), screenName);

			Assert.assertTrue(
				_userLocalService.hasGroupUser(
					group.getGroupId(), user4.getUserId()));
		}
	}

	private MockLiferayPortletActionRequest _getMockLiferayPortletActionRequest(
			AccountEntry accountEntry, FileEntry fileEntry, Layout layout,
			String portletId, String screenName, User user)
		throws Exception {

		MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
			new MockLiferayPortletActionRequest();

		mockLiferayPortletActionRequest.setAttribute(
			JavaConstants.JAKARTA_PORTLET_CONFIG,
			PortletConfigFactoryUtil.create(
				_portletLocalService.getPortletById(portletId), null));
		mockLiferayPortletActionRequest.setAttribute(
			WebKeys.PORTLET_ID, portletId);
		mockLiferayPortletActionRequest.setAttribute(
			WebKeys.THEME_DISPLAY, _getThemeDisplay(layout, user));
		mockLiferayPortletActionRequest.setParameter(
			"accountEntryId", String.valueOf(accountEntry.getAccountEntryId()));
		mockLiferayPortletActionRequest.setParameter(
			"emailAddress", screenName + "@liferay.com");
		mockLiferayPortletActionRequest.setParameter(
			"fileEntryId", String.valueOf(fileEntry.getFileEntryId()));
		mockLiferayPortletActionRequest.setParameter(
			"firstName", RandomTestUtil.randomString());
		mockLiferayPortletActionRequest.setParameter(
			"languageId", LocaleUtil.toLanguageId(LocaleUtil.getDefault()));
		mockLiferayPortletActionRequest.setParameter(
			"lastName", RandomTestUtil.randomString());
		mockLiferayPortletActionRequest.setParameter("screenName", screenName);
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
	private CompanyLocalService _companyLocalService;

	@Inject
	private DLAppLocalService _dlAppLocalService;

	@Inject(filter = "mvc.command.name=/account_admin/add_account_user")
	private MVCActionCommand _mvcActionCommand;

	@Inject
	private PortletLocalService _portletLocalService;

	@Inject
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	@Inject
	private UserLocalService _userLocalService;

}