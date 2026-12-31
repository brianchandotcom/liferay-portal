/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.kernel.service.permission;

import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.Portlet;
import com.liferay.portal.kernel.portlet.ControlPanelEntry;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.service.GroupLocalServiceUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.util.RandomTestUtil;

import org.junit.Assert;
import org.junit.Test;

import org.mockito.MockedStatic;
import org.mockito.Mockito;

/**
 * @author Shuyang Zhou
 */
public class PortletPermissionUtilTest {

	@Test
	@TestInfo("LPD-124672")
	public void testContains() throws Exception {
		try (MockedStatic<GroupLocalServiceUtil>
				groupLocalServiceUtilMockedStatic = Mockito.mockStatic(
					GroupLocalServiceUtil.class)) {

			long companyId = RandomTestUtil.randomLong();
			Group group = Mockito.mock(Group.class);

			Mockito.when(
				group.getCompanyId()
			).thenReturn(
				companyId
			);

			long groupId = RandomTestUtil.randomLong();

			groupLocalServiceUtilMockedStatic.when(
				() -> GroupLocalServiceUtil.fetchGroup(groupId)
			).thenReturn(
				group
			);

			Portlet portlet = Mockito.mock(Portlet.class);

			Mockito.when(
				portlet.getPortletId()
			).thenReturn(
				RandomTestUtil.randomString()
			);

			// Group and layout from the same company

			Assert.assertTrue(
				PortletPermissionUtil.contains(
					_mockPermissionChecker(companyId, false), groupId,
					_mockLayout(companyId), portlet, ActionKeys.VIEW, false,
					false));

			// Group from a different company

			Mockito.when(
				group.getCompanyId()
			).thenReturn(
				companyId + 1
			);

			Assert.assertFalse(
				PortletPermissionUtil.contains(
					_mockPermissionChecker(companyId, false), groupId,
					_mockLayout(companyId), portlet, ActionKeys.VIEW, false,
					false));
			Assert.assertTrue(
				PortletPermissionUtil.contains(
					_mockPermissionChecker(companyId, true), groupId,
					_mockLayout(companyId), portlet, ActionKeys.VIEW, false,
					false));

			// Layout from a different company

			Mockito.when(
				group.getCompanyId()
			).thenReturn(
				companyId
			);

			Assert.assertFalse(
				PortletPermissionUtil.contains(
					_mockPermissionChecker(companyId, false), groupId,
					_mockLayout(companyId + 1), portlet, ActionKeys.VIEW, false,
					false));
			Assert.assertTrue(
				PortletPermissionUtil.contains(
					_mockPermissionChecker(companyId, true), groupId,
					_mockLayout(companyId + 1), portlet, ActionKeys.VIEW, false,
					false));
		}
	}

	@Test
	@TestInfo("LPD-124672")
	public void testHasControlPanelAccessPermission() throws Exception {
		try (MockedStatic<GroupLocalServiceUtil>
				groupLocalServiceUtilMockedStatic = Mockito.mockStatic(
					GroupLocalServiceUtil.class)) {

			long companyId = RandomTestUtil.randomLong();
			Group group = Mockito.mock(Group.class);

			Mockito.when(
				group.getCompanyId()
			).thenReturn(
				companyId
			);

			long groupId = RandomTestUtil.randomLong();

			groupLocalServiceUtilMockedStatic.when(
				() -> GroupLocalServiceUtil.getGroup(groupId)
			).thenReturn(
				group
			);

			Portlet portlet = Mockito.mock(Portlet.class);

			ControlPanelEntry controlPanelEntry = Mockito.mock(
				ControlPanelEntry.class);

			Mockito.when(
				controlPanelEntry.hasAccessPermission(
					Mockito.any(), Mockito.any(), Mockito.any())
			).thenReturn(
				true
			);

			Mockito.when(
				portlet.getControlPanelEntryInstance()
			).thenReturn(
				controlPanelEntry
			);

			// Group from a different company

			Assert.assertFalse(
				PortletPermissionUtil.hasControlPanelAccessPermission(
					_mockPermissionChecker(companyId + 1, false), groupId,
					portlet));
			Assert.assertTrue(
				PortletPermissionUtil.hasControlPanelAccessPermission(
					_mockPermissionChecker(companyId + 1, true), groupId,
					portlet));

			// Group from the same company

			Assert.assertTrue(
				PortletPermissionUtil.hasControlPanelAccessPermission(
					_mockPermissionChecker(companyId, false), groupId,
					portlet));
		}
	}

	private Layout _mockLayout(long companyId) {
		Layout layout = Mockito.mock(Layout.class);

		Mockito.when(
			layout.getCompanyId()
		).thenReturn(
			companyId
		);

		Mockito.when(
			layout.isTypeControlPanel()
		).thenReturn(
			true
		);

		return layout;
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