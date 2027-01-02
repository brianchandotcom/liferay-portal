/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.object.internal.security.permission.resource;

import com.liferay.account.service.AccountEntryLocalService;
import com.liferay.account.service.AccountEntryOrganizationRelLocalService;
import com.liferay.depot.service.DepotEntryGroupRelLocalService;
import com.liferay.depot.service.DepotEntryLocalService;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.service.ObjectActionLocalService;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.object.service.ObjectEntryLocalService;
import com.liferay.object.service.ObjectFieldLocalService;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.resource.PortletResourcePermission;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.UserGroupRoleLocalService;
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
public class ObjectEntryModelResourcePermissionTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	@TestInfo("LPD-124674")
	public void testContains() throws Exception {
		long companyId = RandomTestUtil.randomLong();
		ObjectEntry objectEntry = Mockito.mock(ObjectEntry.class);

		Mockito.when(
			objectEntry.getCompanyId()
		).thenReturn(
			companyId
		);

		Mockito.when(
			objectEntry.getRootObjectEntryId()
		).thenReturn(
			RandomTestUtil.randomLong()
		);

		ObjectEntryModelResourcePermission objectEntryModelResourcePermission =
			new ObjectEntryModelResourcePermission(
				Mockito.mock(AccountEntryLocalService.class),
				Mockito.mock(AccountEntryOrganizationRelLocalService.class),
				Mockito.mock(DepotEntryGroupRelLocalService.class),
				Mockito.mock(DepotEntryLocalService.class),
				Mockito.mock(GroupLocalService.class),
				RandomTestUtil.randomString(),
				Mockito.mock(ObjectActionLocalService.class),
				Mockito.mock(ObjectDefinitionLocalService.class),
				Mockito.mock(ObjectEntryLocalService.class), () -> null,
				Mockito.mock(ObjectFieldLocalService.class),
				Mockito.mock(PortletResourcePermission.class),
				Mockito.mock(ResourcePermissionLocalService.class),
				Mockito.mock(UserGroupRoleLocalService.class));

		// Object entry without a root from a different company

		Assert.assertFalse(
			objectEntryModelResourcePermission.contains(
				_mockPermissionChecker(companyId + 1, false), objectEntry,
				ActionKeys.VIEW));
		Assert.assertTrue(
			objectEntryModelResourcePermission.contains(
				_mockPermissionChecker(companyId + 1, true), objectEntry,
				ActionKeys.VIEW));

		// Object entry without a root from the same company

		Assert.assertTrue(
			objectEntryModelResourcePermission.contains(
				_mockPermissionChecker(companyId, false), objectEntry,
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