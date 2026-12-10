/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.admin.web.internal.info.item.updater.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.fragment.entry.processor.constants.FragmentEntryProcessorConstants;
import com.liferay.fragment.model.FragmentEntryLink;
import com.liferay.fragment.service.FragmentEntryLinkLocalService;
import com.liferay.info.field.InfoField;
import com.liferay.info.field.InfoFieldValue;
import com.liferay.info.field.type.TextInfoFieldType;
import com.liferay.info.item.InfoItemFieldValues;
import com.liferay.info.item.updater.InfoItemFieldValuesUpdater;
import com.liferay.info.localized.InfoLocalizedValue;
import com.liferay.layout.test.util.ContentLayoutTestUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.segments.service.SegmentsExperienceLocalService;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Víctor Galán
 */
@RunWith(Arquillian.class)
public class LayoutInfoItemFieldValuesUpdaterTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Test
	public void testUpdateFromInfoItemFieldValues() throws Exception {
		Group group = GroupTestUtil.addGroup();

		Layout layout = LayoutTestUtil.addTypeContentLayout(group);

		FragmentEntryLink fragmentEntryLink1 = _addFragmentEntryLink(layout);

		FragmentEntryLink fragmentEntryLink2 = _addFragmentEntryLink(
			LayoutTestUtil.addTypeContentLayout(group));

		layout = _layoutLocalService.getLayout(layout.getPlid());

		_infoItemFieldValuesUpdater.updateFromInfoItemFieldValues(
			layout,
			InfoItemFieldValues.builder(
			).infoFieldValue(
				_getInfoFieldValue("name", RandomTestUtil.randomString())
			).infoFieldValue(
				_getInfoFieldValue(
					fragmentEntryLink1.getFragmentEntryLinkId() + ":heading",
					"translated")
			).infoFieldValue(
				_getInfoFieldValue(
					fragmentEntryLink2.getFragmentEntryLinkId() + ":heading",
					"translated")
			).build());

		Assert.assertEquals("translated", _getHeading(fragmentEntryLink1));
		Assert.assertEquals("original", _getHeading(fragmentEntryLink2));
	}

	private FragmentEntryLink _addFragmentEntryLink(Layout layout)
		throws Exception {

		return ContentLayoutTestUtil.addFragmentEntryLinkToLayout(
			JSONUtil.put(
				FragmentEntryProcessorConstants.
					KEY_EDITABLE_FRAGMENT_ENTRY_PROCESSOR,
				JSONUtil.put(
					"heading",
					JSONUtil.put(
						LocaleUtil.toLanguageId(LocaleUtil.US), "original"))
			).toString(),
			layout,
			_segmentsExperienceLocalService.fetchDefaultSegmentsExperienceId(
				layout.getPlid()));
	}

	private String _getHeading(FragmentEntryLink fragmentEntryLink)
		throws Exception {

		fragmentEntryLink = _fragmentEntryLinkLocalService.getFragmentEntryLink(
			fragmentEntryLink.getFragmentEntryLinkId());

		JSONObject editableValuesJSONObject = JSONFactoryUtil.createJSONObject(
			fragmentEntryLink.getEditableValues());

		JSONObject processorJSONObject = editableValuesJSONObject.getJSONObject(
			FragmentEntryProcessorConstants.
				KEY_EDITABLE_FRAGMENT_ENTRY_PROCESSOR);

		JSONObject headingJSONObject = processorJSONObject.getJSONObject(
			"heading");

		return headingJSONObject.getString(
			LocaleUtil.toLanguageId(LocaleUtil.US));
	}

	private InfoFieldValue<Object> _getInfoFieldValue(
		String name, String value) {

		return new InfoFieldValue<>(
			InfoField.builder(
			).infoFieldType(
				TextInfoFieldType.INSTANCE
			).namespace(
				Layout.class.getSimpleName()
			).name(
				name
			).build(),
			InfoLocalizedValue.builder(
			).value(
				LocaleUtil.US, value
			).build());
	}

	@Inject
	private FragmentEntryLinkLocalService _fragmentEntryLinkLocalService;

	@Inject(filter = "item.class.name=com.liferay.portal.kernel.model.Layout")
	private InfoItemFieldValuesUpdater<Layout> _infoItemFieldValuesUpdater;

	@Inject
	private LayoutLocalService _layoutLocalService;

	@Inject
	private SegmentsExperienceLocalService _segmentsExperienceLocalService;

}