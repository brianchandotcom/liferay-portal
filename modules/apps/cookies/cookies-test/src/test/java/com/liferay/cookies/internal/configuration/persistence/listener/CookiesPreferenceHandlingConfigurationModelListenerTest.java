/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cookies.internal.configuration.persistence.listener;

import com.liferay.cookies.configuration.CookiesPreferenceHandlingConfiguration;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.configuration.persistence.listener.ConfigurationModelListener;
import com.liferay.portal.configuration.persistence.listener.ConfigurationModelListenerException;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.HashMapDictionary;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.kernel.util.ResourceBundleUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.util.Dictionary;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.MockedStatic;
import org.mockito.Mockito;

/**
 * @author Christian Moura
 */
public class CookiesPreferenceHandlingConfigurationModelListenerTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	public void testOnBeforeSave() throws Exception {
		try (MockedStatic<ResourceBundleUtil> resourceBundleUtilMockedStatic =
				Mockito.mockStatic(ResourceBundleUtil.class)) {

			_assertInvalidFloatingIcon("Cookie");
			_assertInvalidFloatingIcon("cookie ");
			_assertInvalidFloatingIcon("null");
			_assertInvalidFloatingIcon(RandomTestUtil.randomString());
		}

		_assertValidFloatingIcon("control-panel");
		_assertValidFloatingIcon("cookie");
		_assertValidFloatingIcon("custom");
		_assertValidFloatingIcon("shield-check");
		_assertValidFloatingIcon("unlock");
		_assertValidFloatingIcon(StringPool.BLANK);

		Dictionary<String, Object> properties = new HashMapDictionary<>();

		_configurationModelListener.onBeforeSave(
			CookiesPreferenceHandlingConfiguration.class.getName(), properties);

		Assert.assertNull(properties.get("floatingIcon"));
	}

	private void _assertInvalidFloatingIcon(String floatingIcon) {
		ConfigurationModelListenerException
			configurationModelListenerException = Assert.assertThrows(
				ConfigurationModelListenerException.class,
				() -> _configurationModelListener.onBeforeSave(
					CookiesPreferenceHandlingConfiguration.class.getName(),
					_createProperties(floatingIcon)));

		Assert.assertEquals(
			CookiesPreferenceHandlingConfiguration.class,
			configurationModelListenerException.configurationClass);
	}

	private void _assertValidFloatingIcon(String floatingIcon)
		throws Exception {

		Dictionary<String, Object> properties = _createProperties(floatingIcon);

		_configurationModelListener.onBeforeSave(
			CookiesPreferenceHandlingConfiguration.class.getName(), properties);

		Assert.assertEquals(floatingIcon, properties.get("floatingIcon"));
	}

	private Dictionary<String, Object> _createProperties(String floatingIcon) {
		return HashMapDictionaryBuilder.<String, Object>put(
			"floatingIcon", floatingIcon
		).build();
	}

	private final ConfigurationModelListener _configurationModelListener =
		new CookiesPreferenceHandlingConfigurationModelListener();

}