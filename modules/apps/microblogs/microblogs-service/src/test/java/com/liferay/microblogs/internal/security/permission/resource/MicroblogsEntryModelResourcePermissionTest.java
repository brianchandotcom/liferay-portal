/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.microblogs.internal.security.permission.resource;

import com.liferay.microblogs.model.MicroblogsEntry;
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
public class MicroblogsEntryModelResourcePermissionTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	@TestInfo("LPD-124676")
	public void testContains() throws Exception {
		long companyId = RandomTestUtil.randomLong();
		MicroblogsEntry microblogsEntry = Mockito.mock(MicroblogsEntry.class);

		Mockito.when(
			microblogsEntry.getCompanyId()
		).thenReturn(
			companyId
		);

		// Microblogs entry from a different company

		Assert.assertFalse(
			_microblogsEntryModelResourcePermission.contains(
				_mockPermissionChecker(companyId + 1, false), microblogsEntry,
				ActionKeys.VIEW));
		Assert.assertTrue(
			_microblogsEntryModelResourcePermission.contains(
				_mockPermissionChecker(companyId + 1, true), microblogsEntry,
				ActionKeys.VIEW));

		// Microblogs entry from the same company

		Assert.assertTrue(
			_microblogsEntryModelResourcePermission.contains(
				_mockPermissionChecker(companyId, false), microblogsEntry,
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

	private final MicroblogsEntryModelResourcePermission
		_microblogsEntryModelResourcePermission =
			new MicroblogsEntryModelResourcePermission();

}