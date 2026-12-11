/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osb.faro.engine.client.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

import com.liferay.portal.kernel.util.StringUtil;

/**
 * @author Leslie Wong
 */
public enum AccountLifecycleMetricSource {

	CUSTOM, SUGGESTED;

	@JsonCreator
	public static AccountLifecycleMetricSource fromString(String value) {
		return valueOf(StringUtil.toUpperCase(value));
	}

	@JsonValue
	public String getValue() {
		return StringUtil.toLowerCase(name());
	}

}