/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.clarity.solution.commerce.order.rule.minimum.quantity.web.internal.entry.type;

import com.liferay.clarity.solution.commerce.order.rule.minimum.quantity.web.internal.display.context.MinimumQuantityDisplayContext;
import com.liferay.commerce.order.rule.entry.type.COREntryTypeJSPContributor;
import com.liferay.commerce.order.rule.model.COREntry;
import com.liferay.commerce.order.rule.service.COREntryLocalService;
import com.liferay.frontend.taglib.servlet.taglib.util.JSPRenderer;
import com.liferay.portal.kernel.util.WebKeys;

import jakarta.servlet.ServletContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Erica Gnajek
 */
@Component(
	property = "commerce.order.rule.entry.type.jsp.contributor.key=minimum-quantity-order-rule",
	service = COREntryTypeJSPContributor.class
)
public class MinimumQuantityCOREntryTypeJSPContributor
	implements COREntryTypeJSPContributor {

	@Override
	public void render(
			long corEntryId, HttpServletRequest httpServletRequest,
			HttpServletResponse httpServletResponse)
		throws Exception {

		COREntry corEntry = _corEntryLocalService.getCOREntry(corEntryId);

		MinimumQuantityDisplayContext minimumQuantityDisplayContext =
			new MinimumQuantityDisplayContext(corEntry);

		httpServletRequest.setAttribute(
			WebKeys.PORTLET_DISPLAY_CONTEXT, minimumQuantityDisplayContext);

		_jspRenderer.renderJSP(
			_servletContext, httpServletRequest, httpServletResponse,
			"/minimum_quantity.jsp");
	}

	@Reference
	private COREntryLocalService _corEntryLocalService;

	@Reference
	private JSPRenderer _jspRenderer;

	@Reference(
		target = "(osgi.web.symbolicname=com.liferay.clarity.solution.commerce.order.rule.minimum.quantity.web)"
	)
	private ServletContext _servletContext;

}