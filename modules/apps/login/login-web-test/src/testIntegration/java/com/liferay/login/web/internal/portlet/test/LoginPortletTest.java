/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.login.web.internal.portlet.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.login.web.constants.LoginPortletKeys;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.Http;
import com.liferay.portal.kernel.util.HttpComponentsUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Álvaro Saugar
 */
@RunWith(Arquillian.class)
public class LoginPortletTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Test
	public void testRender() throws Exception {
		_user = UserTestUtil.addUser();

		_userLocalService.updateStatus(
			_user, WorkflowConstants.STATUS_INCOMPLETE, new ServiceContext());

		String url =
			"http://localhost:" + _portal.getPortalServerPort(false) +
				"/c/portal/render_portlet";

		url = HttpComponentsUtil.addParameter(
			url, "p_l_id", TestPropsValues.getPlid());
		url = HttpComponentsUtil.addParameter(
			url, "p_p_id", LoginPortletKeys.LOGIN);
		url = HttpComponentsUtil.addParameter(url, "p_p_lifecycle", "0");

		String namespace = _portal.getPortletNamespace(LoginPortletKeys.LOGIN);

		url = HttpComponentsUtil.addParameter(
			url, namespace + "mvcPath", "/update_account.jsp");

		String content = _http.URLtoString(
			HttpComponentsUtil.addParameter(
				HttpComponentsUtil.addParameter(
					url, namespace + "emailAddress", _user.getEmailAddress()),
				namespace + "screenName", _user.getScreenName()));

		Assert.assertTrue(content.contains(_user.getEmailAddress()));
		Assert.assertTrue(content.contains(_user.getScreenName()));

		content = _http.URLtoString(
			HttpComponentsUtil.addParameter(
				url, namespace + "userId", _user.getUserId()));

		Assert.assertFalse(content.contains(_user.getEmailAddress()));
		Assert.assertFalse(content.contains(_user.getScreenName()));
		Assert.assertTrue(content.contains(namespace + "emailAddress"));
	}

	@Inject
	private Http _http;

	@Inject
	private Portal _portal;

	@DeleteAfterTestRun
	private User _user;

	@Inject
	private UserLocalService _userLocalService;

}