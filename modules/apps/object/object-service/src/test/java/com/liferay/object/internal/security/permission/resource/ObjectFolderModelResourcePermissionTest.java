/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.object.internal.security.permission.resource;

import com.liferay.object.model.ObjectFolder;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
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
public class ObjectFolderModelResourcePermissionTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	@TestInfo("LPD-124674")
	public void testContains() throws Exception {
		long companyId = RandomTestUtil.randomLong();
		ObjectFolder objectFolder = Mockito.mock(ObjectFolder.class);

		Mockito.when(
			objectFolder.getCompanyId()
		).thenReturn(
			companyId
		);

		Mockito.when(
			objectFolder.isDefault()
		).thenReturn(
			true
		);

		// Default object folder from a different company

		Assert.assertFalse(
			_objectFolderModelResourcePermission.contains(
				_mockPermissionChecker(companyId + 1, false), objectFolder,
				ActionKeys.VIEW));
		Assert.assertTrue(
			_objectFolderModelResourcePermission.contains(
				_mockPermissionChecker(companyId + 1, true), objectFolder,
				ActionKeys.VIEW));

		// Default object folder from the same company

		Assert.assertTrue(
			_objectFolderModelResourcePermission.contains(
				_mockPermissionChecker(companyId, false), objectFolder,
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

	private final ObjectFolderModelResourcePermission
		_objectFolderModelResourcePermission =
			new ObjectFolderModelResourcePermission();

}