/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.fragment.internal.portlet.action;

import com.liferay.depot.constants.DepotConstants;
import com.liferay.depot.model.DepotEntry;
import com.liferay.depot.service.DepotEntryLocalService;
import com.liferay.layout.content.page.editor.constants.ContentPageEditorPortletKeys;
import com.liferay.layout.page.template.constants.LayoutPageTemplateEntryTypeConstants;
import com.liferay.layout.page.template.model.LayoutPageTemplateEntry;
import com.liferay.layout.page.template.service.LayoutPageTemplateEntryLocalService;
import com.liferay.object.constants.ObjectDefinitionConstants;
import com.liferay.object.constants.ObjectDefinitionSettingConstants;
import com.liferay.object.constants.ObjectFieldConstants;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectDefinitionSetting;
import com.liferay.object.model.ObjectField;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.object.service.ObjectDefinitionSettingLocalService;
import com.liferay.object.service.ObjectFieldLocalService;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.portlet.JSONPortletResponseUtil;
import com.liferay.portal.kernel.portlet.bridges.mvc.BaseMVCResourceCommand;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCResourceCommand;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.kernel.workflow.WorkflowConstants;

import jakarta.portlet.ResourceRequest;
import jakarta.portlet.ResourceResponse;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Sandro Chinea
 */
@Component(
	property = {
		"jakarta.portlet.name=" + ContentPageEditorPortletKeys.CONTENT_PAGE_EDITOR_PORTLET,
		"mvc.command.name=/location_map_fragment/get_object_definitions"
	},
	service = MVCResourceCommand.class
)
public class GetLocationObjectDefinitionsMVCResourceCommand
	extends BaseMVCResourceCommand {

	@Override
	protected void doServeResource(
			ResourceRequest resourceRequest, ResourceResponse resourceResponse)
		throws Exception {

		ThemeDisplay themeDisplay = (ThemeDisplay)resourceRequest.getAttribute(
			WebKeys.THEME_DISPLAY);

		List<Long> depotEntryGroupIds = TransformUtil.transform(
			_depotEntryLocalService.getGroupConnectedDepotEntries(
				themeDisplay.getScopeGroupId(), DepotConstants.TYPE_ANY,
				QueryUtil.ALL_POS, QueryUtil.ALL_POS),
			DepotEntry::getGroupId);

		JSONArray objectDefinitionsJSONArray = JSONUtil.toJSONArray(
			_objectDefinitionLocalService.getObjectDefinitions(
				themeDisplay.getCompanyId(), true, false,
				WorkflowConstants.STATUS_APPROVED),
			objectDefinition -> {
				List<ObjectField> objectFields = _getLocationObjectFields(
					objectDefinition);

				if (objectFields.isEmpty() ||
					(Objects.equals(
						objectDefinition.getScope(),
						ObjectDefinitionConstants.SCOPE_DEPOT) &&
					 !_isAccepted(depotEntryGroupIds, objectDefinition))) {

					return null;
				}

				return _getObjectDefinitionJSONObject(
					themeDisplay.getLocale(), objectDefinition, objectFields);
			});

		JSONPortletResponseUtil.writeJSON(
			resourceRequest, resourceResponse,
			JSONUtil.put(
				"displayPageObjectDefinition",
				_getDisplayPageObjectDefinitionJSONObject(themeDisplay)
			).put(
				"objectDefinitions", objectDefinitionsJSONArray
			));
	}

	private JSONObject _getDisplayPageObjectDefinitionJSONObject(
			ThemeDisplay themeDisplay)
		throws Exception {

		Layout layout = themeDisplay.getLayout();

		if (layout == null) {
			return null;
		}

		LayoutPageTemplateEntry layoutPageTemplateEntry =
			_layoutPageTemplateEntryLocalService.
				fetchLayoutPageTemplateEntryByPlid(layout.getClassPK());

		if ((layoutPageTemplateEntry == null) ||
			(layoutPageTemplateEntry.getType() !=
				LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE)) {

			return null;
		}

		ObjectDefinition objectDefinition =
			_objectDefinitionLocalService.fetchObjectDefinitionByClassName(
				themeDisplay.getCompanyId(),
				layoutPageTemplateEntry.getClassName());

		if (objectDefinition == null) {
			return null;
		}

		return _getObjectDefinitionJSONObject(
			themeDisplay.getLocale(), objectDefinition,
			_getLocationObjectFields(objectDefinition));
	}

	private List<ObjectField> _getLocationObjectFields(
		ObjectDefinition objectDefinition) {

		return ListUtil.filter(
			_objectFieldLocalService.getObjectFields(
				objectDefinition.getObjectDefinitionId()),
			objectField -> objectField.compareBusinessType(
				ObjectFieldConstants.BUSINESS_TYPE_LOCATION));
	}

	private JSONObject _getObjectDefinitionJSONObject(
			Locale locale, ObjectDefinition objectDefinition,
			List<ObjectField> objectFields)
		throws Exception {

		return JSONUtil.put(
			"className", objectDefinition.getClassName()
		).put(
			"label", objectDefinition.getLabel(locale)
		).put(
			"objectFields",
			JSONUtil.toJSONArray(
				objectFields,
				objectField -> JSONUtil.put(
					"label", objectField.getLabel(locale)
				).put(
					"name", objectField.getName()
				))
		).put(
			"restContextPath", "/o" + objectDefinition.getRESTContextPath()
		).put(
			"scope", objectDefinition.getScope()
		).put(
			"titleObjectFieldName", _getTitleObjectFieldName(objectDefinition)
		);
	}

	private String _getTitleObjectFieldName(ObjectDefinition objectDefinition)
		throws Exception {

		if (Validator.isNull(objectDefinition.getTitleObjectFieldId())) {
			return "id";
		}

		ObjectField objectField = _objectFieldLocalService.getObjectField(
			objectDefinition.getTitleObjectFieldId());

		return objectField.getName();
	}

	private boolean _isAccepted(
		List<Long> depotEntryGroupIds, ObjectDefinition objectDefinition) {

		if (depotEntryGroupIds.isEmpty()) {
			return false;
		}

		ObjectDefinitionSetting objectDefinitionSetting =
			_objectDefinitionSettingLocalService.fetchObjectDefinitionSetting(
				objectDefinition.getObjectDefinitionId(),
				ObjectDefinitionSettingConstants.NAME_ACCEPT_ALL_GROUPS);

		if ((objectDefinitionSetting != null) &&
			GetterUtil.getBoolean(objectDefinitionSetting.getValue())) {

			return true;
		}

		objectDefinitionSetting =
			_objectDefinitionSettingLocalService.fetchObjectDefinitionSetting(
				objectDefinition.getObjectDefinitionId(),
				ObjectDefinitionSettingConstants.NAME_ACCEPTED_GROUP_IDS);

		if ((objectDefinitionSetting == null) ||
			Validator.isNull(objectDefinitionSetting.getValue())) {

			return true;
		}

		for (long groupId :
				StringUtil.split(objectDefinitionSetting.getValue(), 0L)) {

			if (depotEntryGroupIds.contains(groupId)) {
				return true;
			}
		}

		return false;
	}

	@Reference
	private DepotEntryLocalService _depotEntryLocalService;

	@Reference
	private LayoutPageTemplateEntryLocalService
		_layoutPageTemplateEntryLocalService;

	@Reference
	private ObjectDefinitionLocalService _objectDefinitionLocalService;

	@Reference
	private ObjectDefinitionSettingLocalService
		_objectDefinitionSettingLocalService;

	@Reference
	private ObjectFieldLocalService _objectFieldLocalService;

}