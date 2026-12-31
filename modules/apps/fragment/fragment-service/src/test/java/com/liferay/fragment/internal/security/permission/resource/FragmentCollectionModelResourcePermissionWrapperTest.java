/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.fragment.internal.security.permission.resource;

import com.liferay.fragment.model.FragmentCollection;
import com.liferay.fragment.service.FragmentCollectionLocalService;
import com.liferay.portal.kernel.model.GroupConstants;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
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
public class FragmentCollectionModelResourcePermissionWrapperTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	@TestInfo("LPD-124676")
	public void testContains() throws Exception {
		long companyId = RandomTestUtil.randomLong();

		FragmentCollection fragmentCollection = Mockito.mock(
			FragmentCollection.class);

		Mockito.when(
			fragmentCollection.getCompanyId()
		).thenReturn(
			companyId
		);

		Mockito.when(
			fragmentCollection.getGroupId()
		).thenReturn(
			RandomTestUtil.randomLong()
		);

		FragmentCollectionModelResourcePermissionWrapper
			fragmentCollectionModelResourcePermissionWrapper =
				new FragmentCollectionModelResourcePermissionWrapper();

		ReflectionTestUtil.setFieldValue(
			fragmentCollectionModelResourcePermissionWrapper,
			"_fragmentCollectionLocalService",
			Mockito.mock(FragmentCollectionLocalService.class));

		// Fragment collection from a different company

		Assert.assertFalse(
			fragmentCollectionModelResourcePermissionWrapper.contains(
				_mockPermissionChecker(companyId + 1, false),
				fragmentCollection, ActionKeys.VIEW));
		Assert.assertTrue(
			fragmentCollectionModelResourcePermissionWrapper.contains(
				_mockPermissionChecker(companyId + 1, true), fragmentCollection,
				ActionKeys.VIEW));

		// Fragment collection from the same company

		Assert.assertTrue(
			fragmentCollectionModelResourcePermissionWrapper.contains(
				_mockPermissionChecker(companyId, false), fragmentCollection,
				ActionKeys.VIEW));

		// System fragment collection from a different company

		Mockito.when(
			fragmentCollection.getGroupId()
		).thenReturn(
			GroupConstants.DEFAULT_PARENT_GROUP_ID
		);

		Assert.assertTrue(
			fragmentCollectionModelResourcePermissionWrapper.contains(
				_mockPermissionChecker(companyId + 1, false),
				fragmentCollection, ActionKeys.VIEW));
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