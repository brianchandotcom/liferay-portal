/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.document.library.opener.google.drive.web.internal.servlet.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.document.library.opener.oauth.OAuth2State;
import com.liferay.portal.kernel.service.ServiceContextThreadLocal;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import jakarta.servlet.Servlet;
import jakarta.servlet.http.HttpSession;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * @author Brian Wulbern
 */
@RunWith(Arquillian.class)
public class GoogleDriveOAuth2ServletTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		ServiceContextThreadLocal.pushServiceContext(
			ServiceContextTestUtil.getServiceContext());
	}

	@After
	public void tearDown() {
		ServiceContextThreadLocal.popServiceContext();
	}

	@Test
	@TestInfo("LPD-119576")
	public void testDoGet() throws Exception {
		_testDoGetWithInvalidState();
		_testDoGetWithoutCode();
	}

	private void _testDoGetWithInvalidState() throws Exception {
		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		HttpSession httpSession = mockHttpServletRequest.getSession();

		httpSession.setAttribute(
			"google-oauth2-state",
			new OAuth2State(
				RandomTestUtil.randomLong(),
				"http://" + RandomTestUtil.randomString() + ".com",
				"http://" + RandomTestUtil.randomString() + ".com",
				RandomTestUtil.randomString()));

		mockHttpServletRequest.setMethod("GET");
		mockHttpServletRequest.setParameter(
			"state", RandomTestUtil.randomString());

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		_servlet.service(mockHttpServletRequest, mockHttpServletResponse);

		Assert.assertEquals(
			_portal.getPortalURL(mockHttpServletRequest),
			mockHttpServletResponse.getRedirectedUrl());
	}

	private void _testDoGetWithoutCode() throws Exception {
		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		HttpSession httpSession = mockHttpServletRequest.getSession();

		mockHttpServletRequest.setMethod("GET");

		String state = RandomTestUtil.randomString();

		mockHttpServletRequest.setParameter("state", state);

		httpSession.setAttribute(
			"google-oauth2-state",
			new OAuth2State(
				RandomTestUtil.randomLong(),
				"http://" + RandomTestUtil.randomString() + ".com",
				"http://" + RandomTestUtil.randomString() + ".com", state));

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		_servlet.service(mockHttpServletRequest, mockHttpServletResponse);

		Assert.assertEquals(
			_portal.getPortalURL(mockHttpServletRequest),
			mockHttpServletResponse.getRedirectedUrl());
	}

	@Inject
	private Portal _portal;

	@Inject(
		filter = "osgi.http.whiteboard.servlet.name=com.liferay.document.library.opener.google.drive.web.internal.servlet.GoogleDriveOAuth2Servlet"
	)
	private Servlet _servlet;

}