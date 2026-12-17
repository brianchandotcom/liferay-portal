/**
 * SPDX-FileCopyrightText: (c) 2024 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.commerce.payment.method.paypal.internal.servlet.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.commerce.constants.CommerceOrderConstants;
import com.liferay.commerce.constants.CommerceOrderPaymentConstants;
import com.liferay.commerce.currency.model.CommerceCurrency;
import com.liferay.commerce.currency.test.util.CommerceCurrencyTestUtil;
import com.liferay.commerce.model.CommerceOrder;
import com.liferay.commerce.payment.service.CommercePaymentMethodGroupRelLocalService;
import com.liferay.commerce.product.model.CommerceChannel;
import com.liferay.commerce.service.CommerceOrderLocalService;
import com.liferay.commerce.test.util.CommerceTestUtil;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.security.auth.PrincipalThreadLocal;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.log.LogCapture;
import com.liferay.portal.test.log.LoggerTestUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.portal.util.PortalImpl;

import jakarta.servlet.Servlet;

import java.math.BigDecimal;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * @author Luca Pellizzon
 */
@RunWith(Arquillian.class)
public class CommercePaymentMethodPayPalServletTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Test
	public void testCrossOriginRedirect() throws Exception {
		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				PortalImpl.class.getName(), LoggerTestUtil.OFF)) {

			MockHttpServletRequest mockHttpServletRequest =
				new MockHttpServletRequest("GET", "/paypal-payment");

			String redirect = "https://www.google.com";

			mockHttpServletRequest.addParameter("redirect", redirect);

			User user = UserTestUtil.addUser();

			PermissionThreadLocal.setPermissionChecker(
				PermissionCheckerFactoryUtil.create(user));

			PrincipalThreadLocal.setName(user.getUserId());

			mockHttpServletRequest.setAttribute(WebKeys.USER, user);

			MockHttpServletResponse mockHttpServletResponse =
				new MockHttpServletResponse();

			_servlet.service(mockHttpServletRequest, mockHttpServletResponse);

			Assert.assertNotEquals(
				redirect, mockHttpServletResponse.getRedirectedUrl());
		}
	}

	@Test
	@TestInfo("LPD-122017")
	public void testDoGet() throws Exception {
		User user = UserTestUtil.addUser();

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user);
			LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				PortalImpl.class.getName(), LoggerTestUtil.OFF)) {

			Group group = GroupTestUtil.addGroup();

			CommerceCurrency commerceCurrency =
				CommerceCurrencyTestUtil.addCommerceCurrency(
					group.getCompanyId());

			CommerceChannel commerceChannel =
				CommerceTestUtil.addCommerceChannel(
					group.getGroupId(), commerceCurrency.getCode());

			_commercePaymentMethodGroupRelLocalService.
				addCommercePaymentMethodGroupRel(
					user.getUserId(), commerceChannel.getGroupId(),
					RandomTestUtil.randomLocaleStringMap(),
					RandomTestUtil.randomLocaleStringMap(), true, null,
					"paypal", RandomTestUtil.randomDouble(), null);

			CommerceOrder commerceOrder = CommerceTestUtil.addB2CCommerceOrder(
				user.getUserId(), commerceChannel.getGroupId(),
				commerceCurrency);

			commerceOrder.setCommercePaymentMethodKey("paypal");
			commerceOrder.setTotal(
				BigDecimal.valueOf(RandomTestUtil.randomInt(1, 1000)));

			commerceOrder = _commerceOrderLocalService.updateCommerceOrder(
				commerceOrder);

			_testDoGet(commerceOrder, RandomTestUtil.randomString(), user);
			_testDoGet(commerceOrder, StringPool.BLANK, user);
		}
	}

	private void _testDoGet(
			CommerceOrder commerceOrder, String token, User user)
		throws Exception {

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest("GET", "/paypal-payment");

		mockHttpServletRequest.addParameter(
			"groupId", String.valueOf(commerceOrder.getGroupId()));
		mockHttpServletRequest.addParameter("orderType", "normal");

		String redirect = "http://localhost/" + RandomTestUtil.randomString();

		mockHttpServletRequest.addParameter("redirect", redirect);

		mockHttpServletRequest.addParameter("token", token);
		mockHttpServletRequest.addParameter("uuid", commerceOrder.getUuid());
		mockHttpServletRequest.setAttribute(WebKeys.USER, user);

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		_servlet.service(mockHttpServletRequest, mockHttpServletResponse);

		Assert.assertNotEquals(
			redirect, mockHttpServletResponse.getRedirectedUrl());

		commerceOrder = _commerceOrderLocalService.getCommerceOrder(
			commerceOrder.getCommerceOrderId());

		Assert.assertEquals(
			CommerceOrderConstants.ORDER_STATUS_OPEN,
			commerceOrder.getOrderStatus());
		Assert.assertEquals(
			CommerceOrderPaymentConstants.STATUS_PENDING,
			commerceOrder.getPaymentStatus());
	}

	@Inject
	private CommerceOrderLocalService _commerceOrderLocalService;

	@Inject
	private CommercePaymentMethodGroupRelLocalService
		_commercePaymentMethodGroupRelLocalService;

	@Inject(
		filter = "osgi.http.whiteboard.servlet.name=com.liferay.commerce.payment.method.paypal.internal.servlet.CommercePaymentMethodPayPalServlet"
	)
	private Servlet _servlet;

}