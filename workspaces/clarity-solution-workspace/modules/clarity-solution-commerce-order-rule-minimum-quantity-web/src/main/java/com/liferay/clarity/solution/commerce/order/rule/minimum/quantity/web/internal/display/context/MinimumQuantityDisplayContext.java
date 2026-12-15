/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.clarity.solution.commerce.order.rule.minimum.quantity.web.internal.display.context;

import com.liferay.clarity.solution.commerce.order.rule.minimum.quantity.web.internal.util.MinimumQuantityUtil;
import com.liferay.commerce.order.rule.model.COREntry;

import java.math.BigDecimal;

/**
 * @author Erica Gnajek
 */
public class MinimumQuantityDisplayContext {

	public MinimumQuantityDisplayContext(COREntry corEntry) {
		_corEntry = corEntry;
	}

	public String getMinimumQuantity() {
		BigDecimal minimumQuantity = MinimumQuantityUtil.getMinimumQuantity(
			_corEntry);

		return minimumQuantity.toPlainString();
	}

	private final COREntry _corEntry;

}