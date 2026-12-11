/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.security.auth.tunnel;

import com.liferay.petra.lang.SafeCloseable;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.security.auth.RemoteAuthException;
import com.liferay.portal.kernel.security.auth.http.HttpAuthorizationHeader;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.service.UserLocalServiceUtil;
import com.liferay.portal.kernel.servlet.HttpHeaders;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.util.PropsValuesTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.Base64;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.model.impl.UserImpl;
import com.liferay.portal.security.auth.http.HttpAuthManagerUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.net.HttpURLConnection;

import java.nio.charset.StandardCharsets;

import java.security.Key;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

import org.springframework.mock.web.MockHttpServletRequest;

/**
 * @author Lucas Miranda
 */
public class TunnelAuthenticationManagerImplTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	public void testGetSharedSecretKey() throws Exception {
		try (SafeCloseable safeCloseable1 =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"FIPS_ENABLED", false);
			SafeCloseable safeCloseable2 =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"TUNNELING_SERVLET_ENCRYPTION_ALGORITHM", "Blowfish");
			SafeCloseable safeCloseable3 =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"TUNNELING_SERVLET_SHARED_SECRET", _SHARED_SECRET);
			SafeCloseable safeCloseable4 =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"TUNNELING_SERVLET_SHARED_SECRET_HEX", false)) {

			Key key = _getSharedSecretKey();

			Assert.assertEquals("Blowfish", key.getAlgorithm());
		}

		try (SafeCloseable safeCloseable1 =
				PropsValuesTestUtil.swapWithSafeCloseable("FIPS_ENABLED", true);
			SafeCloseable safeCloseable2 =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"TUNNELING_SERVLET_SHARED_SECRET", _SHARED_SECRET);
			SafeCloseable safeCloseable3 =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"TUNNELING_SERVLET_SHARED_SECRET_HEX", false)) {

			try (SafeCloseable safeCloseable4 =
					PropsValuesTestUtil.swapWithSafeCloseable(
						"TUNNELING_SERVLET_ENCRYPTION_ALGORITHM", "AES")) {

				Key key = _getSharedSecretKey();

				Assert.assertEquals("AES", key.getAlgorithm());
			}
		}
	}

	@Test
	public void testGetUserId() throws Exception {
		UserLocalService userLocalService = Mockito.mock(
			UserLocalService.class);

		User user = new UserImpl();

		user.setUserId(RandomTestUtil.randomLong());

		Mockito.when(
			userLocalService.fetchUser(user.getUserId())
		).thenReturn(
			user
		);

		try (SafeCloseable safeCloseable1 =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"TUNNELING_SERVLET_ENCRYPTION_ALGORITHM",
					RandomTestUtil.randomString());
			SafeCloseable safeCloseable2 =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"TUNNELING_SERVLET_SHARED_SECRET", _SHARED_SECRET);
			SafeCloseable safeCloseable3 =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"TUNNELING_SERVLET_SHARED_SECRET_HEX", false);
			AutoCloseable autoCloseable =
				ReflectionTestUtil.setFieldValueWithAutoCloseable(
					UserLocalServiceUtil.class, "_service", userLocalService)) {

			MockHttpServletRequest mockHttpServletRequest =
				_getMockHttpServletRequest(String.valueOf(user.getUserId()));

			Assert.assertEquals(
				user.getUserId(),
				_tunnelAuthenticationManagerImpl.getUserId(
					mockHttpServletRequest));

			HttpAuthorizationHeader httpAuthorizationHeader =
				HttpAuthManagerUtil.parse(mockHttpServletRequest);

			httpAuthorizationHeader.setAuthParameter(
				HttpAuthorizationHeader.AUTH_PARAMETER_NAME_USERNAME,
				String.valueOf(RandomTestUtil.randomLong()));

			mockHttpServletRequest.removeHeader(HttpHeaders.AUTHORIZATION);
			mockHttpServletRequest.addHeader(
				HttpHeaders.AUTHORIZATION, httpAuthorizationHeader.toString());

			RemoteAuthException remoteAuthException = Assert.assertThrows(
				RemoteAuthException.class,
				() -> _tunnelAuthenticationManagerImpl.getUserId(
					mockHttpServletRequest));

			Assert.assertEquals(
				RemoteAuthException.WRONG_SHARED_SECRET,
				remoteAuthException.getType());
		}
	}

	@Test
	public void testSetCredentials() throws Exception {
		String sharedSecret = "0b".repeat(32);

		try (SafeCloseable safeCloseable1 =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"TUNNELING_SERVLET_ENCRYPTION_ALGORITHM",
					RandomTestUtil.randomString());
			SafeCloseable safeCloseable2 =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"TUNNELING_SERVLET_SHARED_SECRET", sharedSecret);
			SafeCloseable safeCloseable3 =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"TUNNELING_SERVLET_SHARED_SECRET_HEX", true)) {

			Mac mac = Mac.getInstance("HmacSHA256");

			mac.init(
				new SecretKeySpec(
					StringUtil.hexStringToBytes(sharedSecret), "HmacSHA256"));

			String login = RandomTestUtil.randomString();

			byte[] bytes = mac.doFinal(login.getBytes(StandardCharsets.UTF_8));

			HttpAuthorizationHeader httpAuthorizationHeader =
				HttpAuthManagerUtil.parse(_getMockHttpServletRequest(login));

			Assert.assertEquals(
				Base64.encode(bytes),
				httpAuthorizationHeader.getAuthParameter(
					HttpAuthorizationHeader.AUTH_PARAMETER_NAME_PASSWORD));
		}
	}

	private MockHttpServletRequest _getMockHttpServletRequest(String login)
		throws Exception {

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		HttpURLConnection httpURLConnection = Mockito.mock(
			HttpURLConnection.class);

		_tunnelAuthenticationManagerImpl.setCredentials(
			login, httpURLConnection);

		ArgumentCaptor<String> argumentCaptor = ArgumentCaptor.forClass(
			String.class);

		Mockito.verify(
			httpURLConnection
		).setRequestProperty(
			Mockito.eq(HttpHeaders.AUTHORIZATION), argumentCaptor.capture()
		);

		mockHttpServletRequest.addHeader(
			HttpHeaders.AUTHORIZATION, argumentCaptor.getValue());

		return mockHttpServletRequest;
	}

	private Key _getSharedSecretKey() {
		return ReflectionTestUtil.invoke(
			_tunnelAuthenticationManagerImpl, "getSharedSecretKey",
			new Class<?>[0]);
	}

	private static final String _SHARED_SECRET = RandomTestUtil.randomString(
		16);

	private final TunnelAuthenticationManagerImpl
		_tunnelAuthenticationManagerImpl =
			new TunnelAuthenticationManagerImpl();

}