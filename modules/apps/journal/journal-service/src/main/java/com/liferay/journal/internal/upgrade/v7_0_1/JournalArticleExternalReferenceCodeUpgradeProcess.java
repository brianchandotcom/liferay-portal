/**
 * SPDX-FileCopyrightText: (c) 2027 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.journal.internal.upgrade.v7_0_1;

import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.dao.jdbc.AutoBatchPreparedStatementUtil;
import com.liferay.portal.kernel.upgrade.UpgradeProcess;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.PortletKeys;
import com.liferay.portal.kernel.util.UnicodeProperties;
import com.liferay.portal.kernel.util.UnicodePropertiesBuilder;
import com.liferay.portal.kernel.util.Validator;

import java.sql.PreparedStatement;
import java.sql.ResultSet;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * @author Mariano Álvaro Sáiz
 */
public class JournalArticleExternalReferenceCodeUpgradeProcess
	extends UpgradeProcess {

	@Override
	protected void doUpgrade() throws Exception {
		Map<String, String> externalReferenceCodes = new HashMap<>();
		List<Object[]> valuesList = new ArrayList<>();

		try (PreparedStatement preparedStatement = connection.prepareStatement(
				StringBundler.concat(
					"select JournalArticle.articleId, ",
					"JournalArticle.ctCollectionId, ",
					"JournalArticle.externalReferenceCode, ",
					"JournalArticle.groupId, JournalArticle.id_, ",
					"JournalArticleResource.uuid_ from JournalArticle inner ",
					"join JournalArticleResource on ",
					"JournalArticleResource.resourcePrimKey = ",
					"JournalArticle.resourcePrimKey and ",
					"JournalArticleResource.groupId = JournalArticle.groupId ",
					"and JournalArticleResource.articleId = ",
					"JournalArticle.articleId inner join Group_ on ",
					"Group_.groupId = JournalArticle.groupId where ",
					"Group_.remoteStagingGroupCount > 0 or ",
					"Group_.typeSettings like '%stagedRemotely=true%' order ",
					"by JournalArticle.version"));

			ResultSet resultSet = preparedStatement.executeQuery()) {

			while (resultSet.next()) {
				String externalReferenceCode = resultSet.getString(
					"externalReferenceCode");
				String uuid = resultSet.getString("uuid_");

				if (Validator.isNull(uuid) ||
					(!Validator.isDigit(externalReferenceCode) &&
					 !Objects.equals(
						 externalReferenceCode,
						 resultSet.getString("articleId")))) {

					continue;
				}

				externalReferenceCodes.put(
					_getKey(
						externalReferenceCode, resultSet.getLong("groupId")),
					uuid);
				valuesList.add(
					new Object[] {
						uuid, resultSet.getLong("ctCollectionId"),
						resultSet.getLong("id_")
					});
			}
		}

		if (valuesList.isEmpty()) {
			return;
		}

		_upgradePortletPreferenceValues(externalReferenceCodes);
		_upgradeSiteNavigationMenuItems(externalReferenceCodes);

		try (PreparedStatement preparedStatement =
				AutoBatchPreparedStatementUtil.autoBatch(
					connection,
					"update JournalArticle set externalReferenceCode = ? " +
						"where ctCollectionId = ? and id_ = ?")) {

			for (Object[] values : valuesList) {
				_addBatch(preparedStatement, values);
			}

			preparedStatement.executeBatch();
		}
	}

	private void _addBatch(
			PreparedStatement preparedStatement, Object... values)
		throws Exception {

		for (int i = 0; i < values.length; i++) {
			preparedStatement.setObject(i + 1, values[i]);
		}

		preparedStatement.addBatch();
	}

	private long _getGroupId(long companyId, String externalReferenceCode)
		throws Exception {

		if (Validator.isNull(externalReferenceCode)) {
			return 0;
		}

		return _getLong(
			"select groupId from Group_ where companyId = ? and " +
				"externalReferenceCode = ?",
			companyId, externalReferenceCode);
	}

	private long _getGroupId(ResultSet resultSet) throws Exception {
		long portletPreferencesId = resultSet.getLong("portletPreferencesId");

		long groupId = _getGroupId(
			resultSet.getLong("companyId"),
			_getPortletPreferenceValue(
				"groupExternalReferenceCode", portletPreferencesId));

		if (groupId > 0) {
			return groupId;
		}

		String lfrScopeType = _getPortletPreferenceValue(
			"lfrScopeType", portletPreferencesId);

		if (Objects.equals(lfrScopeType, "company") ||
			Objects.equals(lfrScopeType, "layout")) {

			return 0;
		}

		long ownerId = resultSet.getLong("ownerId");
		int ownerType = resultSet.getInt("ownerType");

		if (ownerType == PortletKeys.PREFS_OWNER_TYPE_ARCHIVED) {
			return _getLong(
				"select groupId from PortletItem where portletItemId = ?",
				ownerId);
		}

		if (ownerType != PortletKeys.PREFS_OWNER_TYPE_LAYOUT) {
			return ownerId;
		}

		long plid = resultSet.getLong("plid");

		groupId = _getLong("select groupId from Layout where plid = ?", plid);

		if (groupId > 0) {
			return groupId;
		}

		return _getLong(
			"select groupId from LayoutRevision where layoutRevisionId = ?",
			plid);
	}

	private String _getKey(String externalReferenceCode, long groupId) {
		return groupId + StringPool.POUND + externalReferenceCode;
	}

	private long _getLong(String sql, Object... parameters) throws Exception {
		return GetterUtil.getLong(_getString(sql, parameters));
	}

	private String _getPortletPreferenceValue(
			String name, long portletPreferencesId)
		throws Exception {

		return _getString(
			"select smallValue from PortletPreferenceValue where name = ? " +
				"and portletPreferencesId = ?",
			name, portletPreferencesId);
	}

	private String _getString(String sql, Object... parameters)
		throws Exception {

		try (PreparedStatement preparedStatement = connection.prepareStatement(
				sql)) {

			for (int i = 0; i < parameters.length; i++) {
				preparedStatement.setObject(i + 1, parameters[i]);
			}

			try (ResultSet resultSet = preparedStatement.executeQuery()) {
				if (resultSet.next()) {
					return resultSet.getString(1);
				}
			}
		}

		return null;
	}

	private void _upgradePortletPreferenceValues(
			Map<String, String> externalReferenceCodes)
		throws Exception {

		try (PreparedStatement preparedStatement1 = connection.prepareStatement(
				StringBundler.concat(
					"select PortletPreferences.ownerId, ",
					"PortletPreferences.ownerType, PortletPreferences.plid, ",
					"PortletPreferenceValue.companyId, ",
					"PortletPreferenceValue.ctCollectionId, ",
					"PortletPreferenceValue.portletPreferencesId, ",
					"PortletPreferenceValue.portletPreferenceValueId, ",
					"PortletPreferenceValue.smallValue from ",
					"PortletPreferenceValue inner join PortletPreferences on ",
					"PortletPreferences.portletPreferencesId = ",
					"PortletPreferenceValue.portletPreferencesId where ",
					"PortletPreferenceValue.name = ",
					"'articleExternalReferenceCode'"));
			PreparedStatement preparedStatement2 =
				AutoBatchPreparedStatementUtil.autoBatch(
					connection,
					"update PortletPreferenceValue set smallValue = ? where " +
						"ctCollectionId = ? and portletPreferenceValueId = ?");

			ResultSet resultSet = preparedStatement1.executeQuery()) {

			while (resultSet.next()) {
				String externalReferenceCode = externalReferenceCodes.get(
					_getKey(
						resultSet.getString("smallValue"),
						_getGroupId(resultSet)));

				if (externalReferenceCode == null) {
					continue;
				}

				_addBatch(
					preparedStatement2, externalReferenceCode,
					resultSet.getLong("ctCollectionId"),
					resultSet.getLong("portletPreferenceValueId"));
			}

			preparedStatement2.executeBatch();
		}
	}

	private void _upgradeSiteNavigationMenuItems(
			Map<String, String> externalReferenceCodes)
		throws Exception {

		if (!hasTable("SiteNavigationMenuItem")) {
			return;
		}

		try (PreparedStatement preparedStatement1 = connection.prepareStatement(
				StringBundler.concat(
					"select companyId, ctCollectionId, groupId, ",
					"siteNavigationMenuItemId, typeSettings from ",
					"SiteNavigationMenuItem where type_ = ",
					"'com.liferay.journal.model.JournalArticle'"));
			PreparedStatement preparedStatement2 =
				AutoBatchPreparedStatementUtil.autoBatch(
					connection,
					"update SiteNavigationMenuItem set typeSettings = ? " +
						"where ctCollectionId = ? and " +
							"siteNavigationMenuItemId = ?");

			ResultSet resultSet = preparedStatement1.executeQuery()) {

			while (resultSet.next()) {
				UnicodeProperties unicodeProperties =
					UnicodePropertiesBuilder.fastLoad(
						resultSet.getString("typeSettings")
					).build();

				long groupId = resultSet.getLong("groupId");
				String scopeExternalReferenceCode = unicodeProperties.get(
					"scopeExternalReferenceCode");

				if (Validator.isNotNull(scopeExternalReferenceCode)) {
					groupId = _getGroupId(
						resultSet.getLong("companyId"),
						scopeExternalReferenceCode);
				}

				String externalReferenceCode = externalReferenceCodes.get(
					_getKey(
						unicodeProperties.get("externalReferenceCode"),
						groupId));

				if (externalReferenceCode == null) {
					continue;
				}

				unicodeProperties.put(
					"externalReferenceCode", externalReferenceCode);

				_addBatch(
					preparedStatement2, unicodeProperties.toString(),
					resultSet.getLong("ctCollectionId"),
					resultSet.getLong("siteNavigationMenuItemId"));
			}

			preparedStatement2.executeBatch();
		}
	}

}