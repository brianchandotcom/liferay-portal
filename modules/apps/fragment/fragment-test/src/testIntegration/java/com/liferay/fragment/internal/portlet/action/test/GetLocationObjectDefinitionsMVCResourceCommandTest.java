/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.fragment.internal.portlet.action.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.depot.constants.DepotConstants;
import com.liferay.depot.model.DepotEntry;
import com.liferay.depot.service.DepotEntryGroupRelLocalService;
import com.liferay.depot.service.DepotEntryLocalService;
import com.liferay.layout.page.template.model.LayoutPageTemplateEntry;
import com.liferay.layout.page.template.test.util.DisplayPageTemplateTestUtil;
import com.liferay.object.constants.ObjectDefinitionConstants;
import com.liferay.object.constants.ObjectDefinitionSettingConstants;
import com.liferay.object.constants.ObjectFolderConstants;
import com.liferay.object.definition.setting.builder.ObjectDefinitionSettingBuilder;
import com.liferay.object.field.builder.LocationObjectFieldBuilder;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectField;
import com.liferay.object.model.ObjectFolder;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.object.service.ObjectFolderLocalService;
import com.liferay.object.test.util.ObjectDefinitionTestUtil;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONFactory;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCResourceCommand;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.test.portlet.MockLiferayResourceRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayResourceResponse;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.portal.vulcan.util.LocalizedMapUtil;

import java.io.ByteArrayOutputStream;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Sandro Chinea
 */
@RunWith(Arquillian.class)
public class GetLocationObjectDefinitionsMVCResourceCommandTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();
	}

	@Test
	public void testServeResource() throws Exception {
		_objectDefinition = ObjectDefinitionTestUtil.publishObjectDefinition(
			Collections.singletonList(_getLocationObjectField()));

		_testServeResource();
		_testServeResourceWithDisplayPageTemplate();
	}

	private DepotEntry _addDepotEntry() throws Exception {
		return _depotEntryLocalService.addDepotEntry(
			LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
			null, DepotConstants.TYPE_ASSET_LIBRARY,
			ServiceContextTestUtil.getServiceContext());
	}

	private ObjectDefinition _addDepotObjectDefinition(DepotEntry depotEntry)
		throws Exception {

		ObjectFolder objectFolder =
			_objectFolderLocalService.getOrAddEmptyObjectFolder(
				ObjectFolderConstants.
					EXTERNAL_REFERENCE_CODE_CONTENT_STRUCTURES,
				TestPropsValues.getCompanyId(), TestPropsValues.getUserId());

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.addCustomObjectDefinition(
				null, TestPropsValues.getUserId(),
				objectFolder.getObjectFolderId(), null, null, true, false, true,
				false, true, false, false, false, false, null,
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
				ObjectDefinitionTestUtil.getRandomName(), null, null,
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
				true, ObjectDefinitionConstants.SCOPE_DEPOT,
				ObjectDefinitionConstants.STORAGE_TYPE_DEFAULT,
				Collections.singletonList(
					new ObjectDefinitionSettingBuilder(
					).name(
						ObjectDefinitionSettingConstants.NAME_ACCEPTED_GROUP_IDS
					).value(
						String.valueOf(depotEntry.getGroupId())
					).build()),
				Collections.singletonList(_getLocationObjectField()),
				Collections.emptyList(), new ServiceContext());

		return _objectDefinitionLocalService.publishCustomObjectDefinition(
			TestPropsValues.getUserId(),
			objectDefinition.getObjectDefinitionId());
	}

	private ObjectField _getLocationObjectField() {
		return new LocationObjectFieldBuilder(
		).labelMap(
			LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString())
		).name(
			"location"
		).build();
	}

	private Map<String, JSONObject> _getObjectDefinitionJSONObjects(
		JSONObject jsonObject) {

		Map<String, JSONObject> objectDefinitionJSONObjects = new HashMap<>();

		JSONArray jsonArray = jsonObject.getJSONArray("objectDefinitions");

		for (int i = 0; i < jsonArray.length(); i++) {
			JSONObject objectDefinitionJSONObject = jsonArray.getJSONObject(i);

			objectDefinitionJSONObjects.put(
				objectDefinitionJSONObject.getString("className"),
				objectDefinitionJSONObject);
		}

		return objectDefinitionJSONObjects;
	}

	private JSONObject _serveResource(Layout layout) throws Exception {
		MockLiferayResourceRequest mockLiferayResourceRequest =
			new MockLiferayResourceRequest();

		ThemeDisplay themeDisplay = new ThemeDisplay();

		themeDisplay.setCompany(
			_companyLocalService.getCompany(TestPropsValues.getCompanyId()));
		themeDisplay.setLayout(layout);
		themeDisplay.setLocale(LocaleUtil.getSiteDefault());
		themeDisplay.setScopeGroupId(_group.getGroupId());

		mockLiferayResourceRequest.setAttribute(
			WebKeys.THEME_DISPLAY, themeDisplay);

		MockLiferayResourceResponse mockLiferayResourceResponse =
			new MockLiferayResourceResponse();

		_mvcResourceCommand.serveResource(
			mockLiferayResourceRequest, mockLiferayResourceResponse);

		ByteArrayOutputStream byteArrayOutputStream =
			(ByteArrayOutputStream)
				mockLiferayResourceResponse.getPortletOutputStream();

		return _jsonFactory.createJSONObject(byteArrayOutputStream.toString());
	}

	private void _testServeResource() throws Exception {
		_textObjectDefinition =
			ObjectDefinitionTestUtil.publishObjectDefinition();

		_connectedDepotEntry = _addDepotEntry();

		_depotEntryGroupRelLocalService.addDepotEntryGroupRel(
			_connectedDepotEntry.getDepotEntryId(), _group.getGroupId());

		_depotEntry = _addDepotEntry();

		_connectedDepotObjectDefinition = _addDepotObjectDefinition(
			_connectedDepotEntry);
		_depotObjectDefinition = _addDepotObjectDefinition(_depotEntry);

		JSONObject jsonObject = _serveResource(null);

		Assert.assertNull(
			jsonObject.getJSONObject("displayPageObjectDefinition"));

		Map<String, JSONObject> objectDefinitionJSONObjects =
			_getObjectDefinitionJSONObjects(jsonObject);

		JSONObject objectDefinitionJSONObject = objectDefinitionJSONObjects.get(
			_objectDefinition.getClassName());

		Assert.assertEquals(
			"/o" + _objectDefinition.getRESTContextPath(),
			objectDefinitionJSONObject.getString("restContextPath"));

		JSONArray objectFieldsJSONArray =
			objectDefinitionJSONObject.getJSONArray("objectFields");

		JSONObject objectFieldJSONObject = objectFieldsJSONArray.getJSONObject(
			0);

		Assert.assertEquals(
			"location", objectFieldJSONObject.getString("name"));

		Assert.assertEquals(1, objectFieldsJSONArray.length());

		Assert.assertTrue(
			objectDefinitionJSONObjects.containsKey(
				_connectedDepotObjectDefinition.getClassName()));
		Assert.assertFalse(
			objectDefinitionJSONObjects.containsKey(
				_depotObjectDefinition.getClassName()));
		Assert.assertFalse(
			objectDefinitionJSONObjects.containsKey(
				_textObjectDefinition.getClassName()));
	}

	private void _testServeResourceWithDisplayPageTemplate() throws Exception {
		LayoutPageTemplateEntry layoutPageTemplateEntry =
			DisplayPageTemplateTestUtil.addDisplayPageTemplate(
				_group.getGroupId(),
				_portal.getClassNameId(_objectDefinition.getClassName()), null);

		Layout layout = _layoutLocalService.getLayout(
			layoutPageTemplateEntry.getPlid());

		JSONObject jsonObject = _serveResource(layout.fetchDraftLayout());

		JSONObject displayPageObjectDefinitionJSONObject =
			jsonObject.getJSONObject("displayPageObjectDefinition");

		Assert.assertEquals(
			_objectDefinition.getClassName(),
			displayPageObjectDefinitionJSONObject.getString("className"));
	}

	@Inject
	private CompanyLocalService _companyLocalService;

	@DeleteAfterTestRun
	private DepotEntry _connectedDepotEntry;

	@DeleteAfterTestRun
	private ObjectDefinition _connectedDepotObjectDefinition;

	@DeleteAfterTestRun
	private DepotEntry _depotEntry;

	@Inject
	private DepotEntryGroupRelLocalService _depotEntryGroupRelLocalService;

	@Inject
	private DepotEntryLocalService _depotEntryLocalService;

	@DeleteAfterTestRun
	private ObjectDefinition _depotObjectDefinition;

	@DeleteAfterTestRun
	private Group _group;

	@Inject
	private JSONFactory _jsonFactory;

	@Inject
	private LayoutLocalService _layoutLocalService;

	@Inject(
		filter = "mvc.command.name=/location_map_fragment/get_object_definitions"
	)
	private MVCResourceCommand _mvcResourceCommand;

	@DeleteAfterTestRun
	private ObjectDefinition _objectDefinition;

	@Inject
	private ObjectDefinitionLocalService _objectDefinitionLocalService;

	@Inject
	private ObjectFolderLocalService _objectFolderLocalService;

	@Inject
	private Portal _portal;

	@DeleteAfterTestRun
	private ObjectDefinition _textObjectDefinition;

}