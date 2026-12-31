/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.account.internal.security.permission.resource;

import com.liferay.account.constants.AccountActionKeys;
import com.liferay.account.model.AccountEntry;
import com.liferay.account.model.AccountGroup;
import com.liferay.account.model.AccountGroupRel;
import com.liferay.account.service.AccountGroupLocalService;
import com.liferay.account.service.AccountGroupRelLocalService;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.resource.ModelResourcePermission;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.util.Collections;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.Mockito;

/**
 * @author Shuyang Zhou
 */
public class AccountGroupModelResourcePermissionTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	@TestInfo("LPD-124673")
	public void testContains() throws Exception {
		AccountGroupModelResourcePermission
			accountGroupModelResourcePermission =
				new AccountGroupModelResourcePermission();

		AccountGroupLocalService accountGroupLocalService = Mockito.mock(
			AccountGroupLocalService.class);

		AccountGroup accountGroup = Mockito.mock(AccountGroup.class);
		long companyId = RandomTestUtil.randomLong();

		Mockito.when(
			accountGroup.getCompanyId()
		).thenReturn(
			companyId
		);

		long accountGroupId = RandomTestUtil.randomLong();

		Mockito.when(
			accountGroupLocalService.fetchAccountGroup(accountGroupId)
		).thenReturn(
			accountGroup
		);

		ReflectionTestUtil.setFieldValue(
			accountGroupModelResourcePermission, "_accountGroupLocalService",
			accountGroupLocalService);

		AccountGroupRelLocalService accountGroupRelLocalService = Mockito.mock(
			AccountGroupRelLocalService.class);

		AccountGroupRel accountGroupRel = Mockito.mock(AccountGroupRel.class);

		Mockito.when(
			accountGroupRel.getClassName()
		).thenReturn(
			AccountEntry.class.getName()
		);

		Mockito.when(
			accountGroupRelLocalService.getAccountGroupRelsByAccountGroupId(
				accountGroupId)
		).thenReturn(
			Collections.singletonList(accountGroupRel)
		);

		ReflectionTestUtil.setFieldValue(
			accountGroupModelResourcePermission, "_accountGroupRelLocalService",
			accountGroupRelLocalService);

		ModelResourcePermission<AccountEntry>
			accountEntryModelResourcePermission = Mockito.mock(
				ModelResourcePermission.class);

		Mockito.when(
			accountEntryModelResourcePermission.contains(
				Mockito.any(), Mockito.anyLong(),
				Mockito.eq(AccountActionKeys.VIEW_ACCOUNT_GROUPS))
		).thenReturn(
			true
		);

		ReflectionTestUtil.setFieldValue(
			accountGroupModelResourcePermission,
			"_accountEntryModelResourcePermission",
			accountEntryModelResourcePermission);

		// Account group from a different company

		Assert.assertFalse(
			accountGroupModelResourcePermission.contains(
				_mockPermissionChecker(companyId + 1, false), accountGroupId,
				ActionKeys.VIEW));
		Assert.assertTrue(
			accountGroupModelResourcePermission.contains(
				_mockPermissionChecker(companyId + 1, true), accountGroupId,
				ActionKeys.VIEW));

		// Account group from the same company

		Assert.assertTrue(
			accountGroupModelResourcePermission.contains(
				_mockPermissionChecker(companyId, false), accountGroupId,
				ActionKeys.VIEW));

		// Missing account group

		Assert.assertFalse(
			accountGroupModelResourcePermission.contains(
				_mockPermissionChecker(companyId, false), accountGroupId + 1,
				ActionKeys.VIEW));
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