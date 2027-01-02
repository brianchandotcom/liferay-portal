/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.user.associated.data.web.internal.security.permission.resource.logic;

import com.liferay.portal.background.task.model.BackgroundTask;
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
public class UADExportBackgroundTaskExecutorModelResourcePermissionLogicTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	@TestInfo("LPD-124676")
	public void testContains() throws Exception {
		PermissionChecker permissionChecker = Mockito.mock(
			PermissionChecker.class);

		Mockito.when(
			permissionChecker.isCompanyAdmin()
		).thenReturn(
			true
		);

		long companyId = RandomTestUtil.randomLong();

		Mockito.when(
			permissionChecker.isCompanyAdmin(companyId)
		).thenReturn(
			true
		);

		// Background task from a different company

		BackgroundTask backgroundTask = Mockito.mock(BackgroundTask.class);

		Mockito.when(
			backgroundTask.getCompanyId()
		).thenReturn(
			companyId + 1
		);

		UADExportBackgroundTaskExecutorModelResourcePermissionLogic
			uadExportBackgroundTaskExecutorModelResourcePermissionLogic =
				new UADExportBackgroundTaskExecutorModelResourcePermissionLogic();

		Assert.assertFalse(
			uadExportBackgroundTaskExecutorModelResourcePermissionLogic.
				contains(
					permissionChecker, BackgroundTask.class.getName(),
					backgroundTask, ActionKeys.VIEW));

		// Background task from the same company

		Mockito.when(
			backgroundTask.getCompanyId()
		).thenReturn(
			companyId
		);

		Assert.assertTrue(
			uadExportBackgroundTaskExecutorModelResourcePermissionLogic.
				contains(
					permissionChecker, BackgroundTask.class.getName(),
					backgroundTask, ActionKeys.VIEW));
	}

}