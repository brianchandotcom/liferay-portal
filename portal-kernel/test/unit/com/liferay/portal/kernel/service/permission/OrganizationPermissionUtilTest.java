/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.kernel.service.permission;

import com.liferay.portal.kernel.model.Organization;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.PortletKeys;

import org.junit.Assert;
import org.junit.Test;

import org.mockito.Mockito;

/**
 * @author Shuyang Zhou
 */
public class OrganizationPermissionUtilTest {

	@Test
	@TestInfo("LPD-124672")
	public void testContains() throws Exception {
		long companyId = RandomTestUtil.randomLong();
		Organization organization = Mockito.mock(Organization.class);

		Mockito.when(
			organization.getCompanyId()
		).thenReturn(
			companyId
		);

		Mockito.when(
			organization.getOrganizationId()
		).thenReturn(
			RandomTestUtil.randomLong()
		);

		// Organization from a different company

		Assert.assertFalse(
			OrganizationPermissionUtil.contains(
				_mockPermissionChecker(companyId + 1, false), organization,
				ActionKeys.ADD_ORGANIZATION));
		Assert.assertTrue(
			OrganizationPermissionUtil.contains(
				_mockPermissionChecker(companyId + 1, true), organization,
				ActionKeys.ADD_ORGANIZATION));

		// Organization from the same company

		Assert.assertTrue(
			OrganizationPermissionUtil.contains(
				_mockPermissionChecker(companyId, false), organization,
				ActionKeys.ADD_ORGANIZATION));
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
			permissionChecker.hasPermission(
				null, PortletKeys.PORTAL, PortletKeys.PORTAL,
				ActionKeys.ADD_ORGANIZATION)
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