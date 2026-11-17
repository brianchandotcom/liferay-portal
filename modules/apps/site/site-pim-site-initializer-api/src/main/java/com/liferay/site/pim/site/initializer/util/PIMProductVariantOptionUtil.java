/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.pim.site.initializer.util;

import com.liferay.list.type.service.ListTypeEntryLocalServiceUtil;
import com.liferay.object.constants.ObjectFieldConstants;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.service.ObjectFieldLocalServiceUtil;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.security.permission.resource.ModelResourcePermission;
import com.liferay.portal.kernel.security.permission.resource.ModelResourcePermissionRegistryUtil;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.MapUtil;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.site.pim.site.initializer.variant.PIMProductVariantOption;

import java.io.Serializable;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * @author Balazs Breier
 */
public class PIMProductVariantOptionUtil {

	public static List<PIMProductVariantOption> getPIMProductVariantOptions(
			ObjectEntry objectEntry)
		throws PortalException {

		ModelResourcePermission<ObjectEntry> modelResourcePermission =
			ModelResourcePermissionRegistryUtil.getModelResourcePermission(
				objectEntry.getModelClassName());

		modelResourcePermission.check(
			PermissionThreadLocal.getPermissionChecker(), objectEntry,
			ActionKeys.VIEW);

		Map<String, Serializable> values = objectEntry.getValues();

		return TransformUtil.transform(
			ListUtil.filter(
				ObjectFieldLocalServiceUtil.getObjectFields(
					objectEntry.getObjectDefinitionId()),
				objectField -> Objects.equals(
					objectField.getBusinessType(),
					ObjectFieldConstants.BUSINESS_TYPE_PICKLIST)),
			objectField -> new PIMProductVariantOption(
				ListUtil.filter(
					ListTypeEntryLocalServiceUtil.getListTypeEntries(
						objectField.getListTypeDefinitionId()),
					listTypeEntry ->
						listTypeEntry.getStatus() ==
							WorkflowConstants.STATUS_APPROVED),
				objectField, MapUtil.getString(values, objectField.getName())));
	}

}