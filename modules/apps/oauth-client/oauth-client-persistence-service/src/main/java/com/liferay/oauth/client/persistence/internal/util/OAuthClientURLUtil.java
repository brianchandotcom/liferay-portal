/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.oauth.client.persistence.internal.util;

import com.liferay.portal.kernel.util.Http;

import java.util.Set;

/**
 * @author Shuyang Zhou
 */
public class OAuthClientURLUtil {

	public static boolean isHTTPSOrLoopbackHTTP(String scheme, String host) {
		if (Http.HTTPS.equalsIgnoreCase(scheme) ||
			(Http.HTTP.equalsIgnoreCase(scheme) &&
			 _loopbackHosts.contains(host))) {

			return true;
		}

		return false;
	}

	private static final Set<String> _loopbackHosts = Set.of(
		"127.0.0.1", "[::1]", "localhost");

}