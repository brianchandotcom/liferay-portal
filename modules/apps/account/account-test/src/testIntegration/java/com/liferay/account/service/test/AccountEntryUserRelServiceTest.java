/**
 * SPDX-FileCopyrightText: (c) 2023 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.account.service.test;

import com.liferay.account.constants.AccountActionKeys;
import com.liferay.account.constants.AccountConstants;
import com.liferay.account.model.AccountEntry;
import com.liferay.account.model.AccountRole;
import com.liferay.account.service.AccountEntryUserRelLocalService;
import com.liferay.account.service.AccountEntryUserRelService;
import com.liferay.account.service.AccountRoleLocalService;
import com.liferay.account.service.test.util.AccountEntryTestUtil;
import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.portal.kernel.exception.RoleAssignmentException;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.UserGroupRoleLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.CompanyTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import org.junit.AfterClass;
import org.junit.Assert;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.springframework.mock.web.MockHttpServletRequest;

/**
 * @author Jürgen Kappler
 */
@RunWith(Arquillian.class)
public class AccountEntryUserRelServiceTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@BeforeClass
	public static void setUpClass() throws Exception {
		_company = CompanyTestUtil.addCompany();
	}

	@AfterClass
	public static void tearDownClass() throws Exception {
		_companyLocalService.deleteCompany(_company);
	}

	@Before
	public void setUp() throws Exception {
		_accountEntry = AccountEntryTestUtil.addAccountEntry();

		_accountRole = _accountRoleLocalService.addAccountRole(
			RandomTestUtil.randomString(), TestPropsValues.getUserId(),
			_accountEntry.getAccountEntryId(), RandomTestUtil.randomString(),
			null, null);

		_user = UserTestUtil.addUser();

		_accountEntryUserRelLocalService.addAccountEntryUserRel(
			_accountEntry.getAccountEntryId(), _user.getUserId());

		_accountRoleLocalService.associateUser(
			_accountEntry.getAccountEntryId(), _accountRole.getAccountRoleId(),
			_user.getUserId());

		_serviceContext = ServiceContextTestUtil.getServiceContext();

		_serviceContext.setRequest(new MockHttpServletRequest());

		UserTestUtil.setUser(_user);
	}

	@Test
	public void testAddAccountEntryUserRelByEmailAddress() throws Exception {
		try {
			_accountEntryUserRelService.addAccountEntryUserRelByEmailAddress(
				_accountEntry.getAccountEntryId(), _user.getEmailAddress(),
				new long[0], _user.getExternalReferenceCode(), _serviceContext);

			Assert.fail();
		}
		catch (PrincipalException principalException) {
			Assert.assertNotNull(principalException);
		}

		try {
			_accountEntryUserRelService.addAccountEntryUserRelByEmailAddress(
				_accountEntry.getAccountEntryId(),
				"A" + RandomTestUtil.randomString() + "@liferay.com",
				new long[0], RandomTestUtil.randomString(), _serviceContext);

			Assert.fail();
		}
		catch (PrincipalException principalException) {
			Assert.assertNotNull(principalException);
		}

		_addResourcePermission(AccountActionKeys.ASSIGN_USERS);

		try {
			_accountEntryUserRelService.addAccountEntryUserRelByEmailAddress(
				_accountEntry.getAccountEntryId(),
				"A" + RandomTestUtil.randomString() + "@liferay.com",
				new long[0], RandomTestUtil.randomString(), _serviceContext);

			Assert.fail();
		}
		catch (PrincipalException principalException) {
			Assert.assertNotNull(principalException);
		}

		_addResourcePermission(AccountActionKeys.ADD_USER);

		_accountEntryUserRelService.addAccountEntryUserRelByEmailAddress(
			_accountEntry.getAccountEntryId(),
			"A" + RandomTestUtil.randomString() + "@liferay.com", new long[0],
			RandomTestUtil.randomString(), _serviceContext);

		AccountRole accountRole1 = _accountRoleLocalService.addAccountRole(
			RandomTestUtil.randomString(), TestPropsValues.getUserId(),
			_accountEntry.getAccountEntryId(), RandomTestUtil.randomString(),
			null, null);

		_accountEntryUserRelService.addAccountEntryUserRelByEmailAddress(
			_accountEntry.getAccountEntryId(), _user.getEmailAddress(),
			new long[] {accountRole1.getAccountRoleId()}, null,
			_serviceContext);

		Assert.assertTrue(
			_userGroupRoleLocalService.hasUserGroupRole(
				_user.getUserId(), _accountEntry.getAccountEntryGroupId(),
				accountRole1.getRoleId()));

		AccountEntry accountEntry = AccountEntryTestUtil.addAccountEntry();

		AccountRole accountRole2 = _accountRoleLocalService.addAccountRole(
			RandomTestUtil.randomString(), TestPropsValues.getUserId(),
			accountEntry.getAccountEntryId(), RandomTestUtil.randomString(),
			null, null);

		Assert.assertThrows(
			PrincipalException.class,
			() ->
				_accountEntryUserRelService.
					addAccountEntryUserRelByEmailAddress(
						_accountEntry.getAccountEntryId(),
						_user.getEmailAddress(),
						new long[] {accountRole2.getAccountRoleId()}, null,
						_serviceContext));

		Assert.assertFalse(
			_userGroupRoleLocalService.hasUserGroupRole(
				_user.getUserId(), _accountEntry.getAccountEntryGroupId(),
				accountRole2.getRoleId()));

		User companyAdminUser = UserTestUtil.getAdminUser(
			_company.getCompanyId());

		AccountRole accountRole3 = _accountRoleLocalService.addAccountRole(
			RandomTestUtil.randomString(), companyAdminUser.getUserId(),
			AccountConstants.ACCOUNT_ENTRY_ID_DEFAULT,
			RandomTestUtil.randomString(), null, null);

		Assert.assertThrows(
			RoleAssignmentException.class,
			() ->
				_accountEntryUserRelService.
					addAccountEntryUserRelByEmailAddress(
						_accountEntry.getAccountEntryId(),
						_user.getEmailAddress(),
						new long[] {accountRole3.getAccountRoleId()}, null,
						_serviceContext));

		Assert.assertFalse(
			_userGroupRoleLocalService.hasUserGroupRole(
				_user.getUserId(), _accountEntry.getAccountEntryGroupId(),
				accountRole3.getRoleId()));

		String emailAddress =
			"A" + RandomTestUtil.randomString() + "@liferay.com";

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(
				_company.getCompanyId(), _company.getGroupId(),
				_user.getUserId());

		serviceContext.setRequest(new MockHttpServletRequest());

		_accountEntryUserRelService.addAccountEntryUserRelByEmailAddress(
			_accountEntry.getAccountEntryId(), emailAddress, new long[0], null,
			serviceContext);

		Assert.assertNotNull(
			_userLocalService.fetchUserByEmailAddress(
				_accountEntry.getCompanyId(), emailAddress));
		Assert.assertNull(
			_userLocalService.fetchUserByEmailAddress(
				_company.getCompanyId(), emailAddress));
	}

	@Test
	public void testAddUserInvitationTicket() throws Exception {
		try {
			_accountEntryUserRelService.addUserInvitationTicket(
				_accountEntry.getAccountEntryId(), null,
				"A" + RandomTestUtil.randomString() + "@liferay.com", _user,
				_serviceContext);

			Assert.fail();
		}
		catch (PrincipalException principalException) {
			Assert.assertNotNull(principalException);
		}

		_addResourcePermission(AccountActionKeys.INVITE_USER);

		_accountEntryUserRelService.addUserInvitationTicket(
			_accountEntry.getAccountEntryId(), null,
			"A" + RandomTestUtil.randomString() + "@liferay.com", _user,
			_serviceContext);

		AccountRole accountRole1 = _accountRoleLocalService.addAccountRole(
			RandomTestUtil.randomString(), TestPropsValues.getUserId(),
			_accountEntry.getAccountEntryId(), RandomTestUtil.randomString(),
			null, null);

		Assert.assertThrows(
			PrincipalException.class,
			() -> _accountEntryUserRelService.addUserInvitationTicket(
				_accountEntry.getAccountEntryId(),
				new long[] {accountRole1.getAccountRoleId()},
				"A" + RandomTestUtil.randomString() + "@liferay.com", _user,
				_serviceContext));

		_addResourcePermission(AccountActionKeys.ASSIGN_USERS);

		_accountEntryUserRelService.addUserInvitationTicket(
			_accountEntry.getAccountEntryId(),
			new long[] {accountRole1.getAccountRoleId()},
			"A" + RandomTestUtil.randomString() + "@liferay.com", _user,
			_serviceContext);

		AccountEntry accountEntry = AccountEntryTestUtil.addAccountEntry();

		AccountRole accountRole2 = _accountRoleLocalService.addAccountRole(
			RandomTestUtil.randomString(), TestPropsValues.getUserId(),
			accountEntry.getAccountEntryId(), RandomTestUtil.randomString(),
			null, null);

		Assert.assertThrows(
			PrincipalException.class,
			() -> _accountEntryUserRelService.addUserInvitationTicket(
				_accountEntry.getAccountEntryId(),
				new long[] {accountRole2.getAccountRoleId()},
				"A" + RandomTestUtil.randomString() + "@liferay.com", _user,
				_serviceContext));
	}

	@Test
	public void testInviteUser() throws Exception {
		try {
			_accountEntryUserRelService.inviteUser(
				_accountEntry.getAccountEntryId(), null,
				"A" + RandomTestUtil.randomString() + "@liferay.com", _user,
				_serviceContext);

			Assert.fail();
		}
		catch (PrincipalException principalException) {
			Assert.assertNotNull(principalException);
		}

		_addResourcePermission(AccountActionKeys.INVITE_USER);

		_accountEntryUserRelService.inviteUser(
			_accountEntry.getAccountEntryId(), null,
			"A" + RandomTestUtil.randomString() + "@liferay.com", _user,
			_serviceContext);

		AccountRole accountRole1 = _accountRoleLocalService.addAccountRole(
			RandomTestUtil.randomString(), TestPropsValues.getUserId(),
			_accountEntry.getAccountEntryId(), RandomTestUtil.randomString(),
			null, null);

		Assert.assertThrows(
			PrincipalException.class,
			() -> _accountEntryUserRelService.inviteUser(
				_accountEntry.getAccountEntryId(),
				new long[] {accountRole1.getAccountRoleId()},
				_user.getEmailAddress(), _user, _serviceContext));

		Assert.assertFalse(
			_userGroupRoleLocalService.hasUserGroupRole(
				_user.getUserId(), _accountEntry.getAccountEntryGroupId(),
				accountRole1.getRoleId()));

		_addResourcePermission(AccountActionKeys.ASSIGN_USERS);

		_accountEntryUserRelService.inviteUser(
			_accountEntry.getAccountEntryId(),
			new long[] {accountRole1.getAccountRoleId()},
			_user.getEmailAddress(), _user, _serviceContext);

		Assert.assertTrue(
			_userGroupRoleLocalService.hasUserGroupRole(
				_user.getUserId(), _accountEntry.getAccountEntryGroupId(),
				accountRole1.getRoleId()));

		AccountEntry accountEntry = AccountEntryTestUtil.addAccountEntry();

		AccountRole accountRole2 = _accountRoleLocalService.addAccountRole(
			RandomTestUtil.randomString(), TestPropsValues.getUserId(),
			accountEntry.getAccountEntryId(), RandomTestUtil.randomString(),
			null, null);

		Assert.assertThrows(
			PrincipalException.class,
			() -> _accountEntryUserRelService.inviteUser(
				_accountEntry.getAccountEntryId(),
				new long[] {accountRole2.getAccountRoleId()},
				_user.getEmailAddress(), _user, _serviceContext));

		Assert.assertFalse(
			_userGroupRoleLocalService.hasUserGroupRole(
				_user.getUserId(), _accountEntry.getAccountEntryGroupId(),
				accountRole2.getRoleId()));
	}

	@Test
	public void testUpdateAccountEntryUserRels() throws Exception {
		long accountEntryId = _accountEntry.getAccountEntryId();
		User user = UserTestUtil.addUser();

		try {
			_accountEntryUserRelService.updateAccountEntryUserRels(
				new long[] {accountEntryId}, new long[0], user.getUserId());

			Assert.fail();
		}
		catch (PrincipalException principalException) {
			Assert.assertNotNull(principalException);
		}

		Assert.assertFalse(
			_accountEntryUserRelLocalService.hasAccountEntryUserRel(
				accountEntryId, user.getUserId()));

		_addResourcePermission(AccountActionKeys.ASSIGN_USERS);

		_accountEntryUserRelService.updateAccountEntryUserRels(
			new long[] {accountEntryId}, new long[0], user.getUserId());

		Assert.assertTrue(
			_accountEntryUserRelLocalService.hasAccountEntryUserRel(
				accountEntryId, user.getUserId()));

		try {
			_accountEntryUserRelService.updateAccountEntryUserRels(
				new long[0], new long[] {accountEntryId}, user.getUserId());

			Assert.fail();
		}
		catch (PrincipalException principalException) {
			Assert.assertNotNull(principalException);
		}

		Assert.assertTrue(
			_accountEntryUserRelLocalService.hasAccountEntryUserRel(
				accountEntryId, user.getUserId()));

		_addResourcePermission(AccountActionKeys.UNASSIGN_USERS);

		_accountEntryUserRelService.updateAccountEntryUserRels(
			new long[0], new long[] {accountEntryId}, user.getUserId());

		Assert.assertFalse(
			_accountEntryUserRelLocalService.hasAccountEntryUserRel(
				accountEntryId, user.getUserId()));
	}

	private void _addResourcePermission(String actionId) throws Exception {
		_resourcePermissionLocalService.addResourcePermission(
			TestPropsValues.getCompanyId(), AccountEntry.class.getName(),
			ResourceConstants.SCOPE_COMPANY,
			String.valueOf(TestPropsValues.getCompanyId()),
			_accountRole.getRoleId(), actionId);
	}

	private static Company _company;

	@Inject
	private static CompanyLocalService _companyLocalService;

	private AccountEntry _accountEntry;

	@Inject
	private AccountEntryUserRelLocalService _accountEntryUserRelLocalService;

	@Inject
	private AccountEntryUserRelService _accountEntryUserRelService;

	private AccountRole _accountRole;

	@Inject
	private AccountRoleLocalService _accountRoleLocalService;

	@Inject
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	private ServiceContext _serviceContext;
	private User _user;

	@Inject
	private UserGroupRoleLocalService _userGroupRoleLocalService;

	@Inject
	private UserLocalService _userLocalService;

}