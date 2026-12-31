/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.object.internal.security.permission.resource;

import com.liferay.account.model.AccountEntry;
import com.liferay.account.service.AccountEntryLocalService;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.OrganizationLocalService;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.util.Collections;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.Mockito;

/**
 * @author Shuyang Zhou
 */
public class ObjectEntryPortletResourcePermissionLogicTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	@TestInfo("LPD-124674")
	public void testContains() throws Exception {
		ObjectDefinitionLocalService objectDefinitionLocalService =
			Mockito.mock(ObjectDefinitionLocalService.class);

		ObjectDefinition objectDefinition = Mockito.mock(
			ObjectDefinition.class);

		Mockito.when(
			objectDefinition.isAccountEntryRestricted()
		).thenReturn(
			true
		);

		long objectDefinitionId = RandomTestUtil.randomLong();

		Mockito.when(
			objectDefinitionLocalService.getObjectDefinition(objectDefinitionId)
		).thenReturn(
			objectDefinition
		);

		AccountEntryLocalService accountEntryLocalService = Mockito.mock(
			AccountEntryLocalService.class);

		AccountEntry accountEntry = Mockito.mock(AccountEntry.class);
		long accountEntryGroupId = RandomTestUtil.randomLong();

		Mockito.when(
			accountEntry.getAccountEntryGroupId()
		).thenReturn(
			accountEntryGroupId
		);

		Mockito.when(
			accountEntryLocalService.getUserAccountEntries(
				Mockito.anyLong(), Mockito.anyLong(), Mockito.any(),
				Mockito.any(), Mockito.anyInt(), Mockito.anyInt(),
				Mockito.anyInt())
		).thenReturn(
			Collections.singletonList(accountEntry)
		);

		long companyId = RandomTestUtil.randomLong();
		PermissionChecker permissionChecker = Mockito.mock(
			PermissionChecker.class);

		Mockito.when(
			permissionChecker.getCompanyId()
		).thenReturn(
			companyId
		);

		String actionId = RandomTestUtil.randomString();
		String name = "com.liferay.object#" + objectDefinitionId;

		Mockito.when(
			permissionChecker.hasPermission(
				accountEntryGroupId, name, 0, actionId)
		).thenReturn(
			true
		);

		Group group = Mockito.mock(Group.class);

		Mockito.when(
			group.getCompanyId()
		).thenReturn(
			companyId + 1
		);

		ObjectEntryPortletResourcePermissionLogic
			objectEntryPortletResourcePermissionLogic =
				new ObjectEntryPortletResourcePermissionLogic(
					accountEntryLocalService, companyId,
					Mockito.mock(GroupLocalService.class),
					objectDefinitionLocalService,
					Mockito.mock(OrganizationLocalService.class));

		// Group from a different company

		Assert.assertFalse(
			objectEntryPortletResourcePermissionLogic.contains(
				permissionChecker, name, group, actionId));

		Mockito.when(
			permissionChecker.hasPermission(group, name, 0, actionId)
		).thenReturn(
			true
		);

		Assert.assertTrue(
			objectEntryPortletResourcePermissionLogic.contains(
				permissionChecker, name, group, actionId));

		// Group from the same company

		Mockito.when(
			group.getCompanyId()
		).thenReturn(
			companyId
		);

		Mockito.when(
			permissionChecker.hasPermission(group, name, 0, actionId)
		).thenReturn(
			false
		);

		Assert.assertTrue(
			objectEntryPortletResourcePermissionLogic.contains(
				permissionChecker, name, group, actionId));

		// No group

		Assert.assertTrue(
			objectEntryPortletResourcePermissionLogic.contains(
				permissionChecker, name, null, actionId));

		// Object definition from a different company

		Mockito.when(
			permissionChecker.getCompanyId()
		).thenReturn(
			companyId + 1
		);

		Mockito.when(
			permissionChecker.hasPermission((Group)null, name, 0, actionId)
		).thenReturn(
			true
		);

		Assert.assertFalse(
			objectEntryPortletResourcePermissionLogic.contains(
				permissionChecker, name, null, actionId));

		Mockito.when(
			permissionChecker.isOmniadmin()
		).thenReturn(
			true
		);

		Assert.assertTrue(
			objectEntryPortletResourcePermissionLogic.contains(
				permissionChecker, name, null, actionId));
	}

}