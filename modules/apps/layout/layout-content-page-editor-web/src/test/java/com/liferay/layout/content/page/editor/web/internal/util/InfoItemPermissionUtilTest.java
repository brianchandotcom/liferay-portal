/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.content.page.editor.web.internal.util;

import com.liferay.info.exception.NoSuchInfoItemException;
import com.liferay.info.item.ClassPKInfoItemIdentifier;
import com.liferay.info.item.InfoItemReference;
import com.liferay.info.item.InfoItemServiceRegistry;
import com.liferay.info.item.provider.InfoItemObjectProvider;
import com.liferay.object.system.SystemObjectEntry;
import com.liferay.portal.kernel.model.ShardedModel;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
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
public class InfoItemPermissionUtilTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	@TestInfo("LPD-124712")
	public void testHasViewPermission() throws Exception {
		String className = RandomTestUtil.randomString();

		ClassPKInfoItemIdentifier classPKInfoItemIdentifier =
			new ClassPKInfoItemIdentifier(RandomTestUtil.randomLong());

		long companyId = RandomTestUtil.randomLong();

		InfoItemReference infoItemReference = new InfoItemReference(
			className, classPKInfoItemIdentifier);

		InfoItemServiceRegistry infoItemServiceRegistry = Mockito.mock(
			InfoItemServiceRegistry.class);

		// Without an info item object provider

		Assert.assertTrue(
			InfoItemPermissionUtil.hasViewPermission(
				infoItemReference, infoItemServiceRegistry,
				_mockPermissionChecker(companyId, false)));

		// Info item from a different company

		InfoItemObjectProvider<Object> infoItemObjectProvider = Mockito.mock(
			InfoItemObjectProvider.class);

		ShardedModel shardedModel = Mockito.mock(ShardedModel.class);

		Mockito.when(
			shardedModel.getCompanyId()
		).thenReturn(
			companyId
		);

		Mockito.when(
			infoItemObjectProvider.getInfoItem(classPKInfoItemIdentifier)
		).thenReturn(
			shardedModel
		);

		Mockito.when(
			infoItemServiceRegistry.getFirstInfoItemService(
				InfoItemObjectProvider.class, className,
				classPKInfoItemIdentifier.getInfoItemServiceFilter())
		).thenReturn(
			infoItemObjectProvider
		);

		Assert.assertFalse(
			InfoItemPermissionUtil.hasViewPermission(
				infoItemReference, infoItemServiceRegistry,
				_mockPermissionChecker(companyId + 1, false)));
		Assert.assertTrue(
			InfoItemPermissionUtil.hasViewPermission(
				infoItemReference, infoItemServiceRegistry,
				_mockPermissionChecker(companyId + 1, true)));

		// Info item from the same company

		Assert.assertTrue(
			InfoItemPermissionUtil.hasViewPermission(
				infoItemReference, infoItemServiceRegistry,
				_mockPermissionChecker(companyId, false)));

		// Info item of a system object

		Mockito.when(
			infoItemObjectProvider.getInfoItem(classPKInfoItemIdentifier)
		).thenReturn(
			new SystemObjectEntry(
				classPKInfoItemIdentifier.getClassPK(),
				RandomTestUtil.randomString(), Collections.emptyMap())
		);

		Assert.assertTrue(
			InfoItemPermissionUtil.hasViewPermission(
				infoItemReference, infoItemServiceRegistry,
				_mockPermissionChecker(companyId, false)));

		// Info item without a company

		Mockito.when(
			infoItemObjectProvider.getInfoItem(classPKInfoItemIdentifier)
		).thenReturn(
			new Object()
		);

		Assert.assertTrue(
			InfoItemPermissionUtil.hasViewPermission(
				infoItemReference, infoItemServiceRegistry,
				_mockPermissionChecker(companyId + 1, false)));

		// Missing info item

		Mockito.when(
			infoItemObjectProvider.getInfoItem(classPKInfoItemIdentifier)
		).thenThrow(
			new NoSuchInfoItemException(RandomTestUtil.randomString())
		);

		Assert.assertTrue(
			InfoItemPermissionUtil.hasViewPermission(
				infoItemReference, infoItemServiceRegistry,
				_mockPermissionChecker(companyId, false)));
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