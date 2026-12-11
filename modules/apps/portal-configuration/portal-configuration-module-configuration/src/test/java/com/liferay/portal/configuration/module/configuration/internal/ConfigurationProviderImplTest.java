/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.configuration.module.configuration.internal;

import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.language.LanguageUtil;
import com.liferay.portal.kernel.settings.BaseSettings;
import com.liferay.portal.kernel.settings.LocalizedValuesMap;
import com.liferay.portal.kernel.settings.Settings;
import com.liferay.portal.kernel.settings.SettingsLocator;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.Localization;
import com.liferay.portal.kernel.util.LocalizationUtil;
import com.liferay.portal.kernel.util.ProxyUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.util.Collections;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

/**
 * @author Shuyang Zhou
 */
public class ConfigurationProviderImplTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() {
		LanguageUtil languageUtil = new LanguageUtil();

		languageUtil.setLanguage(
			(Language)ProxyUtil.newProxyInstance(
				Language.class.getClassLoader(),
				new Class<?>[] {Language.class},
				(proxy, method, args) -> {
					String methodName = method.getName();

					if (methodName.equals("getAvailableLocales")) {
						_atomicInteger.incrementAndGet();

						return Collections.singleton(LocaleUtil.SPAIN);
					}

					throw new UnsupportedOperationException(methodName);
				}));

		LocalizationUtil localizationUtil = new LocalizationUtil();

		localizationUtil.setLocalization(
			(Localization)ProxyUtil.newProxyInstance(
				Localization.class.getClassLoader(),
				new Class<?>[] {Localization.class},
				(proxy, method, args) -> {
					String methodName = method.getName();

					if (methodName.equals("getLocalizedName")) {
						return args[0] + "_" + args[1];
					}

					throw new UnsupportedOperationException(methodName);
				}));
	}

	@Test
	public void testGetConfiguration() throws Exception {
		ConfigurationProviderImpl configurationProviderImpl =
			new ConfigurationProviderImpl();

		TestConfiguration testConfiguration =
			configurationProviderImpl.getConfiguration(
				TestConfiguration.class, _settingsLocator);

		Assert.assertEquals("keyValue", testConfiguration.key());

		Assert.assertEquals(0, _atomicInteger.get());

		LocalizedTestConfiguration localizedTestConfiguration =
			configurationProviderImpl.getConfiguration(
				LocalizedTestConfiguration.class, _settingsLocator);

		Assert.assertEquals("keyValue", localizedTestConfiguration.key());

		LocalizedValuesMap localizedValuesMap =
			localizedTestConfiguration.localizedKey();

		Assert.assertEquals(
			"localizedKeyValue", localizedValuesMap.getDefaultValue());
		Assert.assertEquals(
			"localizedKey_es_ESValue",
			localizedValuesMap.get(LocaleUtil.SPAIN));

		Assert.assertEquals(1, _atomicInteger.get());
	}

	private final AtomicInteger _atomicInteger = new AtomicInteger();

	private final SettingsLocator _settingsLocator = new SettingsLocator() {

		@Override
		public Settings getSettings() {
			return new BaseSettings() {

				@Override
				protected String doGetValue(String key) {
					return key + "Value";
				}

				@Override
				protected String[] doGetValues(String key) {
					return null;
				}

			};
		}

		@Override
		public String getSettingsId() {
			return RandomTestUtil.randomString();
		}

	};

	private interface LocalizedTestConfiguration {

		public String key();

		public LocalizedValuesMap localizedKey();

	}

	private interface TestConfiguration {

		public String key();

	}

}