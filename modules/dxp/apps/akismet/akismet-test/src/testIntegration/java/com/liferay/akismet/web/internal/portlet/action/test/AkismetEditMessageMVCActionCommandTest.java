/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.akismet.web.internal.portlet.action.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.message.boards.constants.MBPortletKeys;
import com.liferay.message.boards.model.MBMessage;
import com.liferay.message.boards.service.MBMessageLocalService;
import com.liferay.message.boards.test.util.MBTestUtil;
import com.liferay.osgi.util.ServiceTrackerFactory;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.configuration.test.util.ConfigurationTemporarySwapper;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.LayoutTypePortlet;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.portlet.PortletConfigFactoryUtil;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCActionCommand;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.PortletLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionResponse;
import com.liferay.portal.kernel.test.portlet.MockPortletSession;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.CompanyTestUtil;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.Constants;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.kernel.util.JavaConstants;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.FeatureFlags;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import jakarta.portlet.PortletException;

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
public class AkismetEditMessageMVCActionCommandTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@FeatureFlags(featureFlags = @FeatureFlag("LPD-40706"))
	@Test
	public void testProcessAction() throws Exception {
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

			MVCActionCommand mvcActionCommand = _getMVCActionCommand();

			_testProcessActionWithChildGroupMessage(
				group, mvcActionCommand, user);

			_assertProcessActionFails(
				group,
				_addMessage(
					GroupTestUtil.addGroup(group.getGroupId()),
					TestPropsValues.getUserId()),
				mvcActionCommand, user);

			_testProcessActionWithCompanyGroup(group, mvcActionCommand, user);
			_testProcessActionWithCompanyGroupAndOtherCompanyMessage(
				mvcActionCommand);
			_testProcessActionWithGrandchildGroupMessage(
				group, mvcActionCommand, user);
			_testProcessActionWithOtherGroupMessage(
				group, mvcActionCommand, user);
			_testProcessActionWithScopeGroupMessage(
				group, mvcActionCommand, user);
		}
	}

	private void _addGroupAdministrator(Group group, User user)
		throws Exception {

		_userLocalService.addGroupUser(group.getGroupId(), user.getUserId());

		UserTestUtil.addUserGroupRole(
			user.getUserId(), group.getGroupId(),
			RoleConstants.SITE_ADMINISTRATOR);
	}

	private MBMessage _addMessage(Group group, long userId) throws Exception {
		return MBTestUtil.addMessage(
			group.getGroupId(), userId, RandomTestUtil.randomString(),
			RandomTestUtil.randomString());
	}

	private void _assertProcessActionFails(
			Group group, MBMessage mbMessage, MVCActionCommand mvcActionCommand,
			User user)
		throws Exception {

		PortletException portletException = Assert.assertThrows(
			PortletException.class,
			() -> _processAction(
				group, mbMessage.getMessageId(), mvcActionCommand, user));

		Assert.assertTrue(
			portletException.getCause() instanceof PrincipalException);

		_assertStatus(mbMessage, WorkflowConstants.STATUS_APPROVED);
	}

	private void _assertStatus(MBMessage mbMessage, int status)
		throws Exception {

		mbMessage = _mbMessageLocalService.getMessage(mbMessage.getMessageId());

		Assert.assertEquals(status, mbMessage.getStatus());
	}

	private MVCActionCommand _getMVCActionCommand() throws Exception {
		Bundle bundle = FrameworkUtil.getBundle(
			AkismetEditMessageMVCActionCommandTest.class);

		ServiceTracker<MVCActionCommand, MVCActionCommand> serviceTracker =
			ServiceTrackerFactory.open(
				bundle.getBundleContext(),
				StringBundler.concat(
					"(&(component.name=com.liferay.akismet.web.internal.",
					"portlet.action.AkismetEditMessageMVCActionCommand)",
					"(objectClass=", MVCActionCommand.class.getName(), "))"),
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

	private void _processAction(
			Group group, long messageId, MVCActionCommand mvcActionCommand,
			User user)
		throws Exception {

		UserTestUtil.setUser(user);

		MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
			new MockLiferayPortletActionRequest();

		mockLiferayPortletActionRequest.setAttribute(
			JavaConstants.JAKARTA_PORTLET_CONFIG,
			PortletConfigFactoryUtil.create(
				_portletLocalService.getPortletById(
					MBPortletKeys.MESSAGE_BOARDS_ADMIN),
				null));
		mockLiferayPortletActionRequest.setAttribute(
			WebKeys.PORTLET_ID, MBPortletKeys.MESSAGE_BOARDS_ADMIN);
		mockLiferayPortletActionRequest.setAttribute(
			WebKeys.THEME_DISPLAY,
			_getThemeDisplay(
				group,
				LayoutTestUtil.addTypePortletLayout(
					TestPropsValues.getGroupId()),
				user));
		mockLiferayPortletActionRequest.setParameter(
			Constants.CMD, "updateStatus");
		mockLiferayPortletActionRequest.setParameter(
			"messageId", String.valueOf(messageId));
		mockLiferayPortletActionRequest.setParameter("spam", "true");
		mockLiferayPortletActionRequest.setPortletSession(
			new MockPortletSession());

		mvcActionCommand.processAction(
			mockLiferayPortletActionRequest,
			new MockLiferayPortletActionResponse());
	}

	private void _testProcessActionWithChildGroupMessage(
			Group group, MVCActionCommand mvcActionCommand, User user)
		throws Exception {

		Group childGroup = GroupTestUtil.addGroup(group.getGroupId());

		_addGroupAdministrator(childGroup, user);

		MBMessage mbMessage = _addMessage(
			childGroup, TestPropsValues.getUserId());

		_processAction(group, mbMessage.getMessageId(), mvcActionCommand, user);

		_assertStatus(mbMessage, WorkflowConstants.STATUS_DENIED);
	}

	private void _testProcessActionWithCompanyGroup(
			Group group, MVCActionCommand mvcActionCommand, User user)
		throws Exception {

		Company company = _companyLocalService.getCompany(group.getCompanyId());

		MBMessage mbMessage = _addMessage(group, TestPropsValues.getUserId());

		_processAction(
			company.getGroup(), mbMessage.getMessageId(), mvcActionCommand,
			user);

		_assertStatus(mbMessage, WorkflowConstants.STATUS_DENIED);
	}

	private void _testProcessActionWithCompanyGroupAndOtherCompanyMessage(
			MVCActionCommand mvcActionCommand)
		throws Exception {

		Company otherCompany = CompanyTestUtil.addCompany();

		try {
			User adminUser = UserTestUtil.getAdminUser(
				otherCompany.getCompanyId());

			Company company = _companyLocalService.getCompany(
				TestPropsValues.getCompanyId());

			_assertProcessActionFails(
				company.getGroup(),
				_addMessage(
					GroupTestUtil.addGroupToCompany(
						otherCompany.getCompanyId()),
					adminUser.getUserId()),
				mvcActionCommand, TestPropsValues.getUser());
		}
		finally {
			_companyLocalService.deleteCompany(otherCompany);
		}
	}

	private void _testProcessActionWithGrandchildGroupMessage(
			Group group, MVCActionCommand mvcActionCommand, User user)
		throws Exception {

		Group childGroup = GroupTestUtil.addGroup(group.getGroupId());

		_addGroupAdministrator(childGroup, user);

		Group grandchildGroup = GroupTestUtil.addGroup(childGroup.getGroupId());

		_addGroupAdministrator(grandchildGroup, user);

		_assertProcessActionFails(
			group, _addMessage(grandchildGroup, TestPropsValues.getUserId()),
			mvcActionCommand, user);
	}

	private void _testProcessActionWithOtherGroupMessage(
			Group group, MVCActionCommand mvcActionCommand, User user)
		throws Exception {

		Group otherGroup = GroupTestUtil.addGroup();

		_addGroupAdministrator(otherGroup, user);

		_assertProcessActionFails(
			group, _addMessage(otherGroup, TestPropsValues.getUserId()),
			mvcActionCommand, user);
	}

	private void _testProcessActionWithScopeGroupMessage(
			Group group, MVCActionCommand mvcActionCommand, User user)
		throws Exception {

		MBMessage mbMessage = _addMessage(group, TestPropsValues.getUserId());

		_processAction(group, mbMessage.getMessageId(), mvcActionCommand, user);

		_assertStatus(mbMessage, WorkflowConstants.STATUS_DENIED);
	}

	@Inject
	private CompanyLocalService _companyLocalService;

	@Inject
	private MBMessageLocalService _mbMessageLocalService;

	@Inject
	private PortletLocalService _portletLocalService;

	@Inject
	private UserLocalService _userLocalService;

}