/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.adyen;

import com.liferay.client.extension.util.spring.boot3.client.LiferayOAuth2AccessTokenManager;

import java.util.Map;

import org.apache.commons.logging.Log;

import org.json.JSONException;
import org.json.JSONObject;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.oauth2.jwt.Jwt;

/**
 * @author Stefano Motta
 */
public class BaseRestController
	extends com.liferay.client.extension.util.spring.boot3.BaseRestController {

	protected String getAuthorization() {
		return _liferayOAuth2AccessTokenManager.getAuthorization(
			"liferay-adyen-commerce-payment-integration-oahs");
	}

	@Override
	protected void log(Jwt jwt, Log log, String json) {
		if (!log.isInfoEnabled()) {
			return;
		}

		try {
			JSONObject jsonObject = new JSONObject(json);

			JSONObject commercePaymentEntryJSONObject =
				jsonObject.getJSONObject("commercePaymentEntry");

			log(
				jwt, log,
				Map.of(
					"commercePaymentEntryId",
					commercePaymentEntryJSONObject.optString(
						"commercePaymentEntryId")));
		}
		catch (JSONException jsonException) {
			log.error("Unable to parse JSON", jsonException);

			log(jwt, log);
		}
	}

	@Autowired
	private LiferayOAuth2AccessTokenManager _liferayOAuth2AccessTokenManager;

}