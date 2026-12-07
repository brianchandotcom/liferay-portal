/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.security.audit.context;

import java.util.Collections;
import java.util.Map;

/**
 * @author Álvaro Saugar
 */
public interface AuditMessageContext {

	public default Map<String, AuditMessageFieldDataType>
		getAdditionalInfoAuditMessageFieldDataTypes() {

		return Collections.emptyMap();
	}

}