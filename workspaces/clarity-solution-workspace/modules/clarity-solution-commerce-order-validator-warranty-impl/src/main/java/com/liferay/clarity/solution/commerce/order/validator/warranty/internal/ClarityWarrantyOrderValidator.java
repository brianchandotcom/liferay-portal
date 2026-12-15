/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.clarity.solution.commerce.order.validator.warranty.internal;

import com.liferay.commerce.model.CommerceOrder;
import com.liferay.commerce.model.CommerceOrderItem;
import com.liferay.commerce.order.CommerceOrderValidator;
import com.liferay.commerce.order.CommerceOrderValidatorResult;
import com.liferay.commerce.product.model.CPInstance;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.language.LanguageUtil;
import com.liferay.portal.kernel.util.ResourceBundleUtil;

import java.math.BigDecimal;

import java.util.Locale;
import java.util.ResourceBundle;

import org.osgi.service.component.annotations.Component;

/**
 * @author Ricky Pan
 */
@Component(
	property = {
		"commerce.order.validator.key=clarityvisionsolutions-warranty-validator",
		"commerce.order.validator.priority:Integer=15"
	},
	service = CommerceOrderValidator.class
)
public class ClarityWarrantyOrderValidator implements CommerceOrderValidator {

	@Override
	public String getKey() {
		return "clarityvisionsolutions-warranty-validator";
	}

	@Override
	public CommerceOrderValidatorResult validate(
			Locale locale, CommerceOrder commerceOrder, CPInstance cpInstance,
			String json, BigDecimal quantity, boolean child)
		throws PortalException {

		if (cpInstance == null) {
			return new CommerceOrderValidatorResult(true);
		}

		return _validateIncompatibility(
			locale, commerceOrder, cpInstance.getSku());
	}

	@Override
	public CommerceOrderValidatorResult validate(
			Locale locale, CommerceOrderItem commerceOrderItem)
		throws PortalException {

		return _validateIncompatibility(
			locale, commerceOrderItem.getCommerceOrder(),
			commerceOrderItem.getSku());
	}

	private CommerceOrderValidatorResult _validateIncompatibility(
		Locale locale, CommerceOrder commerceOrder, String incomingSku) {

		if ((commerceOrder == null) || (incomingSku == null)) {
			return new CommerceOrderValidatorResult(true);
		}

		if (!_WARRANTY_1YR_SKU.equals(incomingSku) &&
			!_WARRANTY_LFT_SKU.equals(incomingSku)) {

			return new CommerceOrderValidatorResult(true);
		}

		String conflictingSku =
			_WARRANTY_1YR_SKU.equals(incomingSku) ? _WARRANTY_LFT_SKU :
				_WARRANTY_1YR_SKU;

		for (CommerceOrderItem item : commerceOrder.getCommerceOrderItems()) {
			if (conflictingSku.equals(item.getSku())) {
				ResourceBundle resourceBundle = ResourceBundleUtil.getBundle(
					"content.Language", locale, getClass());

				return new CommerceOrderValidatorResult(
					false,
					LanguageUtil.format(
						resourceBundle,
						"you-cannot-combine-x-and-x-in-the-same-order",
						new String[] {_WARRANTY_LFT_SKU, _WARRANTY_1YR_SKU}));
			}
		}

		return new CommerceOrderValidatorResult(true);
	}

	private static final String _WARRANTY_1YR_SKU = "WARRANTY-1YR";

	private static final String _WARRANTY_LFT_SKU = "WARRANTY-LFT";

}