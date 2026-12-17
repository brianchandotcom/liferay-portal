/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.paypal;

import com.liferay.client.extension.util.spring.boot3.client.LiferayOAuth2AccessTokenManager;
import com.liferay.portal.kernel.util.ArrayUtil;

import java.io.InputStream;

import java.lang.reflect.Field;

import java.math.BigDecimal;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Properties;

import org.apache.commons.lang3.RandomStringUtils;
import org.apache.commons.lang3.StringUtils;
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
	public void testGetAuthorization() throws Exception {
		BaseRestController baseRestController = new BaseRestController();

		String authorization =
			"Bearer " + RandomStringUtils.randomAlphanumeric(8);
		List<String> externalReferenceCodes = new ArrayList<>();

		LiferayOAuth2AccessTokenManager liferayOAuth2AccessTokenManager =
			new LiferayOAuth2AccessTokenManager() {

				@Override
				public String getAuthorization(String externalReferenceCode) {
					externalReferenceCodes.add(externalReferenceCode);

					return authorization;
				}

			};

		Field field = BaseRestController.class.getDeclaredField(
			"_liferayOAuth2AccessTokenManager");

		field.setAccessible(true);

		field.set(baseRestController, liferayOAuth2AccessTokenManager);

		Assert.assertEquals(
			authorization, baseRestController.getAuthorization());

		Properties properties = new Properties();

		try (InputStream inputStream =
				BaseRestControllerTest.class.getResourceAsStream(
					"/application-default.properties")) {

			properties.load(inputStream);
		}

		String[] configuredExternalReferenceCodes = StringUtils.split(
			properties.getProperty(
				"liferay.oauth.application.external.reference.codes"),
			',');

		Assert.assertTrue(
			ArrayUtil.contains(
				configuredExternalReferenceCodes,
				externalReferenceCodes.get(0)));

		Assert.assertEquals(
			externalReferenceCodes.toString(), 1,
			externalReferenceCodes.size());
	}

	@Test
	public void testGetPayPalValue() {
		BaseRestController baseRestController = new BaseRestController();

		Assert.assertEquals(
			"12.00", baseRestController.getPayPalValue(new BigDecimal("12")));
		Assert.assertEquals(
			"12.50", baseRestController.getPayPalValue(new BigDecimal("12.5")));
		Assert.assertEquals(
			"12.52",
			baseRestController.getPayPalValue(new BigDecimal("12.515")));
	}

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

		String commercePaymentEntryId = RandomStringUtils.randomNumeric(5);
		Jwt jwt = Jwt.withTokenValue(
			RandomStringUtils.randomAlphanumeric(8)
		).header(
			"alg", "none"
		).subject(
			RandomStringUtils.randomNumeric(5)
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
					"userName", RandomStringUtils.randomAlphanumeric(8)
				)
			).put(
				"typeSettings",
				new JSONObject(
				).put(
					"apiKey", RandomStringUtils.randomAlphanumeric(8)
				)
			).toString());

		Assert.assertEquals(
			Collections.singletonList(
				Collections.singletonMap(
					"commercePaymentEntryId", commercePaymentEntryId)),
			logs);

		baseRestController.log(
			jwt, log, RandomStringUtils.randomAlphanumeric(8));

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