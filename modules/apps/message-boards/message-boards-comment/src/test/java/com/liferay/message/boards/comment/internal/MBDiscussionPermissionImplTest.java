/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.message.boards.comment.internal;

import com.liferay.asset.kernel.model.AssetEntry;
import com.liferay.asset.kernel.service.AssetEntryLocalService;
import com.liferay.comment.configuration.CommentGroupServiceConfiguration;
import com.liferay.info.item.InfoItemServiceRegistry;
import com.liferay.message.boards.model.MBMessage;
import com.liferay.message.boards.service.MBBanLocalService;
import com.liferay.message.boards.service.MBMessageLocalService;
import com.liferay.portal.configuration.module.configuration.ConfigurationProvider;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.ResourceActionsUtil;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.util.Collections;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.MockedStatic;
import org.mockito.Mockito;

/**
 * @author Shuyang Zhou
 */
public class MBDiscussionPermissionImplTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	@TestInfo("LPD-124675")
	public void testHasPermission() throws Exception {
		MBDiscussionPermissionImpl mbDiscussionPermissionImpl =
			new MBDiscussionPermissionImpl();

		AssetEntryLocalService assetEntryLocalService = Mockito.mock(
			AssetEntryLocalService.class);

		AssetEntry assetEntry = Mockito.mock(AssetEntry.class);
		long companyId = RandomTestUtil.randomLong();

		Mockito.when(
			assetEntry.getCompanyId()
		).thenReturn(
			companyId
		);

		String className = RandomTestUtil.randomString();
		long classPK = RandomTestUtil.randomLong();

		Mockito.when(
			assetEntryLocalService.fetchEntry(className, classPK)
		).thenReturn(
			assetEntry
		);

		ReflectionTestUtil.setFieldValue(
			mbDiscussionPermissionImpl, "_assetEntryLocalService",
			assetEntryLocalService);

		ConfigurationProvider configurationProvider = Mockito.mock(
			ConfigurationProvider.class);

		Mockito.when(
			configurationProvider.getGroupConfiguration(
				Mockito.eq(CommentGroupServiceConfiguration.class),
				Mockito.anyLong(), Mockito.anyLong())
		).thenReturn(
			Mockito.mock(CommentGroupServiceConfiguration.class)
		);

		ReflectionTestUtil.setFieldValue(
			mbDiscussionPermissionImpl, "_configurationProvider",
			configurationProvider);

		ReflectionTestUtil.setFieldValue(
			mbDiscussionPermissionImpl, "_infoItemServiceRegistry",
			Mockito.mock(InfoItemServiceRegistry.class));

		ReflectionTestUtil.setFieldValue(
			mbDiscussionPermissionImpl, "_mbBanLocalService",
			Mockito.mock(MBBanLocalService.class));

		MBMessageLocalService mbMessageLocalService = Mockito.mock(
			MBMessageLocalService.class);

		MBMessage mbMessage = Mockito.mock(MBMessage.class);

		Mockito.when(
			mbMessage.getClassName()
		).thenReturn(
			className
		);

		Mockito.when(
			mbMessage.getClassPK()
		).thenReturn(
			classPK + 1
		);

		Mockito.when(
			mbMessage.getCompanyId()
		).thenReturn(
			companyId
		);

		long commentId = RandomTestUtil.randomLong();

		Mockito.when(
			mbMessageLocalService.getMessage(commentId)
		).thenReturn(
			mbMessage
		);

		ReflectionTestUtil.setFieldValue(
			mbDiscussionPermissionImpl, "_mbMessageLocalService",
			mbMessageLocalService);

		try (MockedStatic<ResourceActionsUtil> resourceActionsUtilMockedStatic =
				Mockito.mockStatic(ResourceActionsUtil.class)) {

			resourceActionsUtilMockedStatic.when(
				() -> ResourceActionsUtil.getResourceActions(className)
			).thenReturn(
				Collections.emptyList()
			);

			// Asset entry from a different company

			Assert.assertFalse(
				mbDiscussionPermissionImpl.hasPermission(
					_mockPermissionChecker(companyId + 1, false), companyId,
					RandomTestUtil.randomLong(), className, classPK,
					ActionKeys.ADD_DISCUSSION));
			Assert.assertTrue(
				mbDiscussionPermissionImpl.hasPermission(
					_mockPermissionChecker(companyId + 1, true), companyId,
					RandomTestUtil.randomLong(), className, classPK,
					ActionKeys.ADD_DISCUSSION));

			// Asset entry from the same company

			Assert.assertTrue(
				mbDiscussionPermissionImpl.hasPermission(
					_mockPermissionChecker(companyId, false), companyId,
					RandomTestUtil.randomLong(), className, classPK,
					ActionKeys.ADD_DISCUSSION));

			// Message from a different company

			Assert.assertFalse(
				mbDiscussionPermissionImpl.hasPermission(
					_mockPermissionChecker(companyId + 1, false), commentId,
					ActionKeys.VIEW));
			Assert.assertTrue(
				mbDiscussionPermissionImpl.hasPermission(
					_mockPermissionChecker(companyId + 1, true), commentId,
					ActionKeys.VIEW));

			// Message from the same company

			Assert.assertTrue(
				mbDiscussionPermissionImpl.hasPermission(
					_mockPermissionChecker(companyId, false), commentId,
					ActionKeys.VIEW));

			// Without an asset entry

			Assert.assertFalse(
				mbDiscussionPermissionImpl.hasPermission(
					_mockPermissionChecker(companyId + 1, false), companyId,
					RandomTestUtil.randomLong(), className, classPK + 1,
					ActionKeys.ADD_DISCUSSION));
			Assert.assertTrue(
				mbDiscussionPermissionImpl.hasPermission(
					_mockPermissionChecker(companyId + 1, true), companyId,
					RandomTestUtil.randomLong(), className, classPK + 1,
					ActionKeys.ADD_DISCUSSION));
			Assert.assertTrue(
				mbDiscussionPermissionImpl.hasPermission(
					_mockPermissionChecker(companyId, false), companyId,
					RandomTestUtil.randomLong(), className, classPK + 1,
					ActionKeys.ADD_DISCUSSION));
		}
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