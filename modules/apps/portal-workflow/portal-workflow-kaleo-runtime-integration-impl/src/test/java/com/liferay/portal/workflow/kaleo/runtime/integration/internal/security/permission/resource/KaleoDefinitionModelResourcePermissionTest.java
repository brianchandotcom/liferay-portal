/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.workflow.kaleo.runtime.integration.internal.security.permission.resource;

import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;
import com.liferay.portal.workflow.kaleo.model.KaleoDefinition;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.Mockito;

/**
 * @author Shuyang Zhou
 */
public class KaleoDefinitionModelResourcePermissionTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	@TestInfo("LPD-124676")
	public void testContains() throws Exception {
		long companyId = RandomTestUtil.randomLong();
		KaleoDefinition kaleoDefinition = Mockito.mock(KaleoDefinition.class);

		Mockito.when(
			kaleoDefinition.getCompanyId()
		).thenReturn(
			companyId
		);

		// Kaleo definition from a different company

		Assert.assertFalse(
			_kaleoDefinitionModelResourcePermission.contains(
				_mockPermissionChecker(companyId + 1, false), kaleoDefinition,
				ActionKeys.VIEW));
		Assert.assertTrue(
			_kaleoDefinitionModelResourcePermission.contains(
				_mockPermissionChecker(companyId + 1, true), kaleoDefinition,
				ActionKeys.VIEW));

		// Kaleo definition from the same company

		Assert.assertTrue(
			_kaleoDefinitionModelResourcePermission.contains(
				_mockPermissionChecker(companyId, false), kaleoDefinition,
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
			permissionChecker.isCompanyAdmin()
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

	private final KaleoDefinitionModelResourcePermission
		_kaleoDefinitionModelResourcePermission =
			new KaleoDefinitionModelResourcePermission();

}