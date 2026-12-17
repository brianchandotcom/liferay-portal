/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.sample;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.apache.commons.logging.Log;

import org.json.JSONObject;

import org.junit.Assert;
import org.junit.Test;

import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

import org.springframework.security.oauth2.jwt.Jwt;

/**
 * @author Stefano Motta
 */
public class BaseRestControllerTest {

	@Test
	public void testLog() {
		List<Map<String, String>> logs = new ArrayList<>();

		BaseRestController baseRestController = new BaseRestController() {

			@Override
			protected void log(
				Jwt jwt, Log log, Map<String, String> parameters) {

				logs.add(parameters);
			}

		};

		String commercePaymentEntryId = String.valueOf(UUID.randomUUID());
		Jwt jwt = Jwt.withTokenValue(
			String.valueOf(UUID.randomUUID())
		).header(
			"alg", "none"
		).subject(
			String.valueOf(UUID.randomUUID())
		).build();

		Log log = Mockito.mock(Log.class);

		Mockito.when(
			log.isInfoEnabled()
		).thenReturn(
			true
		);

		baseRestController.log(
			jwt, log,
			new JSONObject(
			).put(
				"commercePaymentEntry",
				new JSONObject(
				).put(
					"commercePaymentEntryId", commercePaymentEntryId
				).put(
					"userName", String.valueOf(UUID.randomUUID())
				)
			).put(
				"typeSettings",
				new JSONObject(
				).put(
					"apiKey", String.valueOf(UUID.randomUUID())
				)
			).toString());

		Assert.assertEquals(
			Collections.singletonList(
				Collections.singletonMap(
					"commercePaymentEntryId", commercePaymentEntryId)),
			logs);

		baseRestController.log(jwt, log, String.valueOf(UUID.randomUUID()));

		ArgumentCaptor<Object> argumentCaptor = ArgumentCaptor.forClass(
			Object.class);

		Mockito.verify(
			log, Mockito.times(3)
		).info(
			argumentCaptor.capture()
		);

		Assert.assertEquals(
			List.of(
				"JWT Claims: " + jwt.getClaims(), "JWT ID: null",
				"JWT Subject: " + jwt.getSubject()),
			argumentCaptor.getAllValues());

		Assert.assertEquals(logs.toString(), 1, logs.size());
	}

}