/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.sharing.internal.security.permission;

import com.liferay.asset.kernel.model.AssetEntry;
import com.liferay.asset.kernel.service.AssetEntryLocalService;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;
import com.liferay.sharing.service.SharingEntryLocalService;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.Mockito;

/**
 * @author Shuyang Zhou
 */
public class SharingPermissionImplTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	@TestInfo("LPD-124675")
	public void testContainsManageCollaboratorsPermission() throws Exception {
		long classNameId = RandomTestUtil.randomLong();
		long classPK = RandomTestUtil.randomLong();
		long companyId = RandomTestUtil.randomLong();

		SharingPermissionImpl sharingPermissionImpl =
			_createSharingPermissionImpl(classNameId, classPK, companyId);

		// Asset entry from a different company

		Assert.assertFalse(
			sharingPermissionImpl.containsManageCollaboratorsPermission(
				_mockPermissionChecker(companyId + 1, false), classNameId,
				classPK, RandomTestUtil.randomLong()));
		Assert.assertTrue(
			sharingPermissionImpl.containsManageCollaboratorsPermission(
				_mockPermissionChecker(companyId + 1, true), classNameId,
				classPK, RandomTestUtil.randomLong()));

		// Asset entry from the same company

		Assert.assertTrue(
			sharingPermissionImpl.containsManageCollaboratorsPermission(
				_mockPermissionChecker(companyId, false), classNameId, classPK,
				RandomTestUtil.randomLong()));

		// Without an asset entry

		Assert.assertTrue(
			sharingPermissionImpl.containsManageCollaboratorsPermission(
				_mockPermissionChecker(companyId + 1, false), classNameId,
				classPK + 1, RandomTestUtil.randomLong()));
	}

	@Test
	@TestInfo("LPD-124675")
	public void testContainsSharePermission() {
		long classNameId = RandomTestUtil.randomLong();
		long classPK = RandomTestUtil.randomLong();
		long companyId = RandomTestUtil.randomLong();

		SharingPermissionImpl sharingPermissionImpl =
			_createSharingPermissionImpl(classNameId, classPK, companyId);

		// Asset entry from a different company

		Assert.assertFalse(
			sharingPermissionImpl.containsSharePermission(
				_mockPermissionChecker(companyId + 1, false), classNameId,
				classPK, RandomTestUtil.randomLong()));
		Assert.assertTrue(
			sharingPermissionImpl.containsSharePermission(
				_mockPermissionChecker(companyId + 1, true), classNameId,
				classPK, RandomTestUtil.randomLong()));

		// Asset entry from the same company

		Assert.assertTrue(
			sharingPermissionImpl.containsSharePermission(
				_mockPermissionChecker(companyId, false), classNameId, classPK,
				RandomTestUtil.randomLong()));
	}

	private SharingPermissionImpl _createSharingPermissionImpl(
		long classNameId, long classPK, long companyId) {

		SharingPermissionImpl sharingPermissionImpl =
			new SharingPermissionImpl();

		AssetEntryLocalService assetEntryLocalService = Mockito.mock(
			AssetEntryLocalService.class);

		AssetEntry assetEntry = Mockito.mock(AssetEntry.class);

		Mockito.when(
			assetEntry.getCompanyId()
		).thenReturn(
			companyId
		);

		Mockito.when(
			assetEntryLocalService.fetchEntry(classNameId, classPK)
		).thenReturn(
			assetEntry
		);

		ReflectionTestUtil.setFieldValue(
			sharingPermissionImpl, "_assetEntryLocalService",
			assetEntryLocalService);

		ReflectionTestUtil.setFieldValue(
			sharingPermissionImpl, "_sharingEntryLocalService",
			Mockito.mock(SharingEntryLocalService.class));

		return sharingPermissionImpl;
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
			permissionChecker.isGroupAdmin(Mockito.anyLong())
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