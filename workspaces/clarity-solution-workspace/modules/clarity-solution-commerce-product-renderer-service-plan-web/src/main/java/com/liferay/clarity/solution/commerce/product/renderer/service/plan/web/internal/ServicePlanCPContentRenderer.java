/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.clarity.solution.commerce.product.renderer.service.plan.web.internal;

import com.liferay.commerce.product.catalog.CPCatalogEntry;
import com.liferay.commerce.product.content.render.CPContentRenderer;
import com.liferay.commerce.product.service.CPDefinitionLocalService;
import com.liferay.expando.kernel.service.ExpandoValueLocalService;
import com.liferay.frontend.taglib.servlet.taglib.util.JSPRenderer;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.util.ResourceBundleUtil;

import jakarta.servlet.ServletContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.util.Locale;
import java.util.ResourceBundle;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Stephane Miranda
 */
@Component(
	property = {
		"commerce.product.content.renderer.key=" + ServicePlanCPContentRenderer.KEY,
		"commerce.product.content.renderer.order=10",
		"commerce.product.content.renderer.type=service-plan"
	},
	service = CPContentRenderer.class
)
public class ServicePlanCPContentRenderer implements CPContentRenderer {

	public static final String KEY = "service-plan";

	@Override
	public String getKey() {
		return KEY;
	}

	@Override
	public String getLabel(Locale locale) {
		ResourceBundle resourceBundle = ResourceBundleUtil.getBundle(
			"content.Language", locale, getClass());

		return _language.get(resourceBundle, KEY);
	}

	@Override
	public void render(
			CPCatalogEntry cpCatalogEntry,
			HttpServletRequest httpServletRequest,
			HttpServletResponse httpServletResponse)
		throws Exception {

		_cpContentRenderer.render(
			cpCatalogEntry, httpServletRequest, httpServletResponse);

		httpServletRequest.setAttribute(
			ServicePlanWebKeys.CP_DEFINITION,
			_cpDefinitionLocalService.getCPDefinition(
				cpCatalogEntry.getCPDefinitionId()));

		httpServletRequest.setAttribute(
			"expandoValueLocalService", _expandoValueLocalService);

		_jspRenderer.renderJSP(
			_servletContext, httpServletRequest, httpServletResponse,
			"/service_plan/render/view.jsp");
	}

	@Reference(target = "(commerce.product.content.renderer.key=default)")
	private CPContentRenderer _cpContentRenderer;

	@Reference
	private CPDefinitionLocalService _cpDefinitionLocalService;

	@Reference
	private ExpandoValueLocalService _expandoValueLocalService;

	@Reference
	private JSPRenderer _jspRenderer;

	@Reference
	private Language _language;

	@Reference(
		target = "(osgi.web.symbolicname=com.liferay.clarity.solution.commerce.product.renderer.service.plan.web)"
	)
	private ServletContext _servletContext;

}