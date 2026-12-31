/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.kernel.security.permission.resource;

import com.liferay.portal.kernel.internal.security.permission.resource.DefaultPortletResourcePermission;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.GroupWrapper;
import com.liferay.portal.kernel.model.ShardedModel;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.wrapper.PermissionCheckerWrapper;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.util.RandomTestUtil;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.Assert;
import org.junit.Test;

/**
 * @author Shuyang Zhou
 */
public class PortletResourcePermissionTest {

	@Test
	@TestInfo("LPD-124680")
	public void testCheck() throws Exception {
		_testCheckGroup();
		_testCheckShardedModel();
	}

	private PermissionChecker _createPermissionChecker(
		long companyId, boolean omniadmin) {

		Map<Object, Object> permissionChecksMap = new HashMap<>();

		return new PermissionCheckerWrapper(null) {

			@Override
			public long getCompanyId() {
				return companyId;
			}

			@Override
			public Map<Object, Object> getPermissionChecksMap() {
				return permissionChecksMap;
			}

			@Override
			public long getUserId() {
				return _USER_ID;
			}

			@Override
			public boolean isOmniadmin() {
				return omniadmin;
			}

		};
	}

	private PortletResourcePermission _createPortletResourcePermission(
		List<Group> groups, boolean permitted) {

		return new DefaultPortletResourcePermission(
			_RESOURCE_NAME,
			(permissionChecker, name, group, actionId) -> {
				groups.add(group);

				return permitted;
			});
	}

	private ShardedModel _createShardedModel(long companyId) {
		return new ShardedModel() {

			@Override
			public long getCompanyId() {
				return companyId;
			}

			@Override
			public void setCompanyId(long companyId) {
				throw new UnsupportedOperationException();
			}

		};
	}

	private void _testCheckGroup() throws Exception {
		List<Group> groups = new ArrayList<>();

		PortletResourcePermission portletResourcePermission =
			_createPortletResourcePermission(groups, true);

		portletResourcePermission.check(
			_createPermissionChecker(_COMPANY_ID, false), null, _ACTION_ID);

		Assert.assertEquals(Collections.singletonList(null), groups);

		groups.clear();

		Group group = new GroupWrapper(null) {

			@Override
			public long getCompanyId() {
				return _COMPANY_ID + 1;
			}

			@Override
			public long getGroupId() {
				return RandomTestUtil.randomLong();
			}

		};

		portletResourcePermission.check(
			_createPermissionChecker(_COMPANY_ID, false), group, _ACTION_ID);

		Assert.assertSame(group, groups.get(0));
	}

	private void _testCheckShardedModel() throws Exception {
		_testCheckShardedModel(_COMPANY_ID + 1, false, false, true);
		_testCheckShardedModel(_COMPANY_ID + 1, true, true, true);
		_testCheckShardedModel(_COMPANY_ID, false, false, false);
		_testCheckShardedModel(_COMPANY_ID, true, false, true);
	}

	private void _testCheckShardedModel(
			long companyId, boolean expected, boolean omniadmin,
			boolean permitted)
		throws Exception {

		List<Group> groups = new ArrayList<>();
		PermissionChecker permissionChecker = _createPermissionChecker(
			_COMPANY_ID, omniadmin);

		PortletResourcePermission portletResourcePermission =
			_createPortletResourcePermission(groups, permitted);

		ShardedModel shardedModel = _createShardedModel(companyId);

		if (expected) {
			portletResourcePermission.check(
				permissionChecker, shardedModel, _ACTION_ID);

			Assert.assertEquals(Collections.singletonList(null), groups);

			return;
		}

		try {
			portletResourcePermission.check(
				permissionChecker, shardedModel, _ACTION_ID);

			Assert.fail();
		}
		catch (PrincipalException.MustHavePermission principalException) {
			Assert.assertArrayEquals(
				new String[] {_ACTION_ID}, principalException.actionId);
			Assert.assertEquals(0, principalException.resourceId);
			Assert.assertEquals(
				_RESOURCE_NAME, principalException.resourceName);
			Assert.assertEquals(_USER_ID, principalException.userId);
		}
	}

	private static final String _ACTION_ID = RandomTestUtil.randomString();

	private static final long _COMPANY_ID = RandomTestUtil.randomLong();

	private static final String _RESOURCE_NAME = RandomTestUtil.randomString();

	private static final long _USER_ID = RandomTestUtil.randomLong();

}