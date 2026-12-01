/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.segments.internal.upgrade.v4_2_2;

import com.liferay.change.tracking.constants.CTConstants;
import com.liferay.change.tracking.model.CTEntry;
import com.liferay.change.tracking.service.CTEntryLocalService;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.dao.jdbc.AutoBatchPreparedStatementUtil;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.upgrade.UpgradeProcess;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.segments.model.SegmentsExperience;

import java.sql.PreparedStatement;
import java.sql.ResultSet;

/**
 * @author Georgel Pop
 */
public class SegmentsExperienceUpgradeProcess extends UpgradeProcess {

	public SegmentsExperienceUpgradeProcess(
		CTEntryLocalService ctEntryLocalService) {

		_ctEntryLocalService = ctEntryLocalService;
	}

	@Override
	protected void doUpgrade() throws Exception {
		String fragmentEntryLinkColumnName = "plid";

		if (!hasColumn("FragmentEntryLink", "plid")) {
			fragmentEntryLinkColumnName = "classPK";
		}

		boolean hasFragmentEntryLinkCTCollectionId = hasColumn(
			"FragmentEntryLink", "ctCollectionId");
		boolean hasFragmentEntryLinkSegmentsExperienceId = hasColumn(
			"FragmentEntryLink", "segmentsExperienceId");
		boolean hasLayoutPageTemplateStructureRelCTCollectionId = hasColumn(
			"LayoutPageTemplateStructureRel", "ctCollectionId");

		_deleteDuplicateSegmentsExperiences(
			fragmentEntryLinkColumnName,
			hasFragmentEntryLinkSegmentsExperienceId);

		_addCTEntries();

		String layoutPageTemplateStructureColumnName = "plid";

		if (!hasColumn("LayoutPageTemplateStructure", "plid")) {
			layoutPageTemplateStructureColumnName = "classPK";
		}

		try (PreparedStatement preparedStatement1 = connection.prepareStatement(
				_getSelectSegmentsExperienceSQL(
					fragmentEntryLinkColumnName,
					hasFragmentEntryLinkSegmentsExperienceId,
					layoutPageTemplateStructureColumnName));
			PreparedStatement preparedStatement2 =
				AutoBatchPreparedStatementUtil.concurrentAutoBatch(
					connection,
					_getUpdateFragmentEntryLinkSQL(
						fragmentEntryLinkColumnName,
						hasFragmentEntryLinkCTCollectionId, false));
			PreparedStatement preparedStatement3 =
				AutoBatchPreparedStatementUtil.concurrentAutoBatch(
					connection,
					_getUpdateFragmentEntryLinkSQL(
						fragmentEntryLinkColumnName,
						hasFragmentEntryLinkCTCollectionId, true));
			PreparedStatement preparedStatement4 =
				AutoBatchPreparedStatementUtil.concurrentAutoBatch(
					connection,
					_getUpdateLayoutPageTemplateStructureRelSQL(
						layoutPageTemplateStructureColumnName,
						hasLayoutPageTemplateStructureRelCTCollectionId,
						false));
			PreparedStatement preparedStatement5 =
				AutoBatchPreparedStatementUtil.concurrentAutoBatch(
					connection,
					_getUpdateLayoutPageTemplateStructureRelSQL(
						layoutPageTemplateStructureColumnName,
						hasLayoutPageTemplateStructureRelCTCollectionId,
						true))) {

			preparedStatement1.setLong(
				1, PortalUtil.getClassNameId(Layout.class));

			try (ResultSet resultSet = preparedStatement1.executeQuery()) {
				while (resultSet.next()) {
					long ctCollectionId = resultSet.getLong("ctCollectionId");
					long groupId = resultSet.getLong("groupId");
					long oldSegmentsExperienceId = resultSet.getLong(
						"oldSegmentsExperienceId");
					long newSegmentsExperienceId = resultSet.getLong(
						"newSegmentsExperienceId");
					long plid = resultSet.getLong("plid");

					if (hasFragmentEntryLinkSegmentsExperienceId &&
						(hasFragmentEntryLinkCTCollectionId ||
						 (ctCollectionId != 0))) {

						PreparedStatement preparedStatement =
							preparedStatement2;

						if (ctCollectionId == 0) {
							preparedStatement = preparedStatement3;
						}

						int index = 1;

						preparedStatement.setLong(
							index++, newSegmentsExperienceId);
						preparedStatement.setLong(index++, groupId);

						if (hasFragmentEntryLinkCTCollectionId &&
							(ctCollectionId != 0)) {

							preparedStatement.setLong(index++, ctCollectionId);
						}

						preparedStatement.setLong(
							index++, oldSegmentsExperienceId);
						preparedStatement.setLong(index, plid);

						preparedStatement.addBatch();
					}

					if (!hasLayoutPageTemplateStructureRelCTCollectionId &&
						(ctCollectionId == 0)) {

						continue;
					}

					PreparedStatement preparedStatement = preparedStatement4;

					if (ctCollectionId == 0) {
						preparedStatement = preparedStatement5;
					}

					int index = 1;

					preparedStatement.setLong(index++, newSegmentsExperienceId);

					if (hasLayoutPageTemplateStructureRelCTCollectionId &&
						(ctCollectionId != 0)) {

						preparedStatement.setLong(index++, ctCollectionId);
					}

					preparedStatement.setLong(index++, oldSegmentsExperienceId);
					preparedStatement.setLong(index++, groupId);
					preparedStatement.setLong(index, plid);

					preparedStatement.addBatch();
				}
			}

			preparedStatement2.executeBatch();

			preparedStatement3.executeBatch();

			preparedStatement4.executeBatch();

			preparedStatement5.executeBatch();
		}
	}

	private void _addCTEntries() throws Exception {
		try (PreparedStatement preparedStatement = connection.prepareStatement(
				StringBundler.concat(
					"select SegmentsExperience.mvccVersion, ",
					"SegmentsExperience.ctCollectionId, ",
					"SegmentsExperience.segmentsExperienceId, ",
					"SegmentsExperience.companyId, SegmentsExperience.userId, ",
					"productionSegmentsExperience.mvccVersion as ",
					"productionMvccVersion, productionSegmentsExperience.",
					"segmentsExperienceId as productionSegmentsExperienceId ",
					"from SegmentsExperience inner join CTCollection on ",
					"CTCollection.ctCollectionId = ",
					"SegmentsExperience.ctCollectionId left join ",
					"SegmentsExperience productionSegmentsExperience on ",
					"productionSegmentsExperience.ctCollectionId = 0 and ",
					"productionSegmentsExperience.segmentsExperienceId = ",
					"SegmentsExperience.segmentsExperienceId where ",
					"CTCollection.status in (?, ?, ?, ?, ?) and exists ",
					"(select 1 from Layout where (Layout.ctCollectionId = 0 ",
					"or Layout.ctCollectionId = ",
					"SegmentsExperience.ctCollectionId) and Layout.plid = ",
					"SegmentsExperience.plid and Layout.classNameId = ?) and ",
					"not exists (select 1 from CTEntry where ",
					"CTEntry.ctCollectionId = ",
					"SegmentsExperience.ctCollectionId and ",
					"CTEntry.modelClassNameId = ? and CTEntry.modelClassPK = ",
					"SegmentsExperience.segmentsExperienceId)"))) {

			_setCTCollectionStatuses(preparedStatement);

			preparedStatement.setLong(
				6, PortalUtil.getClassNameId(Layout.class));

			long segmentsExperienceClassNameId = PortalUtil.getClassNameId(
				SegmentsExperience.class);

			preparedStatement.setLong(7, segmentsExperienceClassNameId);

			try (ResultSet resultSet = preparedStatement.executeQuery()) {
				while (resultSet.next()) {
					CTEntry ctEntry = _ctEntryLocalService.createCTEntry(
						increment(CTEntry.class.getName()));

					ctEntry.setCompanyId(resultSet.getLong("companyId"));
					ctEntry.setUserId(resultSet.getLong("userId"));
					ctEntry.setCtCollectionId(
						resultSet.getLong("ctCollectionId"));
					ctEntry.setModelClassNameId(segmentsExperienceClassNameId);
					ctEntry.setModelClassPK(
						resultSet.getLong("segmentsExperienceId"));

					long productionSegmentsExperienceId = resultSet.getLong(
						"productionSegmentsExperienceId");

					if (productionSegmentsExperienceId > 0) {
						ctEntry.setModelMvccVersion(
							resultSet.getLong("productionMvccVersion"));
						ctEntry.setChangeType(
							CTConstants.CT_CHANGE_TYPE_MODIFICATION);
					}
					else {
						ctEntry.setModelMvccVersion(
							resultSet.getLong("mvccVersion"));
						ctEntry.setChangeType(
							CTConstants.CT_CHANGE_TYPE_ADDITION);
					}

					_ctEntryLocalService.addCTEntry(ctEntry);
				}
			}
		}
	}

	private void _deleteDuplicateSegmentsExperiences(
			String fragmentEntryLinkColumnName,
			boolean hasFragmentEntryLinkSegmentsExperienceId)
		throws Exception {

		try (PreparedStatement preparedStatement1 = connection.prepareStatement(
				StringBundler.concat(
					"select SegmentsExperience.ctCollectionId, ",
					"SegmentsExperience.segmentsExperienceId as ",
					"oldSegmentsExperienceId, productionSegmentsExperience.",
					"segmentsExperienceId as newSegmentsExperienceId, ",
					"SegmentsExperience.groupId, SegmentsExperience.plid from ",
					"SegmentsExperience inner join CTCollection on ",
					"CTCollection.ctCollectionId = ",
					"SegmentsExperience.ctCollectionId inner join ",
					"SegmentsExperience productionSegmentsExperience on ",
					"productionSegmentsExperience.ctCollectionId = 0 and ",
					"productionSegmentsExperience.segmentsExperienceId != ",
					"SegmentsExperience.segmentsExperienceId and ",
					"productionSegmentsExperience.groupId = ",
					"SegmentsExperience.groupId and ",
					"productionSegmentsExperience.segmentsExperienceKey = ",
					"SegmentsExperience.segmentsExperienceKey and ",
					"productionSegmentsExperience.plid = ",
					"SegmentsExperience.plid where CTCollection.status in (?, ",
					"?, ?, ?, ?) and not exists (select 1 from CTEntry where ",
					"CTEntry.ctCollectionId = ",
					"SegmentsExperience.ctCollectionId and ",
					"CTEntry.modelClassNameId = ? and CTEntry.modelClassPK = ",
					"SegmentsExperience.segmentsExperienceId)"));
			PreparedStatement preparedStatement2 =
				AutoBatchPreparedStatementUtil.concurrentAutoBatch(
					connection,
					"delete from SegmentsExperience where ctCollectionId = ? " +
						"and segmentsExperienceId = ?");
			PreparedStatement preparedStatement3 =
				AutoBatchPreparedStatementUtil.concurrentAutoBatch(
					connection,
					StringBundler.concat(
						"update FragmentEntryLink set segmentsExperienceId = ",
						"? where groupId = ? and ", fragmentEntryLinkColumnName,
						" = ? and segmentsExperienceId = ?"));
			PreparedStatement preparedStatement4 =
				AutoBatchPreparedStatementUtil.concurrentAutoBatch(
					connection,
					StringBundler.concat(
						"update LayoutPageTemplateStructureRel set ",
						"segmentsExperienceId = ? where segmentsExperienceId ",
						"= ?"))) {

			_setCTCollectionStatuses(preparedStatement1);

			preparedStatement1.setLong(
				6, PortalUtil.getClassNameId(SegmentsExperience.class));

			try (ResultSet resultSet = preparedStatement1.executeQuery()) {
				while (resultSet.next()) {
					long oldSegmentsExperienceId = resultSet.getLong(
						"oldSegmentsExperienceId");

					preparedStatement2.setLong(
						1, resultSet.getLong("ctCollectionId"));
					preparedStatement2.setLong(2, oldSegmentsExperienceId);

					preparedStatement2.addBatch();

					long newSegmentsExperienceId = resultSet.getLong(
						"newSegmentsExperienceId");

					if (hasFragmentEntryLinkSegmentsExperienceId) {
						preparedStatement3.setLong(1, newSegmentsExperienceId);
						preparedStatement3.setLong(
							2, resultSet.getLong("groupId"));
						preparedStatement3.setLong(
							3, resultSet.getLong("plid"));
						preparedStatement3.setLong(4, oldSegmentsExperienceId);

						preparedStatement3.addBatch();
					}

					preparedStatement4.setLong(1, newSegmentsExperienceId);
					preparedStatement4.setLong(2, oldSegmentsExperienceId);

					preparedStatement4.addBatch();
				}
			}

			preparedStatement2.executeBatch();

			preparedStatement3.executeBatch();

			preparedStatement4.executeBatch();
		}
	}

	private String _getProductionSegmentsExperienceSQL(String tableName) {
		return StringBundler.concat(
			"ctCollectionId != 0 and not exists (select 1 from ",
			"SegmentsExperience where SegmentsExperience.ctCollectionId = ",
			tableName,
			".ctCollectionId and SegmentsExperience.segmentsExperienceId = ",
			tableName, ".segmentsExperienceId) and ");
	}

	private String _getSelectSegmentsExperienceSQL(
		String fragmentEntryLinkColumnName,
		boolean hasFragmentEntryLinkSegmentsExperienceId,
		String layoutPageTemplateStructureColumnName) {

		StringBundler sb = new StringBundler(49);

		sb.append("select publishedSegmentsExperience.ctCollectionId, ");
		sb.append("publishedSegmentsExperience.segmentsExperienceId as ");
		sb.append("oldSegmentsExperienceId, draftSegmentsExperience.");
		sb.append("segmentsExperienceId as newSegmentsExperienceId, ");
		sb.append("draftSegmentsExperience.groupId, ");
		sb.append("draftSegmentsExperience.plid from SegmentsExperience ");
		sb.append("draftSegmentsExperience inner join Layout on ");
		sb.append("(Layout.ctCollectionId = 0 or Layout.ctCollectionId = ");
		sb.append("draftSegmentsExperience.ctCollectionId) and Layout.plid = ");
		sb.append("draftSegmentsExperience.plid inner join ");
		sb.append("SegmentsExperience publishedSegmentsExperience on ");
		sb.append("publishedSegmentsExperience.groupId = ");
		sb.append("draftSegmentsExperience.groupId and ");
		sb.append("publishedSegmentsExperience.segmentsExperienceKey = ");
		sb.append("draftSegmentsExperience.segmentsExperienceKey and ");
		sb.append("publishedSegmentsExperience.plid = Layout.classPK and ");
		sb.append("(publishedSegmentsExperience.ctCollectionId = ");
		sb.append("draftSegmentsExperience.ctCollectionId or ");
		sb.append("(draftSegmentsExperience.ctCollectionId = 0 and not ");
		sb.append("exists (select 1 from SegmentsExperience ");
		sb.append("ctCollectionSegmentsExperience where ");
		sb.append("ctCollectionSegmentsExperience.ctCollectionId = ");
		sb.append("publishedSegmentsExperience.ctCollectionId and ");
		sb.append("ctCollectionSegmentsExperience.groupId = ");
		sb.append("draftSegmentsExperience.groupId and ");
		sb.append("ctCollectionSegmentsExperience.segmentsExperienceKey = ");
		sb.append("draftSegmentsExperience.segmentsExperienceKey and ");
		sb.append("ctCollectionSegmentsExperience.plid = ");
		sb.append("draftSegmentsExperience.plid))) where Layout.classNameId ");
		sb.append("= ? and (");

		if (hasFragmentEntryLinkSegmentsExperienceId) {
			sb.append("exists (select 1 from FragmentEntryLink where ");
			sb.append("FragmentEntryLink.groupId = ");
			sb.append("draftSegmentsExperience.groupId and FragmentEntryLink.");
			sb.append(fragmentEntryLinkColumnName);
			sb.append(" = draftSegmentsExperience.plid and ");
			sb.append("FragmentEntryLink.segmentsExperienceId = ");
			sb.append("publishedSegmentsExperience.segmentsExperienceId) or ");
		}

		sb.append("exists (select 1 from LayoutPageTemplateStructureRel ");
		sb.append("inner join LayoutPageTemplateStructure on ");
		sb.append("LayoutPageTemplateStructure.layoutPageTemplateStructureId ");
		sb.append("= LayoutPageTemplateStructureRel.");
		sb.append("layoutPageTemplateStructureId where ");
		sb.append("LayoutPageTemplateStructure.groupId = ");
		sb.append("draftSegmentsExperience.groupId and ");
		sb.append("LayoutPageTemplateStructure.");
		sb.append(layoutPageTemplateStructureColumnName);
		sb.append(" = draftSegmentsExperience.plid and ");
		sb.append("LayoutPageTemplateStructureRel.segmentsExperienceId = ");
		sb.append("publishedSegmentsExperience.segmentsExperienceId))");

		return sb.toString();
	}

	private String _getUpdateFragmentEntryLinkSQL(
		String columnName, boolean hasCTCollectionId, boolean productionMode) {

		StringBundler sb = new StringBundler(6);

		sb.append("update FragmentEntryLink set segmentsExperienceId = ? ");
		sb.append("where groupId = ? and ");

		if (hasCTCollectionId) {
			if (productionMode) {
				sb.append(
					_getProductionSegmentsExperienceSQL("FragmentEntryLink"));
			}
			else {
				sb.append("ctCollectionId = ? and ");
			}
		}

		sb.append("segmentsExperienceId = ? and ");
		sb.append(columnName);
		sb.append(" = ?");

		return sb.toString();
	}

	private String _getUpdateLayoutPageTemplateStructureRelSQL(
		String columnName, boolean hasCTCollectionId, boolean productionMode) {

		StringBundler sb = new StringBundler(9);

		sb.append("update LayoutPageTemplateStructureRel set ");
		sb.append("segmentsExperienceId = ? where ");

		if (hasCTCollectionId) {
			if (productionMode) {
				sb.append(
					_getProductionSegmentsExperienceSQL(
						"LayoutPageTemplateStructureRel"));
			}
			else {
				sb.append("ctCollectionId = ? and ");
			}
		}

		sb.append("segmentsExperienceId = ? and ");
		sb.append("layoutPageTemplateStructureId in (select ");
		sb.append("layoutPageTemplateStructureId from ");
		sb.append("LayoutPageTemplateStructure where groupId = ? and ");
		sb.append(columnName);
		sb.append(" = ?)");

		return sb.toString();
	}

	private void _setCTCollectionStatuses(PreparedStatement preparedStatement)
		throws Exception {

		preparedStatement.setInt(1, WorkflowConstants.STATUS_DRAFT);
		preparedStatement.setInt(2, WorkflowConstants.STATUS_EXPIRED);
		preparedStatement.setInt(3, WorkflowConstants.STATUS_INCOMPLETE);
		preparedStatement.setInt(4, WorkflowConstants.STATUS_PENDING);
		preparedStatement.setInt(5, WorkflowConstants.STATUS_SCHEDULED);
	}

	private final CTEntryLocalService _ctEntryLocalService;

}