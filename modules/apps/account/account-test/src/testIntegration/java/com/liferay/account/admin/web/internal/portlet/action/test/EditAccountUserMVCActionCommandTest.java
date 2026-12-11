/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.account.admin.web.internal.portlet.action.test;

import com.liferay.account.constants.AccountRoleConstants;
import com.liferay.account.model.AccountEntry;
import com.liferay.account.model.AccountRole;
import com.liferay.account.service.AccountRoleLocalService;
import com.liferay.account.service.test.util.AccountEntryArgs;
import com.liferay.account.service.test.util.AccountEntryTestUtil;
import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCActionCommand;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionResponse;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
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
 * @author Stefano Motta
 */
@RunWith(Arquillian.class)
public class EditAccountUserMVCActionCommandTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Test
	public void testProcessAction() throws Exception {
		User user1 = UserTestUtil.addUser();

		AccountEntry accountEntry = AccountEntryTestUtil.addAccountEntry(
			AccountEntryArgs.withUsers(user1));

		Role role = _roleLocalService.getRole(
			TestPropsValues.getCompanyId(),
			AccountRoleConstants.REQUIRED_ROLE_NAME_ACCOUNT_ADMINISTRATOR);

		AccountRole accountRole =
			_accountRoleLocalService.getAccountRoleByRoleId(role.getRoleId());

		User user2 = UserTestUtil.addUser();

		_accountRoleLocalService.associateUser(
			accountEntry.getAccountEntryId(), accountRole.getAccountRoleId(),
			user2.getUserId());

		String firstName = RandomTestUtil.randomString();

		_mvcActionCommand.processAction(
			_getMockLiferayPortletActionRequest(
				accountEntry, user1, firstName, user2),
			new MockLiferayPortletActionResponse());

		user1 = _userLocalService.getUser(user1.getUserId());

		Assert.assertEquals(firstName, user1.getFirstName());

		User user3 = UserTestUtil.addUser();

		try {
			_mvcActionCommand.processAction(
				_getMockLiferayPortletActionRequest(
					accountEntry, user3, RandomTestUtil.randomString(), user2),
				new MockLiferayPortletActionResponse());

			Assert.fail();
		}
		catch (PortletException portletException) {
			Assert.assertTrue(
				portletException.getCause() instanceof PrincipalException);
		}

		firstName = user3.getFirstName();

		user3 = _userLocalService.getUser(user3.getUserId());

		Assert.assertEquals(firstName, user3.getFirstName());
	}

	private MockLiferayPortletActionRequest _getMockLiferayPortletActionRequest(
		AccountEntry accountEntry, User accountUser, String firstName,
		User user) {

		MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
			new MockLiferayPortletActionRequest();

		mockLiferayPortletActionRequest.setAttribute(WebKeys.USER, user);
		mockLiferayPortletActionRequest.setParameter(
			"accountEntryId", String.valueOf(accountEntry.getAccountEntryId()));
		mockLiferayPortletActionRequest.setParameter(
			"accountUserId", String.valueOf(accountUser.getUserId()));
		mockLiferayPortletActionRequest.setParameter("firstName", firstName);
		mockLiferayPortletActionRequest.setParameter(
			"languageId", LocaleUtil.toLanguageId(LocaleUtil.getDefault()));
		mockLiferayPortletActionRequest.setParameter(
			"lastName", accountUser.getLastName());

		return mockLiferayPortletActionRequest;
	}

	@Inject
	private AccountRoleLocalService _accountRoleLocalService;

	@Inject(filter = "mvc.command.name=/account_admin/edit_account_user")
	private MVCActionCommand _mvcActionCommand;

	@Inject
	private RoleLocalService _roleLocalService;

	@Inject
	private UserLocalService _userLocalService;

}