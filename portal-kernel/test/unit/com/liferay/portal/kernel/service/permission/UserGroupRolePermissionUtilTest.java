/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.kernel.service.permission;

import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.util.RandomTestUtil;

import org.junit.Assert;
import org.junit.Test;

import org.mockito.Mockito;

/**
 * @author Shuyang Zhou
 */
public class UserGroupRolePermissionUtilTest {

	@Test
	@TestInfo("LPD-124672")
	public void testContains() throws Exception {
		long companyId = RandomTestUtil.randomLong();
		Role role = Mockito.mock(Role.class);

		Mockito.when(
			role.getCompanyId()
		).thenReturn(
			companyId
		);

		Mockito.when(
			role.getType()
		).thenReturn(
			RoleConstants.TYPE_SITE
		);

		Group group = Mockito.mock(Group.class);

		// Role from a different company

		Assert.assertFalse(
			UserGroupRolePermissionUtil.contains(
				_mockPermissionChecker(companyId + 1, false), group, role));
		Assert.assertTrue(
			UserGroupRolePermissionUtil.contains(
				_mockPermissionChecker(companyId + 1, true), group, role));

		// Role from the same company

		Assert.assertTrue(
			UserGroupRolePermissionUtil.contains(
				_mockPermissionChecker(companyId, false), group, role));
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
			permissionChecker.isCompanyAdmin()
		).thenReturn(
			true
		);

		Mockito.when(
			permissionChecker.isGroupOwner(Mockito.anyLong())
		).thenReturn(
			true
		);

		Mockito.when(
			permissionChecker.isOmniadmin()
		).thenReturn(
			omniadmin
		);

		return permissionChecker;
	}

}