/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.object.internal.upgrade.v13_15_0;

import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.dao.jdbc.AutoBatchPreparedStatementUtil;
import com.liferay.portal.kernel.upgrade.UpgradeProcess;
import com.liferay.portal.kernel.upgrade.UpgradeProcessFactory;
import com.liferay.portal.kernel.upgrade.UpgradeStep;

import java.sql.PreparedStatement;
import java.sql.ResultSet;

/**
 * @author Mario Gomes
 */
public class ObjectDefinitionPriorityUpgradeProcess extends UpgradeProcess {

	@Override
	protected void doUpgrade() throws Exception {
		try (PreparedStatement preparedStatement1 = connection.prepareStatement(
				StringBundler.concat(
					"select objectFieldId as primaryKey, createDate, ",
					"objectDefinitionId, 1 as objectField, case when name in ",
					"('createDate', 'creator', 'displayDate', ",
					"'expirationDate', 'externalReferenceCode', 'id', ",
					"'modifiedDate', 'reviewDate', 'status') then 1 else 0 ",
					"end as metadata from ObjectField union all select ",
					"objectRelationshipId, createDate, objectDefinitionId1, ",
					"0, 0 from ObjectRelationship order by ",
					"objectDefinitionId, metadata desc, createDate, ",
					"primaryKey"));
			PreparedStatement preparedStatement2 =
				AutoBatchPreparedStatementUtil.concurrentAutoBatch(
					connection,
					"update ObjectField set priority = ? where objectFieldId " +
						"= ?");
			PreparedStatement preparedStatement3 =
				AutoBatchPreparedStatementUtil.concurrentAutoBatch(
					connection,
					"update ObjectRelationship set priority = ? where " +
						"objectRelationshipId = ?");

			ResultSet resultSet = preparedStatement1.executeQuery()) {

			long objectDefinitionId = 0;
			int priority = _PRIORITY_INTERVAL;

			while (resultSet.next()) {
				if (objectDefinitionId != resultSet.getLong(
						"objectDefinitionId")) {

					objectDefinitionId = resultSet.getLong(
						"objectDefinitionId");
					priority = _PRIORITY_INTERVAL;
				}

				PreparedStatement preparedStatement4 = preparedStatement3;

				if (resultSet.getInt("objectField") == 1) {
					preparedStatement4 = preparedStatement2;
				}

				preparedStatement4.setInt(1, priority);
				preparedStatement4.setLong(2, resultSet.getLong("primaryKey"));

				preparedStatement4.addBatch();

				priority += _PRIORITY_INTERVAL;
			}

			preparedStatement2.executeBatch();

			preparedStatement3.executeBatch();
		}
	}

	@Override
	protected UpgradeStep[] getPreUpgradeSteps() {
		return new UpgradeStep[] {
			UpgradeProcessFactory.addColumns("ObjectField", "priority INTEGER"),
			UpgradeProcessFactory.addColumns(
				"ObjectRelationship", "priority INTEGER")
		};
	}

	private static final int _PRIORITY_INTERVAL = 1000;

}