/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.document.library.opener.onedrive.web.internal.servlet;

import com.liferay.document.library.opener.oauth.OAuth2State;
import com.liferay.document.library.opener.onedrive.web.internal.oauth.OAuth2Manager;
import com.liferay.document.library.opener.onedrive.web.internal.oauth.OAuth2StateUtil;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.servlet.SessionErrors;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.SetUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import jakarta.servlet.http.HttpServletRequest;

import java.net.SocketException;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Test;

import org.mockito.Mockito;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * @author Akhash Ramprakash
 */
public class OneDriveOAuth2ServletTest {

	@ClassRule
	public static LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() throws Exception {
		Mockito.when(
			_oAuth2Manager.createAccessToken(
				Mockito.anyLong(), Mockito.anyLong(),
				Mockito.eq(_CODE_PORTAL_EXCEPTION), Mockito.anyString())
		).thenThrow(
			new PortalException()
		);

		Mockito.when(
			_oAuth2Manager.createAccessToken(
				Mockito.anyLong(), Mockito.anyLong(),
				Mockito.eq(_CODE_SOCKET_EXCEPTION), Mockito.anyString())
		).thenThrow(
			new SocketException()
		);

		ReflectionTestUtil.setFieldValue(
			_oneDriveOAuth2Servlet, "_oAuth2Manager", _oAuth2Manager);

		Mockito.when(
			_portal.escapeRedirect(Mockito.anyString())
		).thenAnswer(
			invocation -> invocation.getArgument(0)
		);

		Mockito.when(
			_portal.getOriginalServletRequest(
				Mockito.any(HttpServletRequest.class))
		).thenAnswer(
			invocation -> invocation.getArgument(0)
		);

		Mockito.when(
			_portal.getPortalURL(Mockito.any(HttpServletRequest.class))
		).thenReturn(
			_URL_PORTAL
		);

		ReflectionTestUtil.setFieldValue(
			_oneDriveOAuth2Servlet, "_portal", _portal);

		PortalUtil portalUtil = new PortalUtil();

		portalUtil.setPortal(_portal);
	}

	@Test
	@TestInfo("LPD-119578")
	public void testDoGet() throws Exception {

		// Code

		_testDoGet(RandomTestUtil.randomString(), _URL_SUCCESS, _STATE);

		// Code with PortalException

		_testDoGet(
			_CODE_PORTAL_EXCEPTION, _URL_FAILURE, _STATE,
			PortalException.class.getName());

		// Code with SocketException

		_testDoGet(
			_CODE_SOCKET_EXCEPTION, _URL_FAILURE, _STATE,
			"externalServiceFailed");

		// Invalid state

		_testDoGet(
			RandomTestUtil.randomString(), _URL_FAILURE,
			RandomTestUtil.randomString());

		// No code

		_testDoGet(StringPool.BLANK, _URL_FAILURE, _STATE);

		// Null escaped redirect

		Mockito.when(
			_portal.escapeRedirect(_URL_SUCCESS)
		).thenReturn(
			null
		);

		_testDoGet(RandomTestUtil.randomString(), _URL_PORTAL, _STATE);
	}

	private void _testDoGet(
			String code, String expectedRedirectedURL, String state,
			String... expectedSessionErrorKeys)
		throws Exception {

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setParameter("code", code);
		mockHttpServletRequest.setParameter("state", state);

		OAuth2StateUtil.save(
			mockHttpServletRequest,
			new OAuth2State(
				RandomTestUtil.randomLong(), _URL_SUCCESS, _URL_FAILURE,
				_STATE));

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		_oneDriveOAuth2Servlet.doGet(
			mockHttpServletRequest, mockHttpServletResponse);

		Assert.assertEquals(
			expectedRedirectedURL, mockHttpServletResponse.getRedirectedUrl());

		Assert.assertEquals(
			SetUtil.fromArray(expectedSessionErrorKeys),
			SessionErrors.keySet(mockHttpServletRequest));
	}

	private static final String _CODE_PORTAL_EXCEPTION =
		RandomTestUtil.randomString();

	private static final String _CODE_SOCKET_EXCEPTION =
		RandomTestUtil.randomString();

	private static final String _STATE = RandomTestUtil.randomString();

	private static final String _URL_FAILURE =
		"/" + RandomTestUtil.randomString();

	private static final String _URL_PORTAL =
		"http://" + RandomTestUtil.randomString() + ".com";

	private static final String _URL_SUCCESS =
		"/" + RandomTestUtil.randomString();

	private final OAuth2Manager _oAuth2Manager = Mockito.mock(
		OAuth2Manager.class);
	private final OneDriveOAuth2Servlet _oneDriveOAuth2Servlet =
		new OneDriveOAuth2Servlet();
	private final Portal _portal = Mockito.mock(Portal.class);

}