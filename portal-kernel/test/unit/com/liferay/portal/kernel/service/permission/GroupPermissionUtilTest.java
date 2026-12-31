/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.kernel.service.permission;

import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.GroupConstants;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.util.RandomTestUtil;

import org.junit.Assert;
import org.junit.Test;

import org.mockito.Mockito;

/**
 * @author Shuyang Zhou
 */
public class GroupPermissionUtilTest {

	@Test
	@TestInfo("LPD-124672")
	public void testContains() throws Exception {
		long companyId = RandomTestUtil.randomLong();
		Group group = Mockito.mock(Group.class);

		Mockito.when(
			group.getCompanyId()
		).thenReturn(
			companyId
		);

		Mockito.when(
			group.getType()
		).thenReturn(
			GroupConstants.TYPE_SITE_OPEN
		);

		// Open group from a different company

		Assert.assertFalse(
			GroupPermissionUtil.contains(
				_mockPermissionChecker(companyId + 1, false), group,
				ActionKeys.VIEW));
		Assert.assertTrue(
			GroupPermissionUtil.contains(
				_mockPermissionChecker(companyId + 1, true), group,
				ActionKeys.VIEW));

		// Open group from the same company

		Assert.assertTrue(
			GroupPermissionUtil.contains(
				_mockPermissionChecker(companyId, false), group,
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