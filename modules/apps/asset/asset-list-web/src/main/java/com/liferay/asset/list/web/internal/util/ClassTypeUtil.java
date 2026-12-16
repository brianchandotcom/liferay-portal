/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.asset.list.web.internal.util;

import com.liferay.dynamic.data.mapping.service.DDMStructureServiceUtil;
import com.liferay.portal.kernel.exception.PortalException;

import java.util.Objects;

/**
 * @author Brian Wulbern
 */
public class ClassTypeUtil {

	public static void checkViewPermission(String className, long classTypeId)
		throws PortalException {

		if (Objects.equals(
				className, "com.liferay.journal.model.JournalArticle")) {

			DDMStructureServiceUtil.getStructure(classTypeId);
		}
	}

}