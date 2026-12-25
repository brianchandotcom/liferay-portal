/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.journal.internal.upgrade.v7_0_1;

import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.dao.jdbc.AutoBatchPreparedStatementUtil;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.upgrade.UpgradeProcess;
import com.liferay.portal.kernel.util.UnicodeProperties;
import com.liferay.portal.kernel.util.UnicodePropertiesBuilder;
import com.liferay.portal.kernel.util.Validator;

import java.sql.PreparedStatement;
import java.sql.ResultSet;

import java.util.HashMap;
import java.util.Map;

/**
 * @author Mariano Álvaro Sáiz
 */
public class JournalArticleExternalReferenceCodeUpgradeProcess
	extends UpgradeProcess {

	@Override
	protected void doUpgrade() throws Exception {
		Map<String, Map<String, String>> externalReferenceCodesMap =
			new HashMap<>();

		try (PreparedStatement preparedStatement = connection.prepareStatement(
				"select companyId, externalReferenceCode, groupId from " +
					"Group_ where remoteStagingGroupCount > 0 or " +
						"typeSettings like '%stagedRemotely=true%'");

			ResultSet resultSet = preparedStatement.executeQuery()) {

			while (resultSet.next()) {
				long groupId = resultSet.getLong("groupId");

				Map<String, String> externalReferenceCodes =
					_upgradeJournalArticles(groupId);

				if (externalReferenceCodes.isEmpty()) {
					continue;
				}

				externalReferenceCodesMap.put(
					String.valueOf(groupId), externalReferenceCodes);
				externalReferenceCodesMap.put(
					_getKey(
						resultSet.getLong("companyId"),
						resultSet.getString("externalReferenceCode")),
					externalReferenceCodes);
			}
		}

		if (externalReferenceCodesMap.isEmpty()) {
			return;
		}

		_upgradePortletPreferenceValues(externalReferenceCodesMap);
		_upgradeSiteNavigationMenuItems(externalReferenceCodesMap);
	}

	private void _addBatch(Object[] values, PreparedStatement preparedStatement)
		throws Exception {

		if (values[0] == null) {
			return;
		}

		preparedStatement.setString(1, (String)values[0]);
		preparedStatement.setLong(2, (Long)values[1]);
		preparedStatement.setLong(3, (Long)values[2]);

		preparedStatement.addBatch();
	}

	private String _getKey(long companyId, String groupExternalReferenceCode) {
		return companyId + StringPool.POUND + groupExternalReferenceCode;
	}

	private String _getNewExternalReferenceCode(
		long companyId, String externalReferenceCode,
		Map<String, Map<String, String>> externalReferenceCodesMap,
		String groupExternalReferenceCode, long groupId) {

		Map<String, String> externalReferenceCodes =
			externalReferenceCodesMap.get(
				Validator.isNotNull(groupExternalReferenceCode) ?
					_getKey(companyId, groupExternalReferenceCode) :
						String.valueOf(groupId));

		if (externalReferenceCodes == null) {
			return null;
		}

		return externalReferenceCodes.get(externalReferenceCode);
	}

	private Map<String, String> _upgradeJournalArticles(long groupId)
		throws Exception {

		Map<String, String> externalReferenceCodes = new HashMap<>();

		try (PreparedStatement preparedStatement1 = connection.prepareStatement(
				StringBundler.concat(
					"select JournalArticle.externalReferenceCode, ",
					"JournalArticle.resourcePrimKey, ",
					"JournalArticleResource.uuid_ from JournalArticle inner ",
					"join JournalArticleResource on ",
					"JournalArticleResource.resourcePrimKey = ",
					"JournalArticle.resourcePrimKey and ",
					"JournalArticleResource.groupId = JournalArticle.groupId ",
					"and JournalArticleResource.articleId = ",
					"JournalArticle.articleId where JournalArticle.groupId = ",
					"? and JournalArticle.externalReferenceCode in (select ",
					"articleId from JournalArticleResource where groupId = ?) ",
					"order by JournalArticle.version"));
			PreparedStatement preparedStatement2 =
				AutoBatchPreparedStatementUtil.autoBatch(
					connection,
					"update JournalArticle set externalReferenceCode = ? " +
						"where groupId = ? and resourcePrimKey = ?")) {

			preparedStatement1.setLong(1, groupId);
			preparedStatement1.setLong(2, groupId);

			Map<Long, String> uuids = new HashMap<>();

			try (ResultSet resultSet = preparedStatement1.executeQuery()) {
				while (resultSet.next()) {
					String uuid = resultSet.getString("uuid_");

					if (Validator.isNull(uuid)) {
						continue;
					}

					String externalReferenceCode = resultSet.getString(
						"externalReferenceCode");

					String previousUuid = externalReferenceCodes.put(
						externalReferenceCode, uuid);

					if ((previousUuid != null) && !previousUuid.equals(uuid) &&
						_log.isWarnEnabled()) {

						_log.warn(
							StringBundler.concat(
								"Several articles in group ", groupId,
								" have the external reference code ",
								externalReferenceCode));
					}

					uuids.put(resultSet.getLong("resourcePrimKey"), uuid);
				}
			}

			for (Map.Entry<Long, String> entry : uuids.entrySet()) {
				preparedStatement2.setString(1, entry.getValue());
				preparedStatement2.setLong(2, groupId);
				preparedStatement2.setLong(3, entry.getKey());

				preparedStatement2.addBatch();
			}

			preparedStatement2.executeBatch();
		}

		return externalReferenceCodes;
	}

	private void _upgradePortletPreferenceValues(
			Map<String, Map<String, String>> externalReferenceCodesMap)
		throws Exception {

		processConcurrently(
			StringBundler.concat(
				"select PortletPreferenceValue1.companyId, ",
				"PortletPreferenceValue1.ctCollectionId, ",
				"PortletPreferenceValue1.portletPreferenceValueId, ",
				"PortletPreferenceValue1.smallValue as externalReferenceCode, ",
				"PortletPreferenceValue2.smallValue as ",
				"groupExternalReferenceCode, COALESCE(Layout.groupId, ",
				"PortletPreferences.ownerId) as groupId from ",
				"PortletPreferenceValue PortletPreferenceValue1 inner join ",
				"PortletPreferences on ",
				"PortletPreferences.portletPreferencesId = ",
				"PortletPreferenceValue1.portletPreferencesId left join ",
				"PortletPreferenceValue PortletPreferenceValue2 on ",
				"PortletPreferenceValue2.portletPreferencesId = ",
				"PortletPreferenceValue1.portletPreferencesId and ",
				"PortletPreferenceValue2.name = 'groupExternalReferenceCode' ",
				"and PortletPreferenceValue2.smallValue not in ",
				"('NULL_ELEMENT', 'NULL_VALUE') left join Layout on ",
				"Layout.plid = PortletPreferences.plid where ",
				"PortletPreferenceValue1.name = ",
				"'articleExternalReferenceCode'"),
			"update PortletPreferenceValue set smallValue = ? where " +
				"ctCollectionId = ? and portletPreferenceValueId = ?",
			resultSet -> new Object[] {
				_getNewExternalReferenceCode(
					resultSet.getLong("companyId"),
					resultSet.getString("externalReferenceCode"),
					externalReferenceCodesMap,
					resultSet.getString("groupExternalReferenceCode"),
					resultSet.getLong("groupId")),
				resultSet.getLong("ctCollectionId"),
				resultSet.getLong("portletPreferenceValueId")
			},
			this::_addBatch, null);
	}

	private void _upgradeSiteNavigationMenuItems(
			Map<String, Map<String, String>> externalReferenceCodesMap)
		throws Exception {

		if (!hasTable("SiteNavigationMenuItem")) {
			return;
		}

		processConcurrently(
			StringBundler.concat(
				"select companyId, ctCollectionId, groupId, ",
				"siteNavigationMenuItemId, typeSettings from ",
				"SiteNavigationMenuItem where type_ = ",
				"'com.liferay.journal.model.JournalArticle'"),
			"update SiteNavigationMenuItem set typeSettings = ? where " +
				"ctCollectionId = ? and siteNavigationMenuItemId = ?",
			resultSet -> {
				UnicodeProperties unicodeProperties =
					UnicodePropertiesBuilder.fastLoad(
						resultSet.getString("typeSettings")
					).build();

				String typeSettings = null;

				String externalReferenceCode = _getNewExternalReferenceCode(
					resultSet.getLong("companyId"),
					unicodeProperties.get("externalReferenceCode"),
					externalReferenceCodesMap,
					unicodeProperties.get("scopeExternalReferenceCode"),
					resultSet.getLong("groupId"));

				if (externalReferenceCode != null) {
					unicodeProperties.put(
						"externalReferenceCode", externalReferenceCode);

					typeSettings = unicodeProperties.toString();
				}

				return new Object[] {
					typeSettings, resultSet.getLong("ctCollectionId"),
					resultSet.getLong("siteNavigationMenuItemId")
				};
			},
			this::_addBatch, null);
	}

	private static final Log _log = LogFactoryUtil.getLog(
		JournalArticleExternalReferenceCodeUpgradeProcess.class);

}