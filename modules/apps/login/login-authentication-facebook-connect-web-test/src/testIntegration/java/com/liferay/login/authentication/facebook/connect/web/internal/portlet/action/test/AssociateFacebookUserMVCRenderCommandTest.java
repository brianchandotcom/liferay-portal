/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.login.authentication.facebook.connect.web.internal.portlet.action.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.portal.configuration.test.util.ConfigurationTemporarySwapper;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCRenderCommand;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletRenderRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletRenderResponse;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.CompanyTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.security.sso.facebook.connect.configuration.FacebookConnectConfiguration;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

import java.util.ArrayList;
import java.util.List;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Álvaro Saugar
 */
@RunWith(Arquillian.class)
public class AssociateFacebookUserMVCRenderCommandTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Test
	public void testRender() throws Exception {
		try (ConfigurationTemporarySwapper configurationTemporarySwapper =
				new ConfigurationTemporarySwapper(
					FacebookConnectConfiguration.class.getName(),
					HashMapDictionaryBuilder.<String, Object>put(
						"enabled", true
					).build())) {

			_testRenderWithActiveUser();
			_testRenderWithIncompleteUser();
			_testRenderWithIncompleteUserFromAnotherCompany();
			_testRenderWithUserIdParameter();
		}
	}

	private User _addIncompleteUser() throws Exception {
		User user = UserTestUtil.addUser();

		_users.add(user);

		return _userLocalService.updateStatus(
			user, WorkflowConstants.STATUS_INCOMPLETE, new ServiceContext());
	}

	private MockLiferayPortletRenderRequest _getMockLiferayPortletRenderRequest(
			long incompleteUserId)
		throws Exception {

		MockLiferayPortletRenderRequest mockLiferayPortletRenderRequest =
			new MockLiferayPortletRenderRequest();

		ThemeDisplay themeDisplay = new ThemeDisplay();

		themeDisplay.setCompany(
			_companyLocalService.fetchCompany(TestPropsValues.getCompanyId()));

		mockLiferayPortletRenderRequest.setAttribute(
			WebKeys.THEME_DISPLAY, themeDisplay);

		if (incompleteUserId > 0) {
			HttpServletRequest httpServletRequest =
				mockLiferayPortletRenderRequest.getHttpServletRequest();

			HttpSession httpSession = httpServletRequest.getSession();

			httpSession.setAttribute(
				"FACEBOOK_CONNECT_INCOMPLETE_USER_ID", incompleteUserId);
		}

		return mockLiferayPortletRenderRequest;
	}

	private void _testRenderWithActiveUser() throws Exception {
		User user = UserTestUtil.addUser();

		_users.add(user);

		MockLiferayPortletRenderRequest mockLiferayPortletRenderRequest =
			_getMockLiferayPortletRenderRequest(user.getUserId());

		Assert.assertEquals(
			"/login.jsp",
			_mvcRenderCommand.render(
				mockLiferayPortletRenderRequest,
				new MockLiferayPortletRenderResponse()));

		Assert.assertNull(
			mockLiferayPortletRenderRequest.getAttribute("selUser"));
	}

	private void _testRenderWithIncompleteUser() throws Exception {
		User user = _addIncompleteUser();

		MockLiferayPortletRenderRequest mockLiferayPortletRenderRequest =
			_getMockLiferayPortletRenderRequest(user.getUserId());

		Assert.assertEquals(
			"/update_account.jsp",
			_mvcRenderCommand.render(
				mockLiferayPortletRenderRequest,
				new MockLiferayPortletRenderResponse()));

		Assert.assertEquals(
			user, mockLiferayPortletRenderRequest.getAttribute("selUser"));
	}

	private void _testRenderWithIncompleteUserFromAnotherCompany()
		throws Exception {

		_company = CompanyTestUtil.addCompany();

		User user = _userLocalService.updateStatus(
			UserTestUtil.addUser(_company), WorkflowConstants.STATUS_INCOMPLETE,
			new ServiceContext());

		MockLiferayPortletRenderRequest mockLiferayPortletRenderRequest =
			_getMockLiferayPortletRenderRequest(user.getUserId());

		Assert.assertEquals(
			"/login.jsp",
			_mvcRenderCommand.render(
				mockLiferayPortletRenderRequest,
				new MockLiferayPortletRenderResponse()));

		Assert.assertNull(
			mockLiferayPortletRenderRequest.getAttribute("selUser"));
	}

	private void _testRenderWithUserIdParameter() throws Exception {
		User user = _addIncompleteUser();

		MockLiferayPortletRenderRequest mockLiferayPortletRenderRequest =
			_getMockLiferayPortletRenderRequest(0);

		mockLiferayPortletRenderRequest.setParameter(
			"userId", String.valueOf(user.getUserId()));

		Assert.assertEquals(
			"/login.jsp",
			_mvcRenderCommand.render(
				mockLiferayPortletRenderRequest,
				new MockLiferayPortletRenderResponse()));

		Assert.assertNull(
			mockLiferayPortletRenderRequest.getAttribute("selUser"));
	}

	@DeleteAfterTestRun
	private Company _company;

	@Inject
	private CompanyLocalService _companyLocalService;

	@Inject(
		filter = "mvc.command.name=/login_authentication_facebook_connect/associate_facebook_user",
		type = MVCRenderCommand.class
	)
	private MVCRenderCommand _mvcRenderCommand;

	@Inject
	private UserLocalService _userLocalService;

	@DeleteAfterTestRun
	private final List<User> _users = new ArrayList<>();

}