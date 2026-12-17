/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.commerce.payment.engine.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.commerce.constants.CommerceOrderConstants;
import com.liferay.commerce.constants.CommerceOrderPaymentConstants;
import com.liferay.commerce.constants.CommercePaymentMethodConstants;
import com.liferay.commerce.currency.model.CommerceCurrency;
import com.liferay.commerce.currency.test.util.CommerceCurrencyTestUtil;
import com.liferay.commerce.exception.CommercePaymentEngineException;
import com.liferay.commerce.model.CommerceOrder;
import com.liferay.commerce.payment.engine.CommerceSubscriptionEngine;
import com.liferay.commerce.payment.method.CommercePaymentMethod;
import com.liferay.commerce.payment.request.CommercePaymentRequest;
import com.liferay.commerce.payment.result.CommercePaymentResult;
import com.liferay.commerce.payment.service.CommercePaymentMethodGroupRelLocalService;
import com.liferay.commerce.payment.test.util.TestCommercePaymentMethod;
import com.liferay.commerce.product.model.CommerceChannel;
import com.liferay.commerce.service.CommerceOrderLocalService;
import com.liferay.commerce.test.util.CommerceTestUtil;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.test.AssertUtils;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import java.util.Collections;
import java.util.Locale;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.osgi.framework.Bundle;
import org.osgi.framework.BundleContext;
import org.osgi.framework.FrameworkUtil;
import org.osgi.framework.ServiceRegistration;

import org.springframework.mock.web.MockHttpServletRequest;

/**
 * @author Stefano Motta
 */
@RunWith(Arquillian.class)
public class CommerceSubscriptionEngineTest {

	@ClassRule
	@Rule
	public static final LiferayIntegrationTestRule liferayIntegrationTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		_user = UserTestUtil.addUser();

		Group group = GroupTestUtil.addGroup();

		_commerceCurrency = CommerceCurrencyTestUtil.addCommerceCurrency(
			group.getCompanyId());

		_commerceChannel = CommerceTestUtil.addCommerceChannel(
			group.getGroupId(), _commerceCurrency.getCode());

		CommerceTestUtil.addCommercePaymentMethodGroupRel(
			_user.getUserId(), _commerceChannel.getGroupId());

		_commercePaymentMethodKey = RandomTestUtil.randomString();

		_commercePaymentMethodGroupRelLocalService.
			addCommercePaymentMethodGroupRel(
				_user.getUserId(), _commerceChannel.getGroupId(),
				RandomTestUtil.randomLocaleStringMap(),
				RandomTestUtil.randomLocaleStringMap(), true, null,
				_commercePaymentMethodKey, RandomTestUtil.randomDouble(), null);

		Bundle bundle = FrameworkUtil.getBundle(
			CommerceSubscriptionEngineTest.class);

		BundleContext bundleContext = bundle.getBundleContext();

		_serviceRegistration = bundleContext.registerService(
			CommercePaymentMethod.class,
			new CommercePaymentMethod() {

				@Override
				public CommercePaymentResult completeRecurringPayment(
					CommercePaymentRequest commercePaymentRequest) {

					return new CommercePaymentResult(
						RandomTestUtil.randomString(),
						commercePaymentRequest.getCommerceOrderId(),
						CommerceOrderPaymentConstants.STATUS_COMPLETED, false,
						null, null, Collections.emptyList(), false);
				}

				@Override
				public String getDescription(Locale locale) {
					return null;
				}

				@Override
				public String getKey() {
					return _commercePaymentMethodKey;
				}

				@Override
				public String getName(Locale locale) {
					return null;
				}

				@Override
				public int getPaymentType() {
					return CommercePaymentMethodConstants.TYPE_OFFLINE;
				}

				@Override
				public String getServletPath() {
					return null;
				}

				@Override
				public boolean isCompleteRecurringEnabled() {
					return true;
				}

			},
			null);
	}

	@After
	public void tearDown() {
		_serviceRegistration.unregister();
	}

	@Test
	@TestInfo("LPD-122017")
	public void testCompleteRecurringPayment() throws Exception {
		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user)) {

			MockHttpServletRequest mockHttpServletRequest =
				new MockHttpServletRequest();

			mockHttpServletRequest.setAttribute("LOCALE", LocaleUtil.US);

			CommerceOrder commerceOrder = _addCommerceOrder(
				TestCommercePaymentMethod.KEY, StringPool.BLANK);

			long commerceOrderId1 = commerceOrder.getCommerceOrderId();

			AssertUtils.assertFailure(
				CommercePaymentEngineException.class,
				"Unable to complete recurring payment for commerce order " +
					commerceOrderId1,
				() -> _commerceSubscriptionEngine.completeRecurringPayment(
					commerceOrderId1, StringPool.BLANK,
					mockHttpServletRequest));

			_assertCommerceOrder(
				commerceOrderId1, CommerceOrderConstants.ORDER_STATUS_OPEN,
				CommerceOrderPaymentConstants.STATUS_PENDING, StringPool.BLANK);

			String transactionId1 = RandomTestUtil.randomString();

			commerceOrder = _addCommerceOrder(
				TestCommercePaymentMethod.KEY, transactionId1);

			long commerceOrderId2 = commerceOrder.getCommerceOrderId();

			AssertUtils.assertFailure(
				CommercePaymentEngineException.class,
				"Unable to complete recurring payment for commerce order " +
					commerceOrderId2,
				() -> _commerceSubscriptionEngine.completeRecurringPayment(
					commerceOrderId2, RandomTestUtil.randomString(),
					mockHttpServletRequest));

			_assertCommerceOrder(
				commerceOrderId2, CommerceOrderConstants.ORDER_STATUS_OPEN,
				CommerceOrderPaymentConstants.STATUS_PENDING, transactionId1);

			String transactionId2 = RandomTestUtil.randomString();

			commerceOrder = _addCommerceOrder(
				_commercePaymentMethodKey, transactionId2);

			long commerceOrderId3 = commerceOrder.getCommerceOrderId();

			AssertUtils.assertFailure(
				CommercePaymentEngineException.class,
				"Unable to complete recurring payment for commerce order " +
					commerceOrderId3,
				() -> _commerceSubscriptionEngine.completeRecurringPayment(
					commerceOrderId3, transactionId2, mockHttpServletRequest));

			_assertCommerceOrder(
				commerceOrderId3, CommerceOrderConstants.ORDER_STATUS_OPEN,
				CommerceOrderPaymentConstants.STATUS_PENDING, transactionId2);

			_commerceSubscriptionEngine.completeRecurringPayment(
				commerceOrderId2, transactionId1, mockHttpServletRequest);

			_assertCommerceOrder(
				commerceOrderId2, CommerceOrderConstants.ORDER_STATUS_PENDING,
				CommerceOrderPaymentConstants.STATUS_COMPLETED, transactionId1);
		}
	}

	private CommerceOrder _addCommerceOrder(
			String commercePaymentMethodKey, String transactionId)
		throws Exception {

		CommerceOrder commerceOrder = CommerceTestUtil.addB2CCommerceOrder(
			_user.getUserId(), _commerceChannel.getGroupId(),
			_commerceCurrency);

		commerceOrder.setCommercePaymentMethodKey(commercePaymentMethodKey);
		commerceOrder.setTransactionId(transactionId);

		return _commerceOrderLocalService.updateCommerceOrder(commerceOrder);
	}

	private void _assertCommerceOrder(
			long commerceOrderId, int orderStatus, int paymentStatus,
			String transactionId)
		throws Exception {

		CommerceOrder commerceOrder =
			_commerceOrderLocalService.getCommerceOrder(commerceOrderId);

		Assert.assertEquals(orderStatus, commerceOrder.getOrderStatus());
		Assert.assertEquals(paymentStatus, commerceOrder.getPaymentStatus());
		Assert.assertEquals(transactionId, commerceOrder.getTransactionId());
	}

	private CommerceChannel _commerceChannel;
	private CommerceCurrency _commerceCurrency;

	@Inject
	private CommerceOrderLocalService _commerceOrderLocalService;

	@Inject
	private CommercePaymentMethodGroupRelLocalService
		_commercePaymentMethodGroupRelLocalService;

	private String _commercePaymentMethodKey;

	@Inject
	private CommerceSubscriptionEngine _commerceSubscriptionEngine;

	private ServiceRegistration<CommercePaymentMethod> _serviceRegistration;
	private User _user;

}