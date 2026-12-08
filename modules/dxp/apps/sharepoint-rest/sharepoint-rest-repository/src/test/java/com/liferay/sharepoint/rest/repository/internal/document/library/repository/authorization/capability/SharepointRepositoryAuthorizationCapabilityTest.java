/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.sharepoint.rest.repository.internal.document.library.repository.authorization.capability;

import com.liferay.document.library.repository.authorization.oauth2.Token;
import com.liferay.document.library.repository.authorization.oauth2.TokenStore;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.repository.DocumentRepository;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;
import com.liferay.sharepoint.rest.repository.internal.configuration.SharepointRepositoryConfiguration;
import com.liferay.sharepoint.rest.repository.internal.document.library.repository.authorization.oauth2.SharepointRepositoryAuthenticationResult;
import com.liferay.sharepoint.rest.repository.internal.document.library.repository.authorization.oauth2.SharepointRepositoryToken;
import com.liferay.sharepoint.rest.repository.internal.document.library.repository.authorization.oauth2.SharepointRepositoryTokenBroker;

import com.microsoft.aad.msal4j.IAuthenticationResult;
import com.microsoft.aad.msal4j.MsalClientException;
import com.microsoft.aad.msal4j.MsalInteractionRequiredException;

import jakarta.portlet.PortletRequest;
import jakarta.portlet.PortletResponse;

import java.lang.reflect.Constructor;

import java.util.Collections;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.concurrent.ExecutionException;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.Mockito;
import org.mockito.stubbing.Stubber;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * @author Akhash Ramprakash
 */
public class SharepointRepositoryAuthorizationCapabilityTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() throws Exception {
		Mockito.when(
			_portal.getHttpServletRequest(_portletRequest)
		).thenReturn(
			_mockHttpServletRequest
		);

		Mockito.when(
			_portal.getOriginalServletRequest(_mockHttpServletRequest)
		).thenReturn(
			_mockHttpServletRequest
		);

		Mockito.when(
			_portal.getUserId(_mockHttpServletRequest)
		).thenReturn(
			_USER_ID
		);

		PortalUtil portalUtil = new PortalUtil();

		portalUtil.setPortal(_portal);

		_sharepointRepositoryAuthorizationCapability =
			new SharepointRepositoryAuthorizationCapability(
				Mockito.mock(DocumentRepository.class), _tokenStore,
				_sharepointRepositoryConfiguration,
				_sharepointRepositoryTokenBroker);

		Mockito.when(
			_sharepointRepositoryConfiguration.name()
		).thenReturn(
			_NAME
		);

		Mockito.doAnswer(
			invocation -> Mockito.when(
				_tokenStore.get(_NAME, _USER_ID)
			).thenReturn(
				null
			)
		).when(
			_tokenStore
		).delete(
			_NAME, _USER_ID
		);

		Mockito.when(
			_sharepointRepositoryTokenBroker.getAuthorizationRequestUrl(
				Mockito.anyString(), Mockito.any(), Mockito.anyString())
		).thenReturn(
			_AUTHORIZATION_REQUEST_URL
		);
	}

	@Test
	public void testAuthorize() throws Exception {
		_testAuthorizeWhenTokenAccountIsNull();
		_testAuthorizeWhenTokenCacheIsInvalid();
		_testAuthorizeWhenTokenRequiresInteraction();
		_testAuthorizeWhenTokenRequiresInteractionOnFileEntry();
	}

	@Test
	public void testHasCustomRedirectFlow() throws Exception {
		_testHasCustomRedirectFlowWhenTokenIsValid();
		_testHasCustomRedirectFlowWhenTokenRequestFails();
	}

	private MsalInteractionRequiredException
			_createMsalInteractionRequiredException()
		throws Exception {

		Class<?> errorResponseClass = Class.forName(
			"com.microsoft.aad.msal4j.ErrorResponse");

		Constructor<?> errorResponseConstructor =
			errorResponseClass.getDeclaredConstructor();

		errorResponseConstructor.setAccessible(true);

		Constructor<MsalInteractionRequiredException>
			msalInteractionRequiredExceptionConstructor =
				MsalInteractionRequiredException.class.getConstructor(
					errorResponseClass, Map.class);

		return msalInteractionRequiredExceptionConstructor.newInstance(
			errorResponseConstructor.newInstance(), Collections.emptyMap());
	}

	private void _setUpRequestAccessTokenSilently(Stubber stubber)
		throws Exception {

		stubber.when(
			_sharepointRepositoryTokenBroker
		).requestAccessTokenSilently(
			_token
		);

		_mockHttpServletResponse = new MockHttpServletResponse();

		Mockito.when(
			_portal.getHttpServletResponse(_portletResponse)
		).thenReturn(
			_mockHttpServletResponse
		);

		Mockito.when(
			_tokenStore.get(_NAME, _USER_ID)
		).thenReturn(
			_token
		);
	}

	private void _testAuthorizeWhenTokenAccountIsNull() throws Exception {
		_setUpRequestAccessTokenSilently(
			Mockito.doThrow(new NoSuchElementException()));

		Assert.assertTrue(
			_sharepointRepositoryAuthorizationCapability.hasCustomRedirectFlow(
				_portletRequest, _portletResponse));

		_sharepointRepositoryAuthorizationCapability.authorize(
			_portletRequest, _portletResponse);

		Assert.assertEquals(
			_AUTHORIZATION_REQUEST_URL,
			_mockHttpServletResponse.getRedirectedUrl());
		Assert.assertNull(_tokenStore.get(_NAME, _USER_ID));
	}

	private void _testAuthorizeWhenTokenCacheIsInvalid() throws Exception {
		_setUpRequestAccessTokenSilently(Mockito.doReturn(null));

		Assert.assertTrue(
			_sharepointRepositoryAuthorizationCapability.hasCustomRedirectFlow(
				_portletRequest, _portletResponse));

		_sharepointRepositoryAuthorizationCapability.authorize(
			_portletRequest, _portletResponse);

		Assert.assertEquals(
			_AUTHORIZATION_REQUEST_URL,
			_mockHttpServletResponse.getRedirectedUrl());
		Assert.assertNull(_tokenStore.get(_NAME, _USER_ID));
	}

	private void _testAuthorizeWhenTokenRequiresInteraction() throws Exception {
		_setUpRequestAccessTokenSilently(
			Mockito.doThrow(
				new ExecutionException(
					_createMsalInteractionRequiredException())));

		if (_sharepointRepositoryAuthorizationCapability.hasCustomRedirectFlow(
				_portletRequest, _portletResponse)) {

			_sharepointRepositoryAuthorizationCapability.authorize(
				_portletRequest, _portletResponse);
		}

		Assert.assertEquals(
			_AUTHORIZATION_REQUEST_URL,
			_mockHttpServletResponse.getRedirectedUrl());
		Assert.assertNull(_tokenStore.get(_NAME, _USER_ID));
	}

	private void _testAuthorizeWhenTokenRequiresInteractionOnFileEntry()
		throws Exception {

		_setUpRequestAccessTokenSilently(
			Mockito.doThrow(
				new ExecutionException(
					_createMsalInteractionRequiredException())));

		_sharepointRepositoryAuthorizationCapability.authorize(
			_portletRequest, _portletResponse);

		Assert.assertEquals(
			_AUTHORIZATION_REQUEST_URL,
			_mockHttpServletResponse.getRedirectedUrl());
		Assert.assertTrue(
			_sharepointRepositoryAuthorizationCapability.hasCustomRedirectFlow(
				_portletRequest, _portletResponse));
		Assert.assertNull(_tokenStore.get(_NAME, _USER_ID));
	}

	private void _testHasCustomRedirectFlowWhenTokenIsValid() throws Exception {
		_setUpRequestAccessTokenSilently(
			Mockito.doReturn(
				new SharepointRepositoryAuthenticationResult(
					Mockito.mock(IAuthenticationResult.class),
					RandomTestUtil.randomString())));

		Assert.assertFalse(
			_sharepointRepositoryAuthorizationCapability.hasCustomRedirectFlow(
				_portletRequest, _portletResponse));
		Assert.assertNull(_mockHttpServletResponse.getRedirectedUrl());
		Assert.assertSame(_token, _tokenStore.get(_NAME, _USER_ID));

		Mockito.verify(
			_tokenStore
		).save(
			Mockito.eq(_NAME), Mockito.eq(_USER_ID), Mockito.any(Token.class)
		);
	}

	private void _testHasCustomRedirectFlowWhenTokenRequestFails()
		throws Exception {

		_setUpRequestAccessTokenSilently(
			Mockito.doThrow(
				new ExecutionException(
					new MsalClientException(
						RandomTestUtil.randomString(),
						RandomTestUtil.randomString()))));

		Assert.assertThrows(
			PortalException.class,
			() ->
				_sharepointRepositoryAuthorizationCapability.
					hasCustomRedirectFlow(_portletRequest, _portletResponse));

		Assert.assertNull(_mockHttpServletResponse.getRedirectedUrl());
		Assert.assertSame(_token, _tokenStore.get(_NAME, _USER_ID));
	}

	private static final String _AUTHORIZATION_REQUEST_URL =
		"https://login.microsoftonline.com/" + RandomTestUtil.randomString();

	private static final String _NAME = RandomTestUtil.randomString();

	private static final long _USER_ID = RandomTestUtil.randomLong();

	private final MockHttpServletRequest _mockHttpServletRequest =
		new MockHttpServletRequest();
	private MockHttpServletResponse _mockHttpServletResponse;
	private final Portal _portal = Mockito.mock(Portal.class);
	private final PortletRequest _portletRequest = Mockito.mock(
		PortletRequest.class);
	private final PortletResponse _portletResponse = Mockito.mock(
		PortletResponse.class);
	private SharepointRepositoryAuthorizationCapability
		_sharepointRepositoryAuthorizationCapability;
	private final SharepointRepositoryConfiguration
		_sharepointRepositoryConfiguration = Mockito.mock(
			SharepointRepositoryConfiguration.class);
	private final SharepointRepositoryTokenBroker
		_sharepointRepositoryTokenBroker = Mockito.mock(
			SharepointRepositoryTokenBroker.class);
	private final Token _token = SharepointRepositoryToken.newInstance(
		RandomTestUtil.randomString());
	private final TokenStore _tokenStore = Mockito.mock(TokenStore.class);

}