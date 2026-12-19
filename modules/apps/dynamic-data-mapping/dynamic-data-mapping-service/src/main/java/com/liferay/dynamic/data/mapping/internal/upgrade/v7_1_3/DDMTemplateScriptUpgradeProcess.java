/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.dynamic.data.mapping.internal.upgrade.v7_1_3;

import com.liferay.dynamic.data.mapping.model.DDMStructure;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.dao.jdbc.AutoBatchPreparedStatementUtil;
import com.liferay.portal.kernel.servlet.taglib.ui.LanguageEntry;
import com.liferay.portal.kernel.upgrade.UpgradeProcess;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.StringUtil;

import java.sql.PreparedStatement;
import java.sql.ResultSet;

/**
 * @author Tina Tian
 */
public class DDMTemplateScriptUpgradeProcess extends UpgradeProcess {

	@Override
	protected void doUpgrade() throws Exception {
		long ddmStructureClassNameId = PortalUtil.getClassNameId(
			DDMStructure.class);

		_upgradeScripts(
			ddmStructureClassNameId, "${stringUtil.randomId()}",
			"${random.nextInt()}", "templateId", "DDMTemplate",
			StringPool.BLANK);
		_upgradeScripts(
			ddmStructureClassNameId, "${stringUtil.randomId()}",
			"${random.nextInt()}", "templateVersionId", "DDMTemplateVersion",
			StringPool.BLANK);

		long languageEntryClassNameId = PortalUtil.getClassNameId(
			LanguageEntry.class);

		_upgradeScripts(
			languageEntryClassNameId, "languageUtil.getLanguageId(",
			"localeUtil.toLanguageId(", "templateId", "DDMTemplate",
			" and templateKey = 'LANGUAGE-SELECT-BOX-FTL'");
		_upgradeScripts(
			languageEntryClassNameId, "languageUtil.getLanguageId(",
			"localeUtil.toLanguageId(", "templateVersionId",
			"DDMTemplateVersion",
			" and templateId in (select templateId from DDMTemplate where " +
				"templateKey = 'LANGUAGE-SELECT-BOX-FTL')");
	}

	private void _upgradeScripts(
			long classNameId, String newSub, String oldSub,
			String primaryKeyName, String tableName, String whereClause)
		throws Exception {

		try (PreparedStatement preparedStatement1 = connection.prepareStatement(
				StringBundler.concat(
					"select ctCollectionId, ", primaryKeyName, ", script from ",
					tableName, " where classNameId = ? and script like ?",
					whereClause));
			PreparedStatement preparedStatement2 =
				AutoBatchPreparedStatementUtil.concurrentAutoBatch(
					connection,
					StringBundler.concat(
						"update ", tableName, " set script = ? where ",
						"ctCollectionId = ? and ", primaryKeyName, " = ?"))) {

			preparedStatement1.setLong(1, classNameId);
			preparedStatement1.setString(
				2, StringBundler.concat("%", oldSub, "%"));

			try (ResultSet resultSet = preparedStatement1.executeQuery()) {
				while (resultSet.next()) {
					preparedStatement2.setString(
						1,
						StringUtil.replace(
							resultSet.getString("script"), oldSub, newSub));
					preparedStatement2.setLong(
						2, resultSet.getLong("ctCollectionId"));
					preparedStatement2.setLong(
						3, resultSet.getLong(primaryKeyName));

					preparedStatement2.addBatch();
				}

				preparedStatement2.executeBatch();
			}
		}
	}

}