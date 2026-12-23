/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.headless.admin.fragment.internal.util;

import com.liferay.exportimport.kernel.lar.ExportImportThreadLocal;
import com.liferay.exportimport.kernel.lar.PortletDataContext;
import com.liferay.portal.kernel.util.Validator;

/**
 * @author Rubén Pulido
 */
public class MarketplaceUtil {

	public static boolean isMarketplaceContentIncluded(
		PortletDataContext portletDataContext) {

		if (ExportImportThreadLocal.isStagingInProcess() ||
			Validator.isNull(portletDataContext.getExportImportProcessId())) {

			return true;
		}

		return false;
	}

}