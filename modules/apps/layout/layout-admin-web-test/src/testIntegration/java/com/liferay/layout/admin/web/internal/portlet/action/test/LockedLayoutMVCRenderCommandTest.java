/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.admin.web.internal.portlet.action.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCRenderCommand;
import com.liferay.portal.kernel.service.ServiceContextThreadLocal;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletRenderRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletRenderResponse;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.springframework.mock.web.MockHttpServletRequest;

/**
 * @author Víctor Galán
 */
@RunWith(Arquillian.class)
public class LockedLayoutMVCRenderCommandTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Test
	public void testRender() throws Exception {
		_testRender();
		_testRenderWithBackURLFromDifferentHost();
		_testRenderWithLayoutBackURL();
	}

	private String _getBackURL(String backURL, String layoutBackURL)
		throws Exception {

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		if (layoutBackURL != null) {
			mockHttpServletRequest.setParameter("p_l_back_url", layoutBackURL);
		}

		MockLiferayPortletRenderRequest mockLiferayPortletRenderRequest =
			new MockLiferayPortletRenderRequest(mockHttpServletRequest);

		if (backURL != null) {
			mockLiferayPortletRenderRequest.setParameter("backURL", backURL);
		}

		_mvcRenderCommand.render(
			mockLiferayPortletRenderRequest,
			new MockLiferayPortletRenderResponse());

		return ReflectionTestUtil.invoke(
			mockLiferayPortletRenderRequest.getAttribute(
				"com.liferay.layout.admin.web.internal.display.context." +
					"LockedLayoutDisplayContext"),
			"getBackURL", new Class<?>[0]);
	}

	private void _testRender() throws Exception {
		Assert.assertEquals("/web/guest", _getBackURL("/web/guest", null));
	}

	private void _testRenderWithBackURLFromDifferentHost() throws Exception {
		ServiceContextThreadLocal.pushServiceContext(
			ServiceContextTestUtil.getServiceContext());

		Assert.assertNull(_getBackURL("http://www.example.com", null));
		Assert.assertNull(_getBackURL(null, "http://www.example.com"));
	}

	private void _testRenderWithLayoutBackURL() throws Exception {
		Assert.assertEquals("/web/guest", _getBackURL(null, "/web/guest"));
	}

	@Inject(
		filter = "component.name=com.liferay.layout.admin.web.internal.portlet.action.LockedLayoutMVCRenderCommand"
	)
	private MVCRenderCommand _mvcRenderCommand;

}