/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.analytics.settings.rest.internal.client;

import com.liferay.analytics.settings.configuration.AnalyticsConfiguration;
import com.liferay.oauth2.provider.model.OAuth2Application;
import com.liferay.oauth2.provider.service.OAuth2ApplicationLocalService;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.portal.json.JSONFactoryImpl;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.security.auth.CompanyThreadLocal;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.Base64;
import com.liferay.portal.kernel.util.Http;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.PropsKeys;
import com.liferay.portal.kernel.util.PropsUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;
import com.liferay.portal.util.PortalImpl;

import java.net.HttpURLConnection;

import java.util.Map;

import org.junit.AfterClass;
import org.junit.Assert;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

/**
 * @author Riccardo Ferrari
 */
public class AnalyticsCloudClientTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@BeforeClass
	public static void setUpClass() {
		_analyticsCloudDomainAllowed = PropsUtil.get(
			PropsKeys.ANALYTICS_CLOUD_DOMAIN_ALLOWED);

		PropsUtil.set(PropsKeys.ANALYTICS_CLOUD_DOMAIN_ALLOWED, "*");

		JSONFactoryUtil jsonFactoryUtil = new JSONFactoryUtil();

		jsonFactoryUtil.setJSONFactory(new JSONFactoryImpl());

		PortalUtil portalUtil = new PortalUtil();

		portalUtil.setPortal(new PortalImpl());
	}

	@AfterClass
	public static void tearDownClass() {
		PropsUtil.set(
			PropsKeys.ANALYTICS_CLOUD_DOMAIN_ALLOWED,
			_analyticsCloudDomainAllowed);
	}

	@Before
	public void setUp() {
		Mockito.when(
			_oAuth2ApplicationLocalService.
				fetchOAuth2ApplicationByExternalReferenceCode(
					Mockito.eq("ANALYTICS-CLOUD"), Mockito.anyLong())
		).thenReturn(
			Mockito.mock(OAuth2Application.class)
		);

		_analyticsCloudClient = new AnalyticsCloudClient(
			_http, _oAuth2ApplicationLocalService);
	}

	@Test
	public void testConnectAnalyticsDataSource() throws Exception {
		Company company1 = _getCompany();

		String liferayAnalyticsFaroBackendSecuritySignature1 =
			RandomTestUtil.randomString();
		String liferayAnalyticsFaroBackendURL1 =
			"https://" + RandomTestUtil.randomString();
		String liferayAnalyticsProjectId1 = RandomTestUtil.randomString();

		_connect(
			company1, liferayAnalyticsFaroBackendSecuritySignature1,
			liferayAnalyticsFaroBackendURL1, liferayAnalyticsProjectId1);

		AnalyticsConfiguration analyticsConfiguration2 =
			_getAnalyticsConfiguration();

		Company company2 = _getCompany();

		Http.Options options = _getAnalyticsChannelsPageOptions(
			analyticsConfiguration2, company2);

		_assertOptions(
			analyticsConfiguration2.
				liferayAnalyticsFaroBackendSecuritySignature(),
			analyticsConfiguration2.liferayAnalyticsFaroBackendURL(),
			analyticsConfiguration2.liferayAnalyticsProjectId(), options);

		options = _getAnalyticsChannelsPageOptions(
			_getAnalyticsConfiguration(), company1);

		_assertOptions(
			liferayAnalyticsFaroBackendSecuritySignature1,
			liferayAnalyticsFaroBackendURL1, liferayAnalyticsProjectId1,
			options);
	}

	@Test
	public void testDisconnectAnalyticsDataSource() throws Exception {
		Company company1 = _getCompany();

		String liferayAnalyticsFaroBackendSecuritySignature1 =
			RandomTestUtil.randomString();
		String liferayAnalyticsFaroBackendURL1 =
			"https://" + RandomTestUtil.randomString();
		String liferayAnalyticsProjectId1 = RandomTestUtil.randomString();

		_connect(
			company1, liferayAnalyticsFaroBackendSecuritySignature1,
			liferayAnalyticsFaroBackendURL1, liferayAnalyticsProjectId1);

		Company company2 = _getCompany();

		_connect(
			company2, RandomTestUtil.randomString(),
			"https://" + RandomTestUtil.randomString(),
			RandomTestUtil.randomString());

		_mockHttp(JSONFactoryUtil.createJSONObject());

		try (SafeCloseable safeCloseable =
				CompanyThreadLocal.setCompanyIdWithSafeCloseable(
					company2.getCompanyId())) {

			_analyticsCloudClient.disconnectAnalyticsDataSource(
				_getAnalyticsConfiguration(), company2);
		}

		_assertOptions(
			liferayAnalyticsFaroBackendSecuritySignature1,
			liferayAnalyticsFaroBackendURL1, liferayAnalyticsProjectId1,
			_getAnalyticsChannelsPageOptions(
				_getAnalyticsConfiguration(), company1));
	}

	private void _assertOptions(
		String liferayAnalyticsFaroBackendSecuritySignature,
		String liferayAnalyticsFaroBackendURL, String liferayAnalyticsProjectId,
		Http.Options options) {

		Map<String, String> headers = options.getHeaders();

		Assert.assertEquals(
			liferayAnalyticsFaroBackendSecuritySignature,
			headers.get("OSB-Asah-Faro-Backend-Security-Signature"));
		Assert.assertEquals(
			liferayAnalyticsProjectId, headers.get("OSB-Asah-Project-ID"));

		Assert.assertTrue(
			options.getLocation(),
			StringUtil.startsWith(
				options.getLocation(),
				liferayAnalyticsFaroBackendURL + "/api/1.0/channels"));
	}

	private void _connect(
			Company company,
			String liferayAnalyticsFaroBackendSecuritySignature,
			String liferayAnalyticsFaroBackendURL,
			String liferayAnalyticsProjectId)
		throws Exception {

		_mockHttp(
			JSONUtil.put(
				"liferayAnalyticsFaroBackendSecuritySignature",
				liferayAnalyticsFaroBackendSecuritySignature
			).put(
				"liferayAnalyticsFaroBackendURL", liferayAnalyticsFaroBackendURL
			).put(
				"liferayAnalyticsProjectId", liferayAnalyticsProjectId
			).toString());

		String connectionToken = JSONUtil.put(
			"token", RandomTestUtil.randomString()
		).put(
			"url", "https://" + RandomTestUtil.randomString()
		).toString();

		_analyticsCloudClient.connectAnalyticsDataSource(
			company, Base64.encode(connectionToken.getBytes()),
			Mockito.mock(User.class));
	}

	private Http.Options _getAnalyticsChannelsPageOptions(
			AnalyticsConfiguration analyticsConfiguration, Company company)
		throws Exception {

		_mockHttp(JSONUtil.put("page", JSONUtil.put("totalElements", 0)));

		try (SafeCloseable safeCloseable =
				CompanyThreadLocal.setCompanyIdWithSafeCloseable(
					company.getCompanyId())) {

			_analyticsCloudClient.getAnalyticsChannelsPage(
				analyticsConfiguration, null, 0, 20, null);
		}

		ArgumentCaptor<Http.Options> argumentCaptor = ArgumentCaptor.forClass(
			Http.Options.class);

		Mockito.verify(
			_http, Mockito.atLeastOnce()
		).URLtoString(
			argumentCaptor.capture()
		);

		return argumentCaptor.getValue();
	}

	private AnalyticsConfiguration _getAnalyticsConfiguration() {
		AnalyticsConfiguration analyticsConfiguration = Mockito.mock(
			AnalyticsConfiguration.class);

		Mockito.when(
			analyticsConfiguration.
				liferayAnalyticsFaroBackendSecuritySignature()
		).thenReturn(
			RandomTestUtil.randomString()
		);

		Mockito.when(
			analyticsConfiguration.liferayAnalyticsFaroBackendURL()
		).thenReturn(
			"https://" + RandomTestUtil.randomString()
		);

		Mockito.when(
			analyticsConfiguration.liferayAnalyticsProjectId()
		).thenReturn(
			RandomTestUtil.randomString()
		);

		return analyticsConfiguration;
	}

	private Company _getCompany() {
		Company company = Mockito.mock(Company.class);

		Mockito.when(
			company.getCompanyId()
		).thenReturn(
			RandomTestUtil.randomLong()
		);

		return company;
	}

	private Http _mockHttp(Object content) throws Exception {
		Mockito.reset(_http);

		Mockito.when(
			_http.URLtoString(Mockito.any(Http.Options.class))
		).thenAnswer(
			invocation -> {
				Http.Options options = invocation.getArgument(0);

				Http.Response response = options.getResponse();

				response.setResponseCode(HttpURLConnection.HTTP_OK);

				return String.valueOf(content);
			}
		);

		return _http;
	}

	private static String _analyticsCloudDomainAllowed;

	private AnalyticsCloudClient _analyticsCloudClient;
	private final Http _http = Mockito.mock(Http.class);
	private final OAuth2ApplicationLocalService _oAuth2ApplicationLocalService =
		Mockito.mock(OAuth2ApplicationLocalService.class);

}