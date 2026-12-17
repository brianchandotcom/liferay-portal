/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.commerce.order.rule.internal.entry.type.test;

import com.liferay.account.model.AccountEntry;
import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.commerce.account.test.util.CommerceAccountTestUtil;
import com.liferay.commerce.currency.model.CommerceCurrency;
import com.liferay.commerce.currency.service.CommerceCurrencyLocalService;
import com.liferay.commerce.currency.test.util.CommerceCurrencyTestUtil;
import com.liferay.commerce.currency.util.CommercePriceFormatter;
import com.liferay.commerce.model.CommerceOrder;
import com.liferay.commerce.order.rule.constants.COREntryConstants;
import com.liferay.commerce.order.rule.entry.type.COREntryType;
import com.liferay.commerce.order.rule.model.COREntry;
import com.liferay.commerce.order.rule.service.COREntryLocalService;
import com.liferay.commerce.test.util.CommerceTestUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.UnicodePropertiesBuilder;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import java.math.BigDecimal;

import java.util.Calendar;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Stefano Motta
 */
@RunWith(Arquillian.class)
public class MinimumAmountCOREntryTypeImplTest {

	@ClassRule
	@Rule
	public static AggregateTestRule aggregateTestRule = new AggregateTestRule(
		new LiferayIntegrationTestRule(),
		PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		Group group = GroupTestUtil.addGroup();

		User user = UserTestUtil.addUser();

		AccountEntry accountEntry =
			CommerceAccountTestUtil.getPersonAccountEntry(user.getUserId());

		_commerceCurrency =
			_commerceCurrencyLocalService.fetchPrimaryCommerceCurrency(
				group.getCompanyId());

		CommerceTestUtil.addCommerceChannel(
			group.getGroupId(), _commerceCurrency.getCode());

		_commerceOrder = CommerceTestUtil.addB2BCommerceOrder(
			group.getGroupId(), user.getUserId(),
			accountEntry.getAccountEntryId(),
			_commerceCurrency.getCommerceCurrencyId());

		_subtotalCOREntry = _addCOREntry(
			COREntryConstants.
				TYPE_MINIMUM_ORDER_AMOUNT_FIELD_APPLY_TO_ORDER_SUBTOTAL,
			_commerceCurrency.getCode(), group, user);
		_totalCOREntry = _addCOREntry(
			COREntryConstants.
				TYPE_MINIMUM_ORDER_AMOUNT_FIELD_APPLY_TO_ORDER_TOTAL,
			_commerceCurrency.getCode(), group, user);
	}

	@Test
	@TestInfo("LPD-121608")
	public void testEvaluate() throws Exception {
		_assertEvaluate(_commerceCurrency, false, BigDecimal.valueOf(50));
		_assertEvaluate(_commerceCurrency, true, BigDecimal.valueOf(150));

		CommerceCurrency commerceCurrency = _addCommerceCurrency(
			BigDecimal.valueOf(100));

		_assertEvaluate(commerceCurrency, false, BigDecimal.valueOf(5000));
		_assertEvaluate(commerceCurrency, true, BigDecimal.valueOf(15000));

		_commerceOrder.setSubtotal(BigDecimal.valueOf(5000));

		Assert.assertFalse(
			_corEntryType.evaluate(_subtotalCOREntry, _commerceOrder));

		_commerceOrder.setSubtotal(BigDecimal.valueOf(15000));

		Assert.assertTrue(
			_corEntryType.evaluate(_subtotalCOREntry, _commerceOrder));

		commerceCurrency = _addCommerceCurrency(BigDecimal.valueOf(0.5));

		_assertEvaluate(commerceCurrency, false, BigDecimal.valueOf(25));
		_assertEvaluate(commerceCurrency, true, BigDecimal.valueOf(75));
	}

	@Test
	@TestInfo("LPD-121608")
	public void testGetErrorMessage() throws Exception {
		CommerceCurrency commerceCurrency = _addCommerceCurrency(
			BigDecimal.valueOf(133.28));

		_commerceOrder.setCommerceCurrencyCode(commerceCurrency.getCode());

		_commerceOrder.setTotal(BigDecimal.valueOf(5000));

		String errorMessage = _corEntryType.getErrorMessage(
			_totalCOREntry, _commerceOrder, LocaleUtil.US);

		Assert.assertTrue(
			errorMessage.contains(
				_commercePriceFormatter.format(
					commerceCurrency, true, LocaleUtil.US,
					BigDecimal.valueOf(13328))));
		Assert.assertTrue(
			errorMessage.contains(
				_commercePriceFormatter.format(
					commerceCurrency, true, LocaleUtil.US,
					BigDecimal.valueOf(8328))));
	}

	private COREntry _addCOREntry(
			String applyTo, String commerceCurrencyCode, Group group, User user)
		throws Exception {

		Calendar calendar = Calendar.getInstance();

		return _corEntryLocalService.addCOREntry(
			RandomTestUtil.randomString(), user.getUserId(), true,
			RandomTestUtil.randomString(), calendar.get(Calendar.MONTH),
			calendar.get(Calendar.DAY_OF_MONTH), calendar.get(Calendar.YEAR),
			calendar.get(Calendar.HOUR_OF_DAY), calendar.get(Calendar.MINUTE),
			calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH),
			calendar.get(Calendar.YEAR), calendar.get(Calendar.HOUR_OF_DAY),
			calendar.get(Calendar.MINUTE), true, RandomTestUtil.randomString(),
			RandomTestUtil.randomInt(),
			COREntryConstants.TYPE_MINIMUM_ORDER_AMOUNT,
			UnicodePropertiesBuilder.put(
				COREntryConstants.TYPE_MINIMUM_ORDER_AMOUNT_FIELD_AMOUNT, "100"
			).put(
				COREntryConstants.TYPE_MINIMUM_ORDER_AMOUNT_FIELD_APPLY_TO,
				applyTo
			).put(
				COREntryConstants.TYPE_MINIMUM_ORDER_AMOUNT_FIELD_CURRENCY_CODE,
				commerceCurrencyCode
			).buildString(),
			ServiceContextTestUtil.getServiceContext(
				group.getCompanyId(), group.getGroupId(), user.getUserId()));
	}

	private CommerceCurrency _addCommerceCurrency(BigDecimal rate)
		throws Exception {

		CommerceCurrency commerceCurrency =
			CommerceCurrencyTestUtil.addCommerceCurrency(
				_commerceOrder.getCompanyId());

		commerceCurrency.setRate(rate);

		return _commerceCurrencyLocalService.updateCommerceCurrency(
			commerceCurrency);
	}

	private void _assertEvaluate(
			CommerceCurrency commerceCurrency, boolean expected,
			BigDecimal total)
		throws Exception {

		_commerceOrder.setCommerceCurrencyCode(commerceCurrency.getCode());
		_commerceOrder.setTotal(total);

		Assert.assertEquals(
			commerceCurrency.getCode() + " " + total, expected,
			_corEntryType.evaluate(_totalCOREntry, _commerceOrder));
	}

	private CommerceCurrency _commerceCurrency;

	@Inject
	private CommerceCurrencyLocalService _commerceCurrencyLocalService;

	private CommerceOrder _commerceOrder;

	@Inject
	private CommercePriceFormatter _commercePriceFormatter;

	@Inject
	private COREntryLocalService _corEntryLocalService;

	@Inject(
		filter = "commerce.order.rule.entry.type.key=" + COREntryConstants.TYPE_MINIMUM_ORDER_AMOUNT
	)
	private COREntryType _corEntryType;

	private COREntry _subtotalCOREntry;
	private COREntry _totalCOREntry;

}