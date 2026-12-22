/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.events.test;

import com.liferay.portal.configuration.test.util.CompanyConfigurationTemporarySwapper;
import com.liferay.portal.kernel.cookies.constants.CookiesConstants;
import com.liferay.portal.kernel.events.LifecycleAction;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.Inject;

import org.junit.Assert;
import org.junit.Test;

/**
 * @author Gianmarco Brunialti Masera
 */
@FeatureFlag("LPD-107638")
public class CDNSignedInServicePreActionTest extends BaseActionTestCase {

	@Override
	@Test
	@TestInfo("LPD-115501")
	public void testProcessLifecycleEvent() throws Exception {
		super.testProcessLifecycleEvent();

		_testProcessLifecycleEventWithHttpGuest();
		_testProcessLifecycleEventWithHttpSignedIn();
		_testProcessLifecycleEventWithSignedInUser();
	}

	@Override
	protected LifecycleAction getLifecycleAction() {
		return _lifecycleAction;
	}

	@Override
	protected boolean isSignedIn() {
		return true;
	}

	private void _testProcessLifecycleEventWithHttpGuest() throws Exception {
		testProcessLifecycleEvent(false, Assert::assertNull, null);
		testProcessLifecycleEvent(
			false,
			setCookieHeader -> {
				Assert.assertTrue(setCookieHeader.contains("Max-Age=0"));
				Assert.assertTrue(setCookieHeader.contains("Path=/"));
				Assert.assertTrue(
					setCookieHeader.contains(
						CookiesConstants.NAME_SIGNED_IN + "=;"));
			},
			"true");
	}

	private void _testProcessLifecycleEventWithHttpSignedIn() throws Exception {
		try (CompanyConfigurationTemporarySwapper
				companyConfigurationTemporarySwapper =
					new CompanyConfigurationTemporarySwapper(
						TestPropsValues.getCompanyId(),
						"com.liferay.portal.security.auto.login.basic.auth." +
							"header",
						HashMapDictionaryBuilder.<String, Object>put(
							"enabled", true
						).build())) {

			testProcessLifecycleEvent(true, Assert::assertNull, "true");
			testProcessLifecycleEvent(
				true,
				setCookieHeader -> {
					Assert.assertTrue(setCookieHeader.contains("HttpOnly"));
					Assert.assertTrue(
						setCookieHeader.contains(
							CookiesConstants.NAME_SIGNED_IN + "=true"));
					Assert.assertTrue(setCookieHeader.contains("SameSite=Lax"));
				},
				null);
		}
	}

	private void _testProcessLifecycleEventWithSignedInUser() throws Exception {
		testProcessLifecycleEvent(
			_lifecycleAction, true, Assert::assertNull, "true");
		testProcessLifecycleEvent(
			_lifecycleAction, true, this::assertCookie, null);
	}

	@Inject(
		filter = "component.name=com.liferay.cdn.internal.events.CDNSignedInServicePreAction"
	)
	private LifecycleAction _lifecycleAction;

}