/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.provider;

/**
 * @author Lourdes Fernández Besada
 */
public class CDNPurgeResponse {

	public CDNPurgeResponse(long retryAfterMillis, int statusCode) {
		_retryAfterMillis = retryAfterMillis;
		_statusCode = statusCode;
	}

	public long getRetryAfterMillis() {
		return _retryAfterMillis;
	}

	public int getStatusCode() {
		return _statusCode;
	}

	private final long _retryAfterMillis;
	private final int _statusCode;

}