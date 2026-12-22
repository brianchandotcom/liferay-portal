/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.events.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.petra.function.UnsafeConsumer;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.configuration.test.util.CompanyConfigurationTemporarySwapper;
import com.liferay.portal.kernel.cookies.constants.CookiesConstants;
import com.liferay.portal.kernel.events.LifecycleAction;
import com.liferay.portal.kernel.events.LifecycleEvent;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.Base64;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.kernel.util.Http;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import jakarta.servlet.http.Cookie;

import java.util.ArrayList;
import java.util.List;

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
 * @author Gianmarco Brunialti Masera
 */
@RunWith(Arquillian.class)
public abstract class BaseCDNSignedInTestCase {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		_companyConfigurationTemporarySwapper =
			_createCompanyConfigurationTemporarySwapper(true);

		_group = GroupTestUtil.addGroup();

		_layout = LayoutTestUtil.addTypeContentPublishedLayout(
			_group, RandomTestUtil.randomString(),
			WorkflowConstants.STATUS_APPROVED);
	}

	@After
	public void tearDown() throws Exception {
		_companyConfigurationTemporarySwapper.close();
	}

	@Test
	@TestInfo("LPD-115501")
	public void testProcessLifecycleEventWhenCDNIsDisabled() throws Exception {
		_testProcessLifecycleEventWhenCDNIsDisabled();
	}

	@FeatureFlag(enable = false, value = "LPD-107638")
	@Test
	@TestInfo("LPD-115501")
	public void testProcessLifecycleEventWhenFeatureFlagIsDisabled()
		throws Exception {

		_testProcessLifecycleEventWhenFeatureFlagIsDisabled();
	}

	protected void assertCookie(Cookie cookie) {
		Assert.assertEquals("Lax", cookie.getAttribute("SameSite"));
		Assert.assertEquals(-1, cookie.getMaxAge());
		Assert.assertEquals("/", cookie.getPath());
		Assert.assertEquals("true", cookie.getValue());
		Assert.assertTrue(cookie.isHttpOnly());
	}

	protected abstract LifecycleAction getLifecycleAction();

	protected abstract boolean isSignedIn();

	protected void testGetSetCookieHeader(
			boolean signedIn, UnsafeConsumer<String, Exception> unsafeConsumer,
			String value)
		throws Exception {

		Http.Options options = new Http.Options();

		if (signedIn) {
			options.addHeader(
				"Authorization",
				"Basic " + Base64.encode("test@liferay.com:test".getBytes()));
		}

		if (value != null) {
			options.addHeader(
				"Cookie", CookiesConstants.NAME_SIGNED_IN + "=" + value);
		}

		options.setCookieSpec(Http.CookieSpec.IGNORE_COOKIES);
		options.setFollowRedirects(false);
		options.setLocation(
			StringBundler.concat(
				"http://localhost:", PortalUtil.getPortalServerPort(false),
				"/web", _group.getFriendlyURL(), _layout.getFriendlyURL()));

		List<String> setCookieHeaders = new ArrayList<>();

		options.setResponse(
			new Http.Response() {

				@Override
				public void addHeader(String name, String value) {
					super.addHeader(name, value);

					if (StringUtil.equalsIgnoreCase(name, "Set-Cookie")) {
						setCookieHeaders.add(value);
					}
				}

			});

		_http.URLtoString(options);

		String setCookieHeader = null;

		for (String header : setCookieHeaders) {
			if (!header.startsWith(CookiesConstants.NAME_SIGNED_IN + "=")) {
				continue;
			}

			setCookieHeader = header;
		}

		unsafeConsumer.accept(setCookieHeader);
	}

	protected void testProcessLifecycleEvent(
			LifecycleAction lifecycleAction, boolean signedIn,
			UnsafeConsumer<Cookie, Exception> unsafeConsumer, String value)
		throws Exception {

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setAttribute(
			WebKeys.COMPANY_ID, TestPropsValues.getCompanyId());

		if (signedIn) {
			mockHttpServletRequest.setAttribute(
				WebKeys.USER_ID, TestPropsValues.getUserId());
		}

		if (value != null) {
			mockHttpServletRequest.setCookies(
				new Cookie(CookiesConstants.NAME_SIGNED_IN, value));
		}

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		lifecycleAction.processLifecycleEvent(
			new LifecycleEvent(
				mockHttpServletRequest, mockHttpServletResponse));

		unsafeConsumer.accept(
			mockHttpServletResponse.getCookie(CookiesConstants.NAME_SIGNED_IN));
	}

	private void _assertNoCookie() throws Exception {
		testProcessLifecycleEvent(
			getLifecycleAction(), isSignedIn(), Assert::assertNull, "true");
		testProcessLifecycleEvent(
			getLifecycleAction(), isSignedIn(), Assert::assertNull, null);
	}

	private CompanyConfigurationTemporarySwapper
			_createCompanyConfigurationTemporarySwapper(boolean enabled)
		throws Exception {

		return new CompanyConfigurationTemporarySwapper(
			TestPropsValues.getCompanyId(),
			"com.liferay.cdn.configuration.CDNConfiguration",
			HashMapDictionaryBuilder.<String, Object>put(
				"enabled", enabled
			).put(
				"providerKey", "webhook"
			).build());
	}

	private void _testProcessLifecycleEventWhenCDNIsDisabled()
		throws Exception {

		try (CompanyConfigurationTemporarySwapper
				companyConfigurationTemporarySwapper =
					_createCompanyConfigurationTemporarySwapper(false)) {

			testGetSetCookieHeader(false, Assert::assertNull, "true");
			testGetSetCookieHeader(false, Assert::assertNull, null);

			_assertNoCookie();
		}
	}

	private void _testProcessLifecycleEventWhenFeatureFlagIsDisabled()
		throws Exception {

		testGetSetCookieHeader(false, Assert::assertNull, "true");
		testGetSetCookieHeader(false, Assert::assertNull, null);

		_assertNoCookie();
	}

	private CompanyConfigurationTemporarySwapper
		_companyConfigurationTemporarySwapper;

	@DeleteAfterTestRun
	private Group _group;

	@Inject
	private Http _http;

	private Layout _layout;

}