/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.notification.internal.type.email.provider.test;

import com.liferay.account.constants.AccountConstants;
import com.liferay.account.constants.AccountRoleConstants;
import com.liferay.account.model.AccountEntry;
import com.liferay.account.service.AccountEntryLocalService;
import com.liferay.account.service.AccountEntryUserRelLocalService;
import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.notification.constants.NotificationConstants;
import com.liferay.notification.constants.NotificationRecipientConstants;
import com.liferay.notification.constants.NotificationRecipientSettingConstants;
import com.liferay.notification.context.NotificationContext;
import com.liferay.notification.type.NotificationType;
import com.liferay.notification.type.NotificationTypeServiceTracker;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.GroupConstants;
import com.liferay.portal.kernel.model.Organization;
import com.liferay.portal.kernel.model.OrganizationConstants;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.OrganizationLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.CompanyTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import java.util.Collections;
import java.util.Map;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Brian Wulbern
 */
@RunWith(Arquillian.class)
public class RoleEmailProviderTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		_company = CompanyTestUtil.addCompany();
	}

	@Test
	public void testProvideWithAccountMemberRole() throws Exception {
		_accountEntry = _addAccountEntry(TestPropsValues.getUser());
		_user = UserTestUtil.addUser();

		_accountEntryUserRelLocalService.addAccountEntryUserRel(
			_accountEntry.getAccountEntryId(), _user.getUserId());

		AccountEntry companyAccountEntry = _addAccountEntry(
			UserTestUtil.getAdminUser(_company.getCompanyId()));
		User companyUser = UserTestUtil.addUser(_company);

		_accountEntryUserRelLocalService.addAccountEntryUserRel(
			companyAccountEntry.getAccountEntryId(), companyUser.getUserId());

		_assertEmailAddresses(
			companyUser, AccountRoleConstants.REQUIRED_ROLE_NAME_ACCOUNT_MEMBER,
			_user);
	}

	@Test
	public void testProvideWithOrganizationUserRole() throws Exception {
		_organization = _addOrganization(TestPropsValues.getUser());
		_user = UserTestUtil.addUser();

		_userLocalService.addOrganizationUser(
			_organization.getOrganizationId(), _user.getUserId());

		Organization companyOrganization = _addOrganization(
			UserTestUtil.getAdminUser(_company.getCompanyId()));
		User companyUser = UserTestUtil.addUser(_company);

		_userLocalService.addOrganizationUser(
			companyOrganization.getOrganizationId(), companyUser.getUserId());

		_assertEmailAddresses(
			companyUser, RoleConstants.ORGANIZATION_USER, _user);
	}

	private AccountEntry _addAccountEntry(User user) throws Exception {
		Group group = _groupLocalService.getGroup(
			user.getCompanyId(), GroupConstants.GUEST);

		return _accountEntryLocalService.addAccountEntry(
			StringPool.BLANK, user.getUserId(), 0,
			RandomTestUtil.randomString(), RandomTestUtil.randomString(), null,
			null, null, RandomTestUtil.randomString(),
			AccountConstants.ACCOUNT_ENTRY_TYPE_BUSINESS,
			WorkflowConstants.STATUS_APPROVED,
			ServiceContextTestUtil.getServiceContext(
				user.getCompanyId(), group.getGroupId(), user.getUserId()));
	}

	private Organization _addOrganization(User user) throws Exception {
		return _organizationLocalService.addOrganization(
			user.getUserId(),
			OrganizationConstants.DEFAULT_PARENT_ORGANIZATION_ID,
			RandomTestUtil.randomString(), false);
	}

	private void _assertEmailAddresses(
			User companyUser, String roleName, User user)
		throws Exception {

		NotificationType notificationType =
			_notificationTypeServiceTracker.getNotificationType(
				NotificationConstants.TYPE_EMAIL);

		Map<String, String> notificationRecipientSettings =
			notificationType.evaluateNotificationRecipientSettings(
				TestPropsValues.getCompanyId(), new NotificationContext(),
				HashMapBuilder.<String, Object>put(
					NotificationRecipientSettingConstants.NAME_TO,
					Collections.singletonList(
						Collections.singletonMap(
							NotificationRecipientSettingConstants.
								NAME_ROLE_NAME,
							roleName))
				).put(
					NotificationRecipientSettingConstants.NAME_TO_TYPE,
					NotificationRecipientConstants.TYPE_ROLE
				).build());

		String[] emailAddresses = StringUtil.split(
			notificationRecipientSettings.get(
				NotificationRecipientSettingConstants.NAME_TO));

		Assert.assertFalse(
			ArrayUtil.contains(emailAddresses, companyUser.getEmailAddress()));
		Assert.assertTrue(
			ArrayUtil.contains(emailAddresses, user.getEmailAddress()));
	}

	@DeleteAfterTestRun
	private AccountEntry _accountEntry;

	@Inject
	private AccountEntryLocalService _accountEntryLocalService;

	@Inject
	private AccountEntryUserRelLocalService _accountEntryUserRelLocalService;

	@DeleteAfterTestRun
	private Company _company;

	@Inject
	private GroupLocalService _groupLocalService;

	@Inject
	private NotificationTypeServiceTracker _notificationTypeServiceTracker;

	@DeleteAfterTestRun
	private Organization _organization;

	@Inject
	private OrganizationLocalService _organizationLocalService;

	@DeleteAfterTestRun
	private User _user;

	@Inject
	private UserLocalService _userLocalService;

}