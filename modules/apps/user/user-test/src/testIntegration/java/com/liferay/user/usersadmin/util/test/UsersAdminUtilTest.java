/**
 * SPDX-FileCopyrightText: (c) 2025 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.user.usersadmin.util.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.petra.string.StringPool;
import com.liferay.petra.string.StringUtil;
import com.liferay.portal.kernel.model.Organization;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.randomizerbumpers.NumericStringRandomizerBumper;
import com.liferay.portal.kernel.test.randomizerbumpers.UniqueStringRandomizerBumper;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.OrganizationTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.PropsKeys;
import com.liferay.portal.kernel.util.PropsUtil;
import com.liferay.portal.kernel.util.PropsValues;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.portlet.usersadmin.util.UsersAdminUtil;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Lianne Louie
 */
@RunWith(Arquillian.class)
public class UsersAdminUtilTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Test
	@TestInfo("LPD-121407")
	public void testUpdateFieldPermissionWithInheritedRole() throws Exception {
		String[] fieldEditableUserTypes = PropsValues.FIELD_EDITABLE_USER_TYPES;

		PropsUtil.set(PropsKeys.FIELD_EDITABLE_USER_TYPES, StringPool.BLANK);

		Organization organization = OrganizationTestUtil.addOrganization();
		User user1 = UserTestUtil.addUser();

		_userLocalService.addOrganizationUser(
			organization.getOrganizationId(), user1);

		_roleLocalService.addGroupRole(
			organization.getGroupId(),
			_roleLocalService.getRole(
				TestPropsValues.getCompanyId(), "administrator"));

		PermissionChecker userPermissionChecker =
			PermissionCheckerFactoryUtil.create(user1);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user1, userPermissionChecker)) {

			Assert.assertTrue(
				UsersAdminUtil.hasUpdateFieldPermission(
					userPermissionChecker, user1, user1, "suffix"));
		}

		User user2 = UserTestUtil.addUser();

		PermissionChecker user2PermissionChecker =
			PermissionCheckerFactoryUtil.create(user2);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user2, user2PermissionChecker)) {

			Assert.assertFalse(
				UsersAdminUtil.hasUpdateFieldPermission(
					user2PermissionChecker, user2, user2, "suffix"));
		}

		String[] fieldEditableDomains = PropsValues.FIELD_EDITABLE_DOMAINS;

		String domain = RandomTestUtil.randomString() + ".com";

		PropsUtil.set(PropsKeys.FIELD_EDITABLE_DOMAINS, domain);

		User user3 = _addUser(RandomTestUtil.randomString() + domain);

		PermissionChecker user3PermissionChecker =
			PermissionCheckerFactoryUtil.create(user3);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user3, user3PermissionChecker)) {

			Assert.assertFalse(
				UsersAdminUtil.hasUpdateFieldPermission(
					user3PermissionChecker, user3, user3, "screenName"));
		}

		User user4 = _addUser(domain);

		PermissionChecker user4PermissionChecker =
			PermissionCheckerFactoryUtil.create(user4);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user4, user4PermissionChecker)) {

			Assert.assertTrue(
				UsersAdminUtil.hasUpdateFieldPermission(
					user4PermissionChecker, user4, user4, "screenName"));
		}

		PropsUtil.set(
			PropsKeys.FIELD_EDITABLE_DOMAINS,
			StringUtil.merge(fieldEditableDomains, StringPool.COMMA));
		PropsUtil.set(
			PropsKeys.FIELD_EDITABLE_USER_TYPES,
			StringUtil.merge(fieldEditableUserTypes, StringPool.COMMA));
	}

	private User _addUser(String domain) throws Exception {
		return UserTestUtil.addUser(
			TestPropsValues.getCompanyId(), TestPropsValues.getUserId(),
			RandomTestUtil.randomString(),
			RandomTestUtil.randomString() + StringPool.AT + domain,
			RandomTestUtil.randomString(
				NumericStringRandomizerBumper.INSTANCE,
				UniqueStringRandomizerBumper.INSTANCE),
			LocaleUtil.getDefault(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), new long[0],
			ServiceContextTestUtil.getServiceContext());
	}

	@Inject
	private RoleLocalService _roleLocalService;

	@Inject
	private UserLocalService _userLocalService;

}