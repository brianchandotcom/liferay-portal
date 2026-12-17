/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.commerce.discount.internal.rule.type.test;

import com.liferay.account.model.AccountEntry;
import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.commerce.account.test.util.CommerceAccountTestUtil;
import com.liferay.commerce.currency.model.CommerceCurrency;
import com.liferay.commerce.currency.service.CommerceCurrencyLocalService;
import com.liferay.commerce.currency.test.util.CommerceCurrencyTestUtil;
import com.liferay.commerce.discount.constants.CommerceDiscountConstants;
import com.liferay.commerce.discount.constants.CommerceDiscountRuleConstants;
import com.liferay.commerce.discount.model.CommerceDiscount;
import com.liferay.commerce.discount.model.CommerceDiscountRule;
import com.liferay.commerce.discount.rule.type.CommerceDiscountRuleType;
import com.liferay.commerce.discount.service.CommerceDiscountRuleLocalService;
import com.liferay.commerce.discount.test.util.CommerceDiscountTestUtil;
import com.liferay.commerce.inventory.model.CommerceInventoryWarehouse;
import com.liferay.commerce.model.CommerceOrder;
import com.liferay.commerce.price.list.model.CommercePriceList;
import com.liferay.commerce.price.list.service.CommercePriceListLocalService;
import com.liferay.commerce.price.list.test.util.CommercePriceEntryTestUtil;
import com.liferay.commerce.product.model.CPDefinition;
import com.liferay.commerce.product.model.CPInstance;
import com.liferay.commerce.product.model.CommerceCatalog;
import com.liferay.commerce.product.model.CommerceChannel;
import com.liferay.commerce.product.service.CommerceCatalogLocalService;
import com.liferay.commerce.product.test.util.CPTestUtil;
import com.liferay.commerce.service.CommerceOrderLocalService;
import com.liferay.commerce.test.util.CommerceInventoryTestUtil;
import com.liferay.commerce.test.util.CommerceTestUtil;
import com.liferay.commerce.test.util.context.TestCommerceContext;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import java.math.BigDecimal;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Stefano Motta
 */
@RunWith(Arquillian.class)
public class CartTotalCommerceDiscountRuleTypeImplTest {

	@ClassRule
	@Rule
	public static AggregateTestRule aggregateTestRule = new AggregateTestRule(
		new LiferayIntegrationTestRule(),
		PermissionCheckerMethodTestRule.INSTANCE);

	@Test
	@TestInfo("LPD-121404")
	public void testEvaluate() throws Exception {
		Group group = GroupTestUtil.addGroup();

		User user = UserTestUtil.addUser();

		AccountEntry accountEntry =
			CommerceAccountTestUtil.getPersonAccountEntry(user.getUserId());

		CommerceCurrency commerceCurrency1 =
			_commerceCurrencyLocalService.fetchPrimaryCommerceCurrency(
				group.getCompanyId());

		CommerceChannel commerceChannel = CommerceTestUtil.addCommerceChannel(
			group.getGroupId(), commerceCurrency1.getCode());

		CommerceCatalog commerceCatalog =
			_commerceCatalogLocalService.addCommerceCatalog(
				null, RandomTestUtil.randomString(),
				commerceCurrency1.getCode(), LocaleUtil.US.getDisplayLanguage(),
				ServiceContextTestUtil.getServiceContext(group.getGroupId()));

		CommerceDiscount commerceDiscount =
			CommerceDiscountTestUtil.addFixedCommerceDiscount(
				group.getGroupId(), RandomTestUtil.randomDouble(),
				CommerceDiscountConstants.TARGET_SUBTOTAL);

		CommerceDiscountRule commerceDiscountRule =
			_commerceDiscountRuleLocalService.addCommerceDiscountRule(
				commerceDiscount.getCommerceDiscountId(),
				CommerceDiscountRuleConstants.TYPE_CART_TOTAL, "100",
				ServiceContextTestUtil.getServiceContext(group.getGroupId()));

		CPInstance cpInstance = CPTestUtil.addCPInstanceFromCatalog(
			commerceCatalog.getGroupId());

		CPDefinition cpDefinition = cpInstance.getCPDefinition();

		CommercePriceList commercePriceList =
			_commercePriceListLocalService.fetchCatalogBaseCommercePriceList(
				commerceCatalog.getGroupId());

		CommercePriceEntryTestUtil.addCommercePriceEntry(
			StringPool.BLANK, cpDefinition.getCProductId(),
			cpInstance.getCPInstanceUuid(),
			commercePriceList.getCommercePriceListId(), BigDecimal.valueOf(50));

		CommerceInventoryWarehouse commerceInventoryWarehouse =
			CommerceInventoryTestUtil.addCommerceInventoryWarehouse(
				ServiceContextTestUtil.getServiceContext(group.getGroupId()));

		CommerceTestUtil.addWarehouseCommerceChannelRel(
			commerceInventoryWarehouse.getCommerceInventoryWarehouseId(),
			commerceChannel.getCommerceChannelId());

		CommerceInventoryTestUtil.addCommerceInventoryWarehouseItem(
			user.getUserId(), commerceInventoryWarehouse, BigDecimal.TEN,
			cpInstance.getSku(), StringPool.BLANK);

		_assertEvaluate(
			accountEntry, commerceChannel, commerceCurrency1,
			commerceDiscountRule, cpInstance, false, group, 1, user);
		_assertEvaluate(
			accountEntry, commerceChannel, commerceCurrency1,
			commerceDiscountRule, cpInstance, true, group, 3, user);

		CommerceCurrency commerceCurrency2 = _addCommerceCurrency(
			group.getCompanyId(), BigDecimal.valueOf(0.5));

		_assertEvaluate(
			accountEntry, commerceChannel, commerceCurrency2,
			commerceDiscountRule, cpInstance, false, group, 1, user);
		_assertEvaluate(
			accountEntry, commerceChannel, commerceCurrency2,
			commerceDiscountRule, cpInstance, true, group, 3, user);

		CommerceCurrency commerceCurrency3 = _addCommerceCurrency(
			group.getCompanyId(), BigDecimal.valueOf(100));

		_assertEvaluate(
			accountEntry, commerceChannel, commerceCurrency3,
			commerceDiscountRule, cpInstance, false, group, 1, user);
		_assertEvaluate(
			accountEntry, commerceChannel, commerceCurrency3,
			commerceDiscountRule, cpInstance, true, group, 3, user);
	}

	private CommerceCurrency _addCommerceCurrency(
			long companyId, BigDecimal rate)
		throws Exception {

		CommerceCurrency commerceCurrency =
			CommerceCurrencyTestUtil.addCommerceCurrency(companyId);

		commerceCurrency.setRate(rate);

		return _commerceCurrencyLocalService.updateCommerceCurrency(
			commerceCurrency);
	}

	private void _assertEvaluate(
			AccountEntry accountEntry, CommerceChannel commerceChannel,
			CommerceCurrency commerceCurrency,
			CommerceDiscountRule commerceDiscountRule, CPInstance cpInstance,
			boolean expected, Group group, int quantity, User user)
		throws Exception {

		CommerceOrder commerceOrder = CommerceTestUtil.addB2BCommerceOrder(
			group.getGroupId(), user.getUserId(),
			accountEntry.getAccountEntryId(),
			commerceCurrency.getCommerceCurrencyId());

		CommerceTestUtil.addCommerceOrderItem(
			commerceOrder.getCommerceOrderId(), cpInstance.getCPInstanceId(),
			BigDecimal.valueOf(quantity),
			new TestCommerceContext(
				accountEntry, commerceCurrency, commerceChannel, user, group,
				commerceOrder));

		commerceOrder = _commerceOrderLocalService.getCommerceOrder(
			commerceOrder.getCommerceOrderId());

		Assert.assertEquals(
			commerceCurrency.getCode() + " x" + quantity, expected,
			_commerceDiscountRuleType.evaluate(
				commerceDiscountRule,
				new TestCommerceContext(
					accountEntry, commerceCurrency, commerceChannel, user,
					group, commerceOrder)));
	}

	@Inject
	private CommerceCatalogLocalService _commerceCatalogLocalService;

	@Inject
	private CommerceCurrencyLocalService _commerceCurrencyLocalService;

	@Inject
	private CommerceDiscountRuleLocalService _commerceDiscountRuleLocalService;

	@Inject(
		filter = "commerce.discount.rule.type.key=" + CommerceDiscountRuleConstants.TYPE_CART_TOTAL
	)
	private CommerceDiscountRuleType _commerceDiscountRuleType;

	@Inject
	private CommerceOrderLocalService _commerceOrderLocalService;

	@Inject
	private CommercePriceListLocalService _commercePriceListLocalService;

}