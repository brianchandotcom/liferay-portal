/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.journal.internal.upgrade.v4_1_0.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.journal.constants.JournalFolderConstants;
import com.liferay.journal.model.JournalArticle;
import com.liferay.journal.test.util.JournalTestUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.dao.db.DB;
import com.liferay.portal.kernel.dao.db.DBInspector;
import com.liferay.portal.kernel.dao.db.DBManagerUtil;
import com.liferay.portal.kernel.dao.db.IndexMetadata;
import com.liferay.portal.kernel.dao.jdbc.DataAccess;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.upgrade.UpgradeProcess;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.portal.upgrade.registry.UpgradeStepRegistrator;
import com.liferay.portal.upgrade.test.util.UpgradeTestUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Akhash Ramprakash
 */
@RunWith(Arquillian.class)
public class JournalArticleExternalReferenceCodeUpgradeProcessTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Test
	@TestInfo("LPD-123236")
	public void testUpgrade() throws Exception {
		Group group = GroupTestUtil.addGroup();

		JournalArticle journalArticle1 = JournalTestUtil.addArticle(
			group.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID);

		JournalArticle journalArticle2 = JournalTestUtil.updateArticle(
			journalArticle1);

		JournalArticle journalArticle3 = JournalTestUtil.addArticle(
			group.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID);
		JournalArticle journalArticle4 = JournalTestUtil.addArticle(
			group.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID);

		DB db = DBManagerUtil.getDB();

		db.runSQL(
			StringBundler.concat(
				"insert into JournalArticleResource (ctCollectionId, uuid_, ",
				"resourcePrimKey, groupId, companyId, articleId) select -1, ",
				"uuid_, resourcePrimKey, groupId, companyId, articleId from ",
				"JournalArticleResource where resourcePrimKey = ",
				journalArticle1.getResourcePrimKey()));

		_updateResourcePrimKey(journalArticle3, RandomTestUtil.nextLong());
		_updateResourcePrimKey(
			journalArticle4, journalArticle1.getResourcePrimKey());

		try (Connection connection = DataAccess.getConnection()) {
			List<IndexMetadata> indexMetadatas = db.dropIndexes(
				connection, "JournalArticle", "externalReferenceCode");

			try {
				db.alterColumnName(
					connection, "JournalArticle", "externalReferenceCode",
					"tempExternalReferenceCode VARCHAR(75) null");

				_runUpgrade();

				Assert.assertEquals(
					HashMapBuilder.put(
						journalArticle1.getId(),
						journalArticle1.getArticleResourceUuid()
					).put(
						journalArticle2.getId(),
						journalArticle1.getArticleResourceUuid()
					).put(
						journalArticle3.getId(), journalArticle3.getArticleId()
					).put(
						journalArticle4.getId(), journalArticle4.getArticleId()
					).build(),
					_getExternalReferenceCodes(connection, group.getGroupId()));
			}
			finally {
				DBInspector dbInspector = new DBInspector(connection);

				if (dbInspector.hasColumn(
						"JournalArticle", "tempExternalReferenceCode")) {

					if (dbInspector.hasColumn(
							"JournalArticle", "externalReferenceCode")) {

						db.alterTableDropColumn(
							connection, "JournalArticle",
							"externalReferenceCode");
					}

					db.alterColumnName(
						connection, "JournalArticle",
						"tempExternalReferenceCode",
						"externalReferenceCode VARCHAR(75) null");
				}

				db.addIndexes(connection, indexMetadatas);
			}
		}
		finally {
			db.runSQL(
				"delete from JournalArticleResource where ctCollectionId = -1");

			_updateResourcePrimKey(
				journalArticle3, journalArticle3.getResourcePrimKey());
			_updateResourcePrimKey(
				journalArticle4, journalArticle4.getResourcePrimKey());
		}
	}

	private Map<Long, String> _getExternalReferenceCodes(
			Connection connection, long groupId)
		throws Exception {

		Map<Long, String> externalReferenceCodes = new HashMap<>();

		try (PreparedStatement preparedStatement = connection.prepareStatement(
				"select externalReferenceCode, id_ from JournalArticle where " +
					"groupId = ?")) {

			preparedStatement.setLong(1, groupId);

			try (ResultSet resultSet = preparedStatement.executeQuery()) {
				while (resultSet.next()) {
					externalReferenceCodes.put(
						resultSet.getLong("id_"),
						resultSet.getString("externalReferenceCode"));
				}
			}
		}

		return externalReferenceCodes;
	}

	private void _runUpgrade() throws Exception {
		UpgradeProcess upgradeProcess = UpgradeTestUtil.getUpgradeStep(
			_upgradeStepRegistrator,
			"com.liferay.journal.internal.upgrade.v4_1_0." +
				"JournalArticleExternalReferenceCodeUpgradeProcess");

		upgradeProcess.upgrade();
	}

	private void _updateResourcePrimKey(
			JournalArticle journalArticle, long resourcePrimKey)
		throws Exception {

		DB db = DBManagerUtil.getDB();

		db.runSQL(
			StringBundler.concat(
				"update JournalArticle set resourcePrimKey = ", resourcePrimKey,
				" where id_ = ", journalArticle.getId()));
	}

	@Inject(
		filter = "(&(component.name=com.liferay.journal.internal.upgrade.registry.JournalServiceUpgradeStepRegistrator))"
	)
	private UpgradeStepRegistrator _upgradeStepRegistrator;

}