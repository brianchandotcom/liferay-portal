/**
 * SPDX-FileCopyrightText: (c) 2027 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.object.internal.field.business.type;

import com.liferay.dynamic.data.mapping.model.DDMFormFieldOptions;
import com.liferay.dynamic.data.mapping.model.LocalizedValue;
import com.liferay.list.type.model.ListTypeEntry;
import com.liferay.list.type.model.ListTypeEntryWrapper;
import com.liferay.list.type.service.ListTypeEntryLocalServiceWrapper;
import com.liferay.object.field.render.ObjectFieldRenderingContext;
import com.liferay.object.model.ObjectField;
import com.liferay.object.model.ObjectFieldSetting;
import com.liferay.object.model.impl.ObjectFieldImpl;
import com.liferay.object.service.ObjectFieldSettingLocalServiceWrapper;
import com.liferay.portal.kernel.language.LanguageUtil;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.LocalizationUtil;
import com.liferay.portal.language.LanguageImpl;
import com.liferay.portal.test.rule.LiferayUnitTestRule;
import com.liferay.portal.util.LocalizationImpl;

import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

/**
 * @author Shuyang Zhou
 */
public class PicklistObjectFieldBusinessTypeTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() {
		LanguageUtil languageUtil = new LanguageUtil();

		languageUtil.setLanguage(new LanguageImpl());

		LocalizationUtil localizationUtil = new LocalizationUtil();

		localizationUtil.setLocalization(new LocalizationImpl());
	}

	@Test
	public void testGetProperties() throws Exception {
		PicklistObjectFieldBusinessType picklistObjectFieldBusinessType =
			new PicklistObjectFieldBusinessType();

		String key = RandomTestUtil.randomString();
		String name = RandomTestUtil.randomString();

		ListTypeEntry listTypeEntry = new ListTypeEntryWrapper(null) {

			@Override
			public String getDefaultLanguageId() {
				return LocaleUtil.toLanguageId(LocaleUtil.US);
			}

			@Override
			public String getKey() {
				return key;
			}

			@Override
			public Map<Locale, String> getNameMap() {
				return Collections.singletonMap(LocaleUtil.US, name);
			}

		};

		ReflectionTestUtil.setFieldValue(
			picklistObjectFieldBusinessType, "_listTypeEntryLocalService",
			new ListTypeEntryLocalServiceWrapper() {

				@Override
				public List<ListTypeEntry> getListTypeEntries(
					long listTypeDefinitionId) {

					return Collections.singletonList(listTypeEntry);
				}

			});

		ReflectionTestUtil.setFieldValue(
			picklistObjectFieldBusinessType, "objectFieldSettingLocalService",
			new ObjectFieldSettingLocalServiceWrapper() {

				@Override
				public List<ObjectFieldSetting>
					getObjectFieldObjectFieldSettings(ObjectField objectField) {

					return Collections.emptyList();
				}

			});

		ObjectField objectField = new ObjectFieldImpl();

		objectField.setObjectFieldSettings(Collections.emptyList());

		ObjectFieldRenderingContext objectFieldRenderingContext =
			new ObjectFieldRenderingContext();

		objectFieldRenderingContext.setLocale(LocaleUtil.BRAZIL);

		Map<String, Object> properties =
			picklistObjectFieldBusinessType.getProperties(
				objectField, objectFieldRenderingContext);

		DDMFormFieldOptions ddmFormFieldOptions =
			(DDMFormFieldOptions)properties.get("options");

		LocalizedValue localizedValue = ddmFormFieldOptions.getOptionLabels(
			key);

		Assert.assertEquals(name, localizedValue.getString(LocaleUtil.BRAZIL));
	}

}