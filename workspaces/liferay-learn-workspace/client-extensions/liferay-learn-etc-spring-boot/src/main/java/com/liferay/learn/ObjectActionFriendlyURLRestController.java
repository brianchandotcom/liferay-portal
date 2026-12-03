/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.learn;

import com.liferay.client.extension.util.spring.boot3.BaseRestController;
import com.liferay.client.extension.util.spring.boot3.client.LiferayOAuth2AccessTokenManager;
import com.liferay.petra.string.CharPool;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.TreeMapBuilder;
import com.liferay.portal.kernel.util.Validator;

import java.util.Map;
import java.util.Objects;

import org.json.JSONArray;
import org.json.JSONObject;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

/**
 * @author Caleb Hall
 * @author Francesco Acciaro
 */
@RequestMapping("/object/action/friendly/url")
@RestController
public class ObjectActionFriendlyURLRestController extends BaseRestController {

	@PostMapping
	public ResponseEntity<String> post(
		@AuthenticationPrincipal Jwt jwt, @RequestBody String json) {

		JSONObject jsonObject = new JSONObject(json);

		String objectDefinitionName = _getObjectDefinitionName(jsonObject);

		ObjectInfo objectInfo = _objectInfoMap.get(objectDefinitionName);

		if (Objects.equals(
				jsonObject.getString("objectActionTriggerKey"),
				"onAfterUpdate") &&
			!_isChanged(jsonObject, objectInfo)) {

			return new ResponseEntity<>(json, HttpStatus.OK);
		}

		JSONObject objectEntryJSONObject = _getObjectEntryJSONObject(
			jsonObject.getLong("classPK"), objectInfo.getRESTPath());

		_updateFriendlyURLPath(
			objectEntryJSONObject, objectDefinitionName,
			_getParentFriendlyURLPath(objectEntryJSONObject, objectInfo));

		return new ResponseEntity<>(json, HttpStatus.OK);
	}

	private String _getAuthorization() {
		return _liferayOAuth2AccessTokenManager.getAuthorization(
			"liferay-learn-etc-spring-boot-oahs");
	}

	private String _getFriendlyURLPath(
		JSONObject objectEntryJSONObject, String parentFriendlyURLPath) {

		String urlTitle = StringUtil.replace(
			objectEntryJSONObject.optString("title"), CharPool.SLASH,
			CharPool.DASH);

		if (Validator.isNull(urlTitle)) {
			urlTitle = objectEntryJSONObject.getString("externalReferenceCode");
		}

		if (Validator.isNull(parentFriendlyURLPath)) {
			return urlTitle;
		}

		return parentFriendlyURLPath + StringPool.SLASH + urlTitle;
	}

	private String _getObjectDefinitionName(JSONObject jsonObject) {
		for (String objectDefinitionName : _objectInfoMap.keySet()) {
			if (jsonObject.has("objectEntryDTO" + objectDefinitionName)) {
				return objectDefinitionName;
			}
		}

		return null;
	}

	private JSONObject _getObjectEntryJSONObject(
		long objectEntryId, String restPath) {

		return new JSONObject(
			get(
				_getAuthorization(),
				UriComponentsBuilder.fromPath(
					restPath + StringPool.SLASH + objectEntryId
				).build(
				).toUri()));
	}

	private String _getParentFriendlyURLPath(
		JSONObject objectEntryJSONObject, ObjectInfo objectInfo) {

		long parentObjectEntryId = objectEntryJSONObject.optLong(
			objectInfo.getParentObjectRelationshipFieldName());

		if (parentObjectEntryId == 0) {
			return StringPool.BLANK;
		}

		ObjectInfo parentObjectInfo = _objectInfoMap.get(
			objectInfo.getParentObjectDefinitionName());

		JSONObject parentObjectEntryJSONObject = _getObjectEntryJSONObject(
			parentObjectEntryId, parentObjectInfo.getRESTPath());

		return parentObjectEntryJSONObject.getString("friendlyUrlPath");
	}

	private boolean _isChanged(JSONObject jsonObject, ObjectInfo objectInfo) {
		JSONObject originalObjectEntryJSONObject = jsonObject.getJSONObject(
			"originalObjectEntry");

		JSONObject originalValuesJSONObject =
			originalObjectEntryJSONObject.getJSONObject("values");

		JSONObject objectEntryJSONObject = jsonObject.getJSONObject(
			"objectEntry");

		JSONObject valuesJSONObject = objectEntryJSONObject.getJSONObject(
			"values");

		if (!Objects.equals(
				originalValuesJSONObject.optString("title"),
				valuesJSONObject.optString("title"))) {

			return true;
		}

		String parentObjectRelationshipFieldName =
			objectInfo.getParentObjectRelationshipFieldName();

		long originalParentObjectEntryId = originalValuesJSONObject.optLong(
			parentObjectRelationshipFieldName);
		long parentObjectEntryId = valuesJSONObject.optLong(
			parentObjectRelationshipFieldName);

		if (originalParentObjectEntryId != parentObjectEntryId) {
			return true;
		}

		return false;
	}

	private void _updateFriendlyURLPath(
		JSONObject objectEntryJSONObject, String objectDefinitionName,
		String parentFriendlyURLPath) {

		ObjectInfo objectInfo = _objectInfoMap.get(objectDefinitionName);

		String friendlyURLPath = new JSONObject(
			patch(
				_getAuthorization(),
				new JSONObject(
				).put(
					"friendlyUrlPath_i18n",
					new JSONObject(
					).put(
						objectEntryJSONObject.getString("defaultLanguageId"),
						_getFriendlyURLPath(
							objectEntryJSONObject, parentFriendlyURLPath)
					)
				).put(
					"status", objectEntryJSONObject.getJSONObject("status")
				).toString(),
				UriComponentsBuilder.fromPath(
					objectInfo.getRESTPath() + StringPool.SLASH +
						objectEntryJSONObject.getLong("id")
				).build(
				).toUri())
		).getString(
			"friendlyUrlPath"
		);

		for (Map.Entry<String, ObjectInfo> entry : _objectInfoMap.entrySet()) {
			ObjectInfo childObjectInfo = entry.getValue();

			if (!Objects.equals(
					objectDefinitionName,
					childObjectInfo.getParentObjectDefinitionName())) {

				continue;
			}

			JSONArray itemsJSONArray = new JSONObject(
				get(
					_getAuthorization(),
					UriComponentsBuilder.fromPath(
						childObjectInfo.getRESTPath()
					).queryParam(
						"filter",
						StringBundler.concat(
							childObjectInfo.
								getParentObjectRelationshipFieldName(),
							" eq '", objectEntryJSONObject.getLong("id"), "'")
					).queryParam(
						"pageSize", -1
					).build(
					).toUri())
			).getJSONArray(
				"items"
			);

			for (int i = 0; i < itemsJSONArray.length(); i++) {
				_updateFriendlyURLPath(
					itemsJSONArray.getJSONObject(i), entry.getKey(),
					friendlyURLPath);
			}
		}
	}

	private static final Map<String, ObjectInfo> _objectInfoMap =
		TreeMapBuilder.put(
			"P2S3Course", new ObjectInfo("/o/c/p2s3courses")
		).put(
			"P2S3Lesson",
			new ObjectInfo(
				"P2S3Module", "r_p2s3ModuleToP2S3Lessons_c_p2s3ModuleId",
				"/o/c/p2s3lessons")
		).put(
			"P2S3Module",
			new ObjectInfo(
				"P2S3Course", "r_p2s3CourseToP2S3Modules_c_p2s3CourseId",
				"/o/c/p2s3modules")
		).put(
			"P2S3Quiz",
			new ObjectInfo(
				"P2S3Module", "r_p2s3ModuleToP2S3Quizzes_c_p2s3ModuleId",
				"/o/c/p2s3quizes")
		).build();

	@Autowired
	private LiferayOAuth2AccessTokenManager _liferayOAuth2AccessTokenManager;

	private static class ObjectInfo {

		public ObjectInfo(String restPath) {
			this(null, null, restPath);
		}

		public ObjectInfo(
			String parentObjectDefinitionName,
			String parentObjectRelationshipFieldName, String restPath) {

			_parentObjectDefinitionName = parentObjectDefinitionName;
			_parentObjectRelationshipFieldName =
				parentObjectRelationshipFieldName;
			_restPath = restPath;
		}

		public String getParentObjectDefinitionName() {
			return _parentObjectDefinitionName;
		}

		public String getParentObjectRelationshipFieldName() {
			return _parentObjectRelationshipFieldName;
		}

		public String getRESTPath() {
			return _restPath;
		}

		private final String _parentObjectDefinitionName;
		private final String _parentObjectRelationshipFieldName;
		private final String _restPath;

	}

}