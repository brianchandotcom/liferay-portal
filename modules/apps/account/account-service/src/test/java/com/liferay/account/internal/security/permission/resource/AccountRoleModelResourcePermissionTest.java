/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.account.internal.security.permission.resource;

import com.liferay.account.constants.AccountActionKeys;
import com.liferay.account.model.AccountEntry;
import com.liferay.account.model.AccountRole;
import com.liferay.account.role.AccountRolePermissionThreadLocal;
import com.liferay.account.service.AccountEntryLocalService;
import com.liferay.account.service.AccountRoleLocalService;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.resource.ModelResourcePermission;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.Mockito;

/**
 * @author Shuyang Zhou
 */
public class AccountRoleModelResourcePermissionTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	@TestInfo("LPD-124673")
	public void testContains() throws Exception {
		AccountRoleModelResourcePermission accountRoleModelResourcePermission =
			new AccountRoleModelResourcePermission();

		AccountEntryLocalService accountEntryLocalService = Mockito.mock(
			AccountEntryLocalService.class);

		long accountEntryId = RandomTestUtil.randomLong();

		Mockito.when(
			accountEntryLocalService.getAccountEntry(accountEntryId)
		).thenReturn(
			Mockito.mock(AccountEntry.class)
		);

		ReflectionTestUtil.setFieldValue(
			accountRoleModelResourcePermission, "_accountEntryLocalService",
			accountEntryLocalService);

		AccountRoleLocalService accountRoleLocalService = Mockito.mock(
			AccountRoleLocalService.class);

		AccountRole accountRole = Mockito.mock(AccountRole.class);
		long companyId = RandomTestUtil.randomLong();

		Mockito.when(
			accountRole.getCompanyId()
		).thenReturn(
			companyId
		);

		Mockito.when(
			accountRole.getRole()
		).thenReturn(
			Mockito.mock(Role.class)
		);

		long accountRoleId = RandomTestUtil.randomLong();

		Mockito.when(
			accountRoleLocalService.fetchAccountRole(accountRoleId)
		).thenReturn(
			accountRole
		);

		ReflectionTestUtil.setFieldValue(
			accountRoleModelResourcePermission, "_accountRoleLocalService",
			accountRoleLocalService);

		ModelResourcePermission<AccountEntry>
			accountEntryModelResourcePermission = Mockito.mock(
				ModelResourcePermission.class);

		Mockito.when(
			accountEntryModelResourcePermission.contains(
				Mockito.any(), Mockito.eq(accountEntryId),
				Mockito.eq(AccountActionKeys.ASSIGN_USERS))
		).thenReturn(
			true
		);

		ReflectionTestUtil.setFieldValue(
			accountRoleModelResourcePermission,
			"_accountEntryModelResourcePermission",
			accountEntryModelResourcePermission);

		try (SafeCloseable safeCloseable =
				AccountRolePermissionThreadLocal.
					setAccountEntryIdWithSafeCloseable(accountEntryId)) {

			// Shared account role from a different company

			Assert.assertFalse(
				accountRoleModelResourcePermission.contains(
					_mockPermissionChecker(companyId + 1, false), accountRoleId,
					AccountActionKeys.ASSIGN_USERS));
			Assert.assertTrue(
				accountRoleModelResourcePermission.contains(
					_mockPermissionChecker(companyId + 1, true), accountRoleId,
					AccountActionKeys.ASSIGN_USERS));

			// Shared account role from the same company

			Assert.assertTrue(
				accountRoleModelResourcePermission.contains(
					_mockPermissionChecker(companyId, false), accountRoleId,
					AccountActionKeys.ASSIGN_USERS));
		}
	}

	private PermissionChecker _mockPermissionChecker(
		long companyId, boolean omniadmin) {

		PermissionChecker permissionChecker = Mockito.mock(
			PermissionChecker.class);

		Mockito.when(
			permissionChecker.getCompanyId()
		).thenReturn(
			companyId
		);

		Mockito.when(
			permissionChecker.isOmniadmin()
		).thenReturn(
			omniadmin
		);

		return permissionChecker;
	}

}