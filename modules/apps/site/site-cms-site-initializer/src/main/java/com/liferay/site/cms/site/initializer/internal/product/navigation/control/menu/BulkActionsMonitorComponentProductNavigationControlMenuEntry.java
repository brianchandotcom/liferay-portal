/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.cms.site.initializer.internal.product.navigation.control.menu;

import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.product.navigation.control.menu.ProductNavigationControlMenuEntry;
import com.liferay.product.navigation.control.menu.constants.ProductNavigationControlMenuCategoryKeys;

import jakarta.servlet.http.HttpServletRequest;

import java.util.Map;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Mario Leandro
 */
@Component(
	property = {
		"product.navigation.control.menu.category.key=" + ProductNavigationControlMenuCategoryKeys.USER,
		"product.navigation.control.menu.entry.cms:Boolean=true",
		"product.navigation.control.menu.entry.order:Integer=580"
	},
	service = ProductNavigationControlMenuEntry.class
)
public class BulkActionsMonitorComponentProductNavigationControlMenuEntry
	extends BaseComponentProductNavigationControlMenuEntry {

	@Override
	public boolean isShow(HttpServletRequest httpServletRequest)
		throws PortalException {

		if (!super.isShow(httpServletRequest) ||
			(_fetchObjectDefinition(httpServletRequest) == null)) {

			return false;
		}

		return true;
	}

	@Override
	protected String getComponentName() {
		return "BulkActionsMonitor";
	}

	@Override
	protected String getLabelKey() {
		return "bulk-actions-monitor";
	}

	@Override
	protected Map<String, Object> getProps(
			HttpServletRequest httpServletRequest)
		throws Exception {

		return HashMapBuilder.<String, Object>put(
			"bulkActionTaskClassNameId",
			() -> {
				ObjectDefinition objectDefinition = _fetchObjectDefinition(
					httpServletRequest);

				return PortalUtil.getClassNameId(
					objectDefinition.getClassName());
			}
		).build();
	}

	private ObjectDefinition _fetchObjectDefinition(
		HttpServletRequest httpServletRequest) {

		return _objectDefinitionLocalService.fetchObjectDefinition(
			PortalUtil.getCompanyId(httpServletRequest), "CMSBulkActionTask");
	}

	@Reference
	private ObjectDefinitionLocalService _objectDefinitionLocalService;

}