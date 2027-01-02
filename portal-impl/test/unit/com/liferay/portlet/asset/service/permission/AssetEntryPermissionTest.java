/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portlet.asset.service.permission;

import com.liferay.asset.kernel.AssetRendererFactoryRegistryUtil;
import com.liferay.asset.kernel.model.AssetEntry;
import com.liferay.asset.kernel.model.AssetRendererFactory;
import com.liferay.asset.kernel.model.BaseAssetRendererFactory;
import com.liferay.asset.kernel.service.AssetEntryLocalServiceUtil;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.MockedStatic;
import org.mockito.Mockito;

/**
 * @author Shuyang Zhou
 */
public class AssetEntryPermissionTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	@TestInfo("LPD-124675")
	public void testContains() throws Exception {
		AssetEntry assetEntry = Mockito.mock(AssetEntry.class);
		long classNameId = RandomTestUtil.randomLong();

		Mockito.when(
			assetEntry.getClassNameId()
		).thenReturn(
			classNameId
		);

		long companyId = RandomTestUtil.randomLong();

		Mockito.when(
			assetEntry.getCompanyId()
		).thenReturn(
			companyId
		);

		AssetRendererFactory<?> assetRendererFactory = Mockito.mock(
			BaseAssetRendererFactory.class, Mockito.CALLS_REAL_METHODS);
		String className = RandomTestUtil.randomString();
		long classPK = RandomTestUtil.randomLong();

		try (MockedStatic<AssetEntryLocalServiceUtil>
				assetEntryLocalServiceUtilMockedStatic = Mockito.mockStatic(
					AssetEntryLocalServiceUtil.class);
			MockedStatic<AssetRendererFactoryRegistryUtil>
				assetRendererFactoryRegistryUtilMockedStatic =
					Mockito.mockStatic(AssetRendererFactoryRegistryUtil.class);
			MockedStatic<PortalUtil> portalUtilMockedStatic =
				Mockito.mockStatic(PortalUtil.class)) {

			assetEntryLocalServiceUtilMockedStatic.when(
				() -> AssetEntryLocalServiceUtil.fetchEntry(className, classPK)
			).thenReturn(
				assetEntry
			);

			assetRendererFactoryRegistryUtilMockedStatic.when(
				() ->
					AssetRendererFactoryRegistryUtil.
						getAssetRendererFactoryByClassName(className)
			).thenReturn(
				assetRendererFactory
			);

			portalUtilMockedStatic.when(
				() -> PortalUtil.getClassName(classNameId)
			).thenReturn(
				className
			);

			// Asset entry from a different company

			Assert.assertFalse(
				AssetEntryPermission.contains(
					_mockPermissionChecker(companyId + 1, false), assetEntry,
					ActionKeys.VIEW));
			Assert.assertFalse(
				AssetEntryPermission.contains(
					_mockPermissionChecker(companyId + 1, false), className,
					classPK, ActionKeys.VIEW));
			Assert.assertTrue(
				AssetEntryPermission.contains(
					_mockPermissionChecker(companyId + 1, true), assetEntry,
					ActionKeys.VIEW));
			Assert.assertTrue(
				AssetEntryPermission.contains(
					_mockPermissionChecker(companyId + 1, true), className,
					classPK, ActionKeys.VIEW));

			// Asset entry from the same company

			Assert.assertTrue(
				AssetEntryPermission.contains(
					_mockPermissionChecker(companyId, false), assetEntry,
					ActionKeys.VIEW));
			Assert.assertTrue(
				AssetEntryPermission.contains(
					_mockPermissionChecker(companyId, false), className,
					classPK, ActionKeys.VIEW));

			// Without an asset entry

			Assert.assertTrue(
				AssetEntryPermission.contains(
					_mockPermissionChecker(companyId + 1, false), className,
					classPK + 1, ActionKeys.VIEW));

			// Without an asset renderer factory

			String unknownClassName = RandomTestUtil.randomString();

			try {
				AssetEntryPermission.contains(
					_mockPermissionChecker(companyId, false), unknownClassName,
					classPK, ActionKeys.VIEW);

				Assert.fail();
			}
			catch (PrincipalException.MustHavePermission principalException) {
				Assert.assertEquals(
					unknownClassName, principalException.resourceName);
			}

			assetEntryLocalServiceUtilMockedStatic.verify(
				() -> AssetEntryLocalServiceUtil.fetchEntry(
					unknownClassName, classPK),
				Mockito.never());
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