/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.commerce.internal.model.listener.test;

import com.liferay.account.constants.AccountConstants;
import com.liferay.account.constants.AccountRoleConstants;
import com.liferay.account.model.AccountEntry;
import com.liferay.account.service.AccountEntryLocalService;
import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.service.UserGroupRoleLocalService;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Balazs Breier
 */
@RunWith(Arquillian.class)
public class UserGroupRoleModelListenerTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Test
	public void testOnAfterCreate() throws Exception {
		AccountEntry accountEntry = _addAccountEntry(
			AccountConstants.ACCOUNT_ENTRY_TYPE_BUSINESS);
		Role accountSupplierRole = _roleLocalService.getRole(
			TestPropsValues.getCompanyId(),
			AccountRoleConstants.ROLE_NAME_ACCOUNT_SUPPLIER);
		User user = UserTestUtil.addUser();

		_userGroupRoleLocalService.addUserGroupRoles(
			user.getUserId(), accountEntry.getAccountEntryGroupId(),
			new long[] {accountSupplierRole.getRoleId()});

		Role supplierRole = _roleLocalService.getRole(
			TestPropsValues.getCompanyId(),
			AccountRoleConstants.ROLE_NAME_SUPPLIER);

		Assert.assertFalse(
			_roleLocalService.hasUserRole(
				user.getUserId(), supplierRole.getRoleId()));

		accountEntry = _addAccountEntry(
			AccountConstants.ACCOUNT_ENTRY_TYPE_SUPPLIER);

		_userGroupRoleLocalService.addUserGroupRoles(
			user.getUserId(), accountEntry.getAccountEntryGroupId(),
			new long[] {accountSupplierRole.getRoleId()});

		Assert.assertTrue(
			_roleLocalService.hasUserRole(
				user.getUserId(), supplierRole.getRoleId()));
	}

	private AccountEntry _addAccountEntry(String type) throws Exception {
		return _accountEntryLocalService.addAccountEntry(
			StringPool.BLANK, TestPropsValues.getUserId(),
			AccountConstants.PARENT_ACCOUNT_ENTRY_ID_DEFAULT,
			RandomTestUtil.randomString(), RandomTestUtil.randomString(), null,
			RandomTestUtil.randomString() + "@liferay.com", null,
			RandomTestUtil.randomString(), type,
			WorkflowConstants.STATUS_APPROVED,
			ServiceContextTestUtil.getServiceContext(
				TestPropsValues.getGroupId()));
	}

	@Inject
	private AccountEntryLocalService _accountEntryLocalService;

	@Inject
	private RoleLocalService _roleLocalService;

	@Inject
	private UserGroupRoleLocalService _userGroupRoleLocalService;

}