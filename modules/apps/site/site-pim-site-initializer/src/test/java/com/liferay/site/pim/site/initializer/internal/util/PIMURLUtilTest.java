/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.pim.site.initializer.internal.util;

import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import jakarta.servlet.http.HttpServletRequest;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.Mockito;

/**
 * @author Balazs Breier
 */
public class PIMURLUtilTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	public void testGetBackURL() {
		PortalUtil portalUtil = new PortalUtil();

		Portal portal = Mockito.mock(Portal.class);

		Mockito.when(
			portal.escapeRedirect(_URL_SAFE)
		).thenReturn(
			_URL_SAFE
		);

		Mockito.when(
			portal.escapeRedirect(_URL_UNSAFE)
		).thenReturn(
			null
		);

		portalUtil.setPortal(portal);

		Assert.assertEquals(
			_URL_SAFE,
			PIMURLUtil.getBackURL(
				_URL_DEFAULT, _mockHttpServletRequest(_URL_SAFE)));
		Assert.assertEquals(
			_URL_DEFAULT,
			PIMURLUtil.getBackURL(
				_URL_DEFAULT, _mockHttpServletRequest(_URL_UNSAFE)));
	}

	private HttpServletRequest _mockHttpServletRequest(String backURL) {
		HttpServletRequest httpServletRequest = Mockito.mock(
			HttpServletRequest.class);

		Mockito.when(
			httpServletRequest.getParameter("backURL")
		).thenReturn(
			backURL
		);

		return httpServletRequest;
	}

	private static final String _URL_DEFAULT = RandomTestUtil.randomString();

	private static final String _URL_SAFE = RandomTestUtil.randomString();

	private static final String _URL_UNSAFE = RandomTestUtil.randomString();

}