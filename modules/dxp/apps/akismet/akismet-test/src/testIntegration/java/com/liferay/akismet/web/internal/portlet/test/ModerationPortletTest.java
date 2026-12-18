/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.akismet.web.internal.portlet.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.message.boards.model.MBMessage;
import com.liferay.message.boards.service.MBMessageLocalService;
import com.liferay.message.boards.test.util.MBTestUtil;
import com.liferay.osgi.util.ServiceTrackerFactory;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.configuration.test.util.ConfigurationTemporarySwapper;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.LayoutTypePortlet;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.portlet.PortletConfigFactoryUtil;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.PortletLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.servlet.SessionErrors;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionResponse;
import com.liferay.portal.kernel.test.portlet.MockPortletSession;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.kernel.util.JavaConstants;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.FeatureFlags;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import jakarta.portlet.ActionRequest;
import jakarta.portlet.Portlet;

import java.util.HashMap;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.osgi.framework.Bundle;
import org.osgi.framework.FrameworkUtil;
import org.osgi.util.tracker.ServiceTracker;

/**
 * @author Jorge Avalos
 */
@RunWith(Arquillian.class)
public class ModerationPortletTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@FeatureFlags(featureFlags = @FeatureFlag("LPD-40706"))
	@Test
	public void testMarkNotSpamMBMessages() throws Exception {
		try (ConfigurationTemporarySwapper configurationTemporarySwapper =
				new ConfigurationTemporarySwapper(
					"com.liferay.akismet.internal.configuration." +
						"AkismetServiceConfiguration",
					HashMapDictionaryBuilder.<String, Object>put(
						"akismetApiKey", RandomTestUtil.randomString()
					).put(
						"messageBoardsEnabled", false
					).build())) {

			Group group = GroupTestUtil.addGroup();

			User user = UserTestUtil.addGroupUser(
				group, RoleConstants.SITE_ADMINISTRATOR);

			Portlet portlet = _getPortlet();

			_testMarkNotSpamMBMessagesWithOtherGroupMessage(
				group, portlet, user);
			_testMarkNotSpamMBMessagesWithScopeGroupMessage(
				group, portlet, user);
			_testMarkNotSpamMBMessagesWithoutPermission(group, portlet, user);
		}
	}

	private MBMessage _addDeniedMessage(Group group) throws Exception {
		MBMessage mbMessage = MBTestUtil.addMessage(
			group.getGroupId(), TestPropsValues.getUserId(),
			RandomTestUtil.randomString(), RandomTestUtil.randomString());

		_mbMessageLocalService.updateStatus(
			TestPropsValues.getUserId(), mbMessage.getMessageId(),
			WorkflowConstants.STATUS_DENIED,
			ServiceContextTestUtil.getServiceContext(
				group.getGroupId(), TestPropsValues.getUserId()),
			new HashMap<>());

		return mbMessage;
	}

	private void _assertStatus(MBMessage mbMessage, int status)
		throws Exception {

		mbMessage = _mbMessageLocalService.getMessage(mbMessage.getMessageId());

		Assert.assertEquals(status, mbMessage.getStatus());
	}

	private Portlet _getPortlet() throws Exception {
		Bundle bundle = FrameworkUtil.getBundle(ModerationPortletTest.class);

		ServiceTracker<Portlet, Portlet> serviceTracker =
			ServiceTrackerFactory.open(
				bundle.getBundleContext(),
				StringBundler.concat(
					"(&(jakarta.portlet.name=", _PORTLET_NAME, ")(objectClass=",
					Portlet.class.getName(), "))"),
				null);

		try {
			return serviceTracker.waitForService(10_000);
		}
		finally {
			serviceTracker.close();
		}
	}

	private ThemeDisplay _getThemeDisplay(Group group, Layout layout, User user)
		throws Exception {

		ThemeDisplay themeDisplay = new ThemeDisplay();

		themeDisplay.setCompany(
			_companyLocalService.getCompany(layout.getCompanyId()));
		themeDisplay.setLayout(layout);
		themeDisplay.setLayoutSet(layout.getLayoutSet());
		themeDisplay.setLayoutTypePortlet(
			(LayoutTypePortlet)layout.getLayoutType());
		themeDisplay.setPermissionChecker(
			PermissionThreadLocal.getPermissionChecker());
		themeDisplay.setPlid(layout.getPlid());
		themeDisplay.setScopeGroupId(group.getGroupId());
		themeDisplay.setSiteGroupId(layout.getGroupId());
		themeDisplay.setUser(user);

		return themeDisplay;
	}

	private MockLiferayPortletActionRequest _processAction(
			Group group, Portlet portlet, User user, MBMessage... mbMessages)
		throws Exception {

		UserTestUtil.setUser(user);

		MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
			new MockLiferayPortletActionRequest();

		mockLiferayPortletActionRequest.setAttribute(
			JavaConstants.JAKARTA_PORTLET_CONFIG,
			PortletConfigFactoryUtil.create(
				_portletLocalService.getPortletById(_PORTLET_NAME), null));
		mockLiferayPortletActionRequest.setAttribute(
			WebKeys.PORTLET_ID, _PORTLET_NAME);
		mockLiferayPortletActionRequest.setAttribute(
			WebKeys.THEME_DISPLAY,
			_getThemeDisplay(
				group,
				LayoutTestUtil.addTypePortletLayout(
					TestPropsValues.getGroupId()),
				user));
		mockLiferayPortletActionRequest.setParameter(
			ActionRequest.ACTION_NAME, "markNotSpamMBMessages");
		mockLiferayPortletActionRequest.setParameter(
			"notSpamMBMessageIds",
			StringUtil.merge(
				ListUtil.toLongArray(
					ListUtil.fromArray(mbMessages),
					MBMessage.MESSAGE_ID_ACCESSOR)));
		mockLiferayPortletActionRequest.setPortletSession(
			new MockPortletSession());

		portlet.processAction(
			mockLiferayPortletActionRequest,
			new MockLiferayPortletActionResponse());

		return mockLiferayPortletActionRequest;
	}

	private void _testMarkNotSpamMBMessagesWithOtherGroupMessage(
			Group group, Portlet portlet, User user)
		throws Exception {

		Group otherGroup = GroupTestUtil.addGroup();

		_userLocalService.addGroupUser(
			otherGroup.getGroupId(), user.getUserId());

		UserTestUtil.addUserGroupRole(
			user.getUserId(), otherGroup.getGroupId(),
			RoleConstants.SITE_ADMINISTRATOR);

		MBMessage mbMessage = _addDeniedMessage(group);
		MBMessage otherMBMessage = _addDeniedMessage(otherGroup);

		MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
			_processAction(group, portlet, user, mbMessage, otherMBMessage);

		Assert.assertTrue(
			SessionErrors.contains(
				mockLiferayPortletActionRequest,
				PrincipalException.class.getName()));

		_assertStatus(mbMessage, WorkflowConstants.STATUS_DENIED);
		_assertStatus(otherMBMessage, WorkflowConstants.STATUS_DENIED);
	}

	private void _testMarkNotSpamMBMessagesWithScopeGroupMessage(
			Group group, Portlet portlet, User user)
		throws Exception {

		MBMessage mbMessage = _addDeniedMessage(group);

		MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
			_processAction(group, portlet, user, mbMessage);

		Assert.assertTrue(
			SessionErrors.isEmpty(mockLiferayPortletActionRequest));

		_assertStatus(mbMessage, WorkflowConstants.STATUS_APPROVED);
	}

	private void _testMarkNotSpamMBMessagesWithoutPermission(
			Group group, Portlet portlet, User user)
		throws Exception {

		MBMessage mbMessage = _addDeniedMessage(group);
		MBMessage otherMBMessage = _addDeniedMessage(GroupTestUtil.addGroup());

		MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
			_processAction(group, portlet, user, mbMessage, otherMBMessage);

		Assert.assertTrue(
			SessionErrors.contains(
				mockLiferayPortletActionRequest,
				PrincipalException.MustHavePermission.class.getName()));

		_assertStatus(mbMessage, WorkflowConstants.STATUS_DENIED);
		_assertStatus(otherMBMessage, WorkflowConstants.STATUS_DENIED);
	}

	private static final String _PORTLET_NAME =
		"com_liferay_akismet_web_portlet_ModerationPortlet";

	@Inject
	private CompanyLocalService _companyLocalService;

	@Inject
	private MBMessageLocalService _mbMessageLocalService;

	@Inject
	private PortletLocalService _portletLocalService;

	@Inject
	private UserLocalService _userLocalService;

}