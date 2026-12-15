/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.clarity.solution.commerce.search.results.expando.internal;

import com.liferay.commerce.product.constants.CPPortletKeys;
import com.liferay.commerce.product.model.CPDefinition;
import com.liferay.commerce.product.service.CPDefinitionLocalService;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.template.TemplateContextContributor;
import com.liferay.portal.kernel.theme.PortletDisplay;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.WebKeys;

import jakarta.servlet.http.HttpServletRequest;

import java.util.Map;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Stephane Miranda
 */
@Component(
	property = "type=" + TemplateContextContributor.TYPE_GLOBAL,
	service = TemplateContextContributor.class
)
public class SearchResultsExpandoTemplateContextContributor
	implements TemplateContextContributor {

	@Override
	public void prepare(
		Map<String, Object> contextObjects,
		HttpServletRequest httpServletRequest) {

		ThemeDisplay themeDisplay =
			(ThemeDisplay)httpServletRequest.getAttribute(
				WebKeys.THEME_DISPLAY);

		if (themeDisplay == null) {
			return;
		}

		PortletDisplay portletDisplay = themeDisplay.getPortletDisplay();

		if (!CPPortletKeys.CP_SEARCH_RESULTS.equals(
				portletDisplay.getRootPortletId())) {

			return;
		}

		contextObjects.put(
			"expandoHelper", new ExpandoHelper(_cpDefinitionLocalService));
	}

	public static class ExpandoHelper {

		public ExpandoHelper(
			CPDefinitionLocalService cpDefinitionLocalService) {

			_cpDefinitionLocalService = cpDefinitionLocalService;
		}

		public Object getAttribute(long cpDefinitionId, String attributeName) {
			try {
				CPDefinition cpDefinition =
					_cpDefinitionLocalService.getCPDefinition(cpDefinitionId);

				return cpDefinition.getExpandoBridge(
				).getAttribute(
					attributeName
				);
			}
			catch (Exception exception) {
				if (_log.isDebugEnabled()) {
					_log.debug(exception);
				}

				return StringPool.BLANK;
			}
		}

		private final CPDefinitionLocalService _cpDefinitionLocalService;

	}

	private static final Log _log = LogFactoryUtil.getLog(
		SearchResultsExpandoTemplateContextContributor.class);

	@Reference
	private CPDefinitionLocalService _cpDefinitionLocalService;

}