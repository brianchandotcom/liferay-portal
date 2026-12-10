/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.security.audit.web.internal.portlet.test;

import com.liferay.account.constants.AccountConstants;
import com.liferay.account.constants.AccountRoleConstants;
import com.liferay.account.model.AccountEntry;
import com.liferay.account.model.AccountRole;
import com.liferay.account.service.AccountEntryLocalService;
import com.liferay.account.service.AccountEntryUserRelLocalService;
import com.liferay.account.service.AccountRoleLocalService;
import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.audit.AuditMessage;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletRenderRequest;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.FeatureFlagTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.security.audit.storage.model.AuditEvent;
import com.liferay.portal.security.audit.storage.service.AuditEventLocalService;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import jakarta.portlet.Portlet;
import jakarta.portlet.PortletException;
import jakarta.portlet.PortletRequest;

import java.util.ArrayList;
import java.util.List;

import org.junit.After;
import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Regisson Aguiar
 */
@RunWith(Arquillian.class)
public class AuditPortletTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@After
	public void tearDown() throws Exception {
		for (AuditEvent auditEvent : _auditEvents) {
			_auditEventLocalService.deleteAuditEvent(auditEvent);
		}
	}

	@FeatureFlag("LPD-113659")
	@Test
	public void testCheckPermission() throws Exception {
		AccountEntry accountEntry = _addAccountEntry();

		_assertCheckPermission(0, true, TestPropsValues.getUser());

		User user1 = _addUser(
			accountEntry,
			AccountRoleConstants.REQUIRED_ROLE_NAME_ACCOUNT_ADMINISTRATOR);

		_assertCheckPermission(0, true, user1);

		User user2 = _addUser(
			accountEntry,
			AccountRoleConstants.REQUIRED_ROLE_NAME_ACCOUNT_MEMBER);

		_assertCheckPermission(0, false, user2);

		AuditEvent auditEvent = _addAuditEvent(
			accountEntry.getAccountEntryId());

		_assertCheckPermission(auditEvent.getAuditEventId(), true, user1);

		auditEvent = _addAuditEvent(0, accountEntry.getAccountEntryId());

		_assertCheckPermission(auditEvent.getAuditEventId(), true, user1);

		accountEntry = _addAccountEntry();

		_addAccountEntryUserRel(
			accountEntry,
			AccountRoleConstants.REQUIRED_ROLE_NAME_ACCOUNT_MEMBER, user1);

		auditEvent = _addAuditEvent(accountEntry.getAccountEntryId());

		_assertCheckPermission(auditEvent.getAuditEventId(), false, user1);
		_assertCheckPermission(
			auditEvent.getAuditEventId(), true, TestPropsValues.getUser());

		auditEvent = _addAuditEvent(0, accountEntry.getAccountEntryId());

		_assertCheckPermission(auditEvent.getAuditEventId(), false, user1);

		try (SafeCloseable safeCloseable =
				FeatureFlagTestUtil.setFeatureFlagsWithSafeCloseable(
					false, "LPD-113659")) {

			_assertCheckPermission(0, false, user1);
			_assertCheckPermission(0, true, TestPropsValues.getUser());
		}
	}

	private AccountEntry _addAccountEntry() throws Exception {
		AccountEntry accountEntry = _accountEntryLocalService.addAccountEntry(
			StringPool.BLANK, TestPropsValues.getUserId(), 0,
			RandomTestUtil.randomString(), RandomTestUtil.randomString(), null,
			null, null, RandomTestUtil.randomString(),
			AccountConstants.ACCOUNT_ENTRY_TYPE_BUSINESS,
			WorkflowConstants.STATUS_APPROVED,
			ServiceContextTestUtil.getServiceContext());

		_accountEntries.add(accountEntry);

		return accountEntry;
	}

	private void _addAccountEntryUserRel(
			AccountEntry accountEntry, String roleName, User user)
		throws Exception {

		_accountEntryUserRelLocalService.addAccountEntryUserRel(
			accountEntry.getAccountEntryId(), user.getUserId());

		Role role = _roleLocalService.getRole(
			TestPropsValues.getCompanyId(), roleName);

		AccountRole accountRole =
			_accountRoleLocalService.getAccountRoleByRoleId(role.getRoleId());

		_accountRoleLocalService.associateUser(
			accountEntry.getAccountEntryId(), accountRole.getAccountRoleId(),
			user.getUserId());
	}

	private AuditEvent _addAuditEvent(
			long accountEntryId, long... userAccountEntryIds)
		throws Exception {

		AuditMessage auditMessage = new AuditMessage(
			TestPropsValues.getCompanyId(), RandomTestUtil.randomLong(),
			RandomTestUtil.randomString(), RandomTestUtil.randomString());

		auditMessage.setAccountEntryId(accountEntryId);
		auditMessage.setUserAccountEntryIds(userAccountEntryIds);

		AuditEvent auditEvent = _auditEventLocalService.addAuditEvent(
			auditMessage);

		_auditEvents.add(auditEvent);

		return auditEvent;
	}

	private User _addUser(AccountEntry accountEntry, String roleName)
		throws Exception {

		User user = UserTestUtil.addUser();

		_users.add(user);

		_addAccountEntryUserRel(accountEntry, roleName, user);

		return user;
	}

	private void _assertCheckPermission(
			long auditEventId, boolean permission, User user)
		throws Exception {

		PermissionThreadLocal.setPermissionChecker(
			PermissionCheckerFactoryUtil.create(user));

		MockLiferayPortletRenderRequest mockLiferayPortletRenderRequest =
			new MockLiferayPortletRenderRequest();

		mockLiferayPortletRenderRequest.setParameter(
			"auditEventId", String.valueOf(auditEventId));

		if (permission) {
			ReflectionTestUtil.invoke(
				_portlet, "_checkPermission",
				new Class<?>[] {PortletRequest.class},
				mockLiferayPortletRenderRequest);

			return;
		}

		Assert.assertThrows(
			PortletException.class,
			() -> ReflectionTestUtil.invoke(
				_portlet, "_checkPermission",
				new Class<?>[] {PortletRequest.class},
				mockLiferayPortletRenderRequest));
	}

	@DeleteAfterTestRun
	private final List<AccountEntry> _accountEntries = new ArrayList<>();

	@Inject
	private AccountEntryLocalService _accountEntryLocalService;

	@Inject
	private AccountEntryUserRelLocalService _accountEntryUserRelLocalService;

	@Inject
	private AccountRoleLocalService _accountRoleLocalService;

	@Inject
	private AuditEventLocalService _auditEventLocalService;

	private final List<AuditEvent> _auditEvents = new ArrayList<>();

	@Inject(
		filter = "jakarta.portlet.name=com_liferay_portal_security_audit_web_portlet_AuditPortlet"
	)
	private Portlet _portlet;

	@Inject
	private RoleLocalService _roleLocalService;

	@DeleteAfterTestRun
	private final List<User> _users = new ArrayList<>();

}