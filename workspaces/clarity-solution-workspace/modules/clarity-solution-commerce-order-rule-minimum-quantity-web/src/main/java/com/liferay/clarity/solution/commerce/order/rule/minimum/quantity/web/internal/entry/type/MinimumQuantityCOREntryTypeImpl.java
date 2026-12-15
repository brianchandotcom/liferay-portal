/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.clarity.solution.commerce.order.rule.minimum.quantity.web.internal.entry.type;

import com.liferay.clarity.solution.commerce.order.rule.minimum.quantity.web.internal.util.MinimumQuantityUtil;
import com.liferay.commerce.model.CommerceOrder;
import com.liferay.commerce.model.CommerceOrderItem;
import com.liferay.commerce.order.rule.entry.type.COREntryType;
import com.liferay.commerce.order.rule.entry.type.COREntryTypeItem;
import com.liferay.commerce.order.rule.model.COREntry;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.language.LanguageUtil;
import com.liferay.portal.kernel.util.ResourceBundleUtil;

import java.math.BigDecimal;

import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;

import org.osgi.service.component.annotations.Component;

/**
 * @author Erica Gnajek
 */
@Component(
	property = {
		"commerce.order.rule.entry.type.key=minimum-quantity-order-rule",
		"commerce.order.rule.entry.type.order:Integer=1"
	},
	service = COREntryType.class
)
public class MinimumQuantityCOREntryTypeImpl implements COREntryType {

	@Override
	public boolean evaluate(COREntry corEntry, CommerceOrder commerceOrder)
		throws PortalException {

		BigDecimal minimumQuantity = _getMinimumQuantity(corEntry);

		if (minimumQuantity.compareTo(_getOrderQuantity(commerceOrder)) <= 0) {
			return true;
		}

		return false;
	}

	@Override
	public boolean evaluate(
		COREntry corEntry, List<COREntryTypeItem> corEntryTypeItems) {

		throw new UnsupportedOperationException();
	}

	@Override
	public String getErrorMessage(
			COREntry corEntry, CommerceOrder commerceOrder, Locale locale)
		throws PortalException {

		BigDecimal minimumQuantity = _getMinimumQuantity(corEntry);

		BigDecimal delta = minimumQuantity.subtract(
			_getOrderQuantity(commerceOrder));

		String key =
			"add-x-more-items-to-reach-the-minimum-order-quantity-of-x";

		if (delta.compareTo(BigDecimal.ONE) <= 0) {
			key = "add-x-more-item-to-reach-the-minimum-order-quantity-of-x";
		}

		ResourceBundle resourceBundle = ResourceBundleUtil.getBundle(
			"content.Language", locale, getClass());

		return LanguageUtil.format(
			resourceBundle, key,
			new Object[] {
				delta.stripTrailingZeros(
				).toPlainString(),
				minimumQuantity.toPlainString()
			},
			false);
	}

	@Override
	public String getKey() {
		return "minimum-quantity-order-rule";
	}

	@Override
	public String getLabel(Locale locale) {
		ResourceBundle resourceBundle = ResourceBundleUtil.getBundle(
			"content.Language", locale, getClass());

		return LanguageUtil.get(resourceBundle, "minimum-order-quantity");
	}

	@Override
	public boolean isActive() {
		return true;
	}

	private BigDecimal _getMinimumQuantity(COREntry corEntry) {
		return MinimumQuantityUtil.getMinimumQuantity(corEntry);
	}

	private BigDecimal _getOrderQuantity(CommerceOrder commerceOrder) {
		BigDecimal orderQuantity = BigDecimal.ZERO;

		List<CommerceOrderItem> commerceOrderItems =
			commerceOrder.getCommerceOrderItems();

		for (CommerceOrderItem commerceOrderItem : commerceOrderItems) {
			orderQuantity = orderQuantity.add(commerceOrderItem.getQuantity());
		}

		return orderQuantity;
	}

}