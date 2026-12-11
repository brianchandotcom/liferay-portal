/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.headless.admin.user.internal.util.v1_0;

import com.liferay.portal.kernel.model.Organization;
import com.liferay.portal.kernel.security.auth.CompanyThreadLocal;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.service.OrganizationLocalServiceUtil;
import com.liferay.portal.kernel.service.OrganizationServiceUtil;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.vulcan.dto.converter.DTOConverter;

/**
 * @author Stefano Motta
 */
public class OrganizationUtil {

	public static Organization getOrganization(
			DTOConverter<Organization, ?> dtoConverter, String organizationId)
		throws Exception {

		if (!Validator.isNumber(organizationId)) {
			return dtoConverter.getObject(organizationId);
		}

		Organization organization =
			OrganizationLocalServiceUtil.fetchOrganization(
				GetterUtil.getLong(organizationId));

		if ((organization != null) &&
			(organization.getCompanyId() ==
				CompanyThreadLocal.getCompanyId())) {

			return getOrganization(organization.getOrganizationId());
		}

		return dtoConverter.getObject(organizationId);
	}

	public static Organization getOrganization(long organizationId)
		throws Exception {

		if (_hasUserOrganization(organizationId)) {
			return OrganizationLocalServiceUtil.getOrganization(organizationId);
		}

		return OrganizationServiceUtil.getOrganization(organizationId);
	}

	private static boolean _hasUserOrganization(long organizationId) {
		PermissionChecker permissionChecker =
			PermissionThreadLocal.getPermissionChecker();

		if (permissionChecker == null) {
			return false;
		}

		return OrganizationLocalServiceUtil.hasUserOrganization(
			permissionChecker.getUserId(), organizationId);
	}

}