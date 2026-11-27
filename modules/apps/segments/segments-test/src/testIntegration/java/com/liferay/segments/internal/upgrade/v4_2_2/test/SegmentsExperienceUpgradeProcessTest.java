/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.segments.internal.upgrade.v4_2_2.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.change.tracking.constants.CTConstants;
import com.liferay.change.tracking.model.CTCollection;
import com.liferay.change.tracking.model.CTEntry;
import com.liferay.change.tracking.service.CTCollectionLocalService;
import com.liferay.change.tracking.service.CTEntryLocalService;
import com.liferay.fragment.model.FragmentEntryLink;
import com.liferay.fragment.service.FragmentEntryLinkLocalService;
import com.liferay.layout.page.template.model.LayoutPageTemplateStructure;
import com.liferay.layout.page.template.model.LayoutPageTemplateStructureRel;
import com.liferay.layout.page.template.service.LayoutPageTemplateStructureLocalService;
import com.liferay.layout.page.template.service.LayoutPageTemplateStructureRelLocalService;
import com.liferay.layout.test.util.ContentLayoutTestUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.cache.MultiVMPool;
import com.liferay.portal.kernel.change.tracking.CTCollectionThreadLocal;
import com.liferay.portal.kernel.dao.db.DB;
import com.liferay.portal.kernel.dao.db.DBManagerUtil;
import com.liferay.portal.kernel.dao.jdbc.DataAccess;
import com.liferay.portal.kernel.dao.orm.EntityCache;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.service.ServiceContextThreadLocal;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.upgrade.UpgradeProcess;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.version.Version;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.portal.upgrade.registry.UpgradeStepRegistrator;
import com.liferay.portal.upgrade.test.util.UpgradeTestUtil;
import com.liferay.segments.model.SegmentsExperience;
import com.liferay.segments.service.SegmentsExperienceLocalService;
import com.liferay.segments.test.util.SegmentsTestUtil;

import java.sql.Connection;

import java.util.Collections;
import java.util.Date;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Georgel Pop
 */
@RunWith(Arquillian.class)
public class SegmentsExperienceUpgradeProcessTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Test
	@TestInfo("LPD-113912")
	public void testUpgrade() throws Exception {
		_testUpgradeWithCTCollectionDeletedDraftSegmentsExperience();
		_testUpgradeWithCTCollectionDraftLayout();
		_testUpgradeWithCTCollectionDraftLayoutPageTemplateStructureRel();
		_testUpgradeWithCTCollectionDuplicateDraftSegmentsExperience();
		_testUpgradeWithCTCollectionDuplicateSegmentsExperiencePriority();
		_testUpgradeWithCTCollectionModifiedSegmentsExperience();
		_testUpgradeWithCTCollectionSegmentsExperienceWithoutCTEntry();
		_testUpgradeWithClassPKColumns();
		_testUpgradeWithoutCTCollectionIdAndSegmentsExperienceIdColumns();
	}

	private CTCollection _addCTCollection() throws Exception {
		return _ctCollectionLocalService.addCTCollection(
			null, _group.getCompanyId(), TestPropsValues.getUserId(), 0,
			RandomTestUtil.randomString(), RandomTestUtil.randomString());
	}

	private FragmentEntryLink _addFragmentEntryLink(
			Layout layout, long segmentsExperienceId)
		throws Exception {

		try {
			ServiceContextThreadLocal.pushServiceContext(
				ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

			return ContentLayoutTestUtil.addFragmentEntryLinkToLayout(
				JSONFactoryUtil.getNullJSON(), layout, segmentsExperienceId);
		}
		finally {
			ServiceContextThreadLocal.popServiceContext();
		}
	}

	private void _addLayout() throws Exception {
		_group = GroupTestUtil.addGroup();

		_layout = LayoutTestUtil.addTypeContentLayout(_group);

		Layout draftLayout = _layout.fetchDraftLayout();

		_draftSegmentsExperienceId1 =
			_segmentsExperienceLocalService.fetchDefaultSegmentsExperienceId(
				draftLayout.getPlid());

		_fragmentEntryLink1 = _addFragmentEntryLink(
			draftLayout, _draftSegmentsExperienceId1);

		_layoutPageTemplateStructureRel1 = _fetchLayoutPageTemplateStructureRel(
			draftLayout.getPlid(), _draftSegmentsExperienceId1);

		_publishedSegmentsExperienceId1 =
			_segmentsExperienceLocalService.fetchDefaultSegmentsExperienceId(
				_layout.getPlid());

		SegmentsExperience draftSegmentsExperience =
			SegmentsTestUtil.addSegmentsExperience(
				_group.getGroupId(), draftLayout.getPlid());

		_draftSegmentsExperienceId2 =
			draftSegmentsExperience.getSegmentsExperienceId();

		_fragmentEntryLink2 = _addFragmentEntryLink(
			draftLayout, _draftSegmentsExperienceId2);

		_layoutPageTemplateStructureRel2 = _fetchLayoutPageTemplateStructureRel(
			draftLayout.getPlid(), _draftSegmentsExperienceId2);

		ContentLayoutTestUtil.publishLayout(draftLayout, _layout);

		SegmentsExperience publishedSegmentsExperience =
			_segmentsExperienceLocalService.fetchSegmentsExperience(
				_group.getGroupId(),
				draftSegmentsExperience.getSegmentsExperienceKey(),
				_layout.getPlid());

		_publishedSegmentsExperienceId2 =
			publishedSegmentsExperience.getSegmentsExperienceId();
	}

	private SegmentsExperience _addSegmentsExperienceWithoutCTEntry(int status)
		throws Exception {

		CTCollection ctCollection = _addCTCollection();
		SegmentsExperience segmentsExperience = null;

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			Layout draftLayout = _layout.fetchDraftLayout();

			segmentsExperience = SegmentsTestUtil.addSegmentsExperience(
				_group.getGroupId(), draftLayout.getPlid());

			_ctEntryLocalService.deleteCTEntry(
				_ctEntryLocalService.fetchCTEntry(
					ctCollection.getCtCollectionId(),
					PortalUtil.getClassNameId(SegmentsExperience.class),
					segmentsExperience.getSegmentsExperienceId()));
		}

		ctCollection.setStatus(status);
		ctCollection.setStatusDate(new Date());

		_ctCollectionLocalService.updateCTCollection(ctCollection);

		return segmentsExperience;
	}

	private void _assertDraftSegmentsExperience(
			CTCollection ctCollection, long duplicateSegmentsExperienceId,
			String name)
		throws Exception {

		_assertDraftSegmentsExperience(ctCollection, name);

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			Assert.assertNull(
				_segmentsExperienceLocalService.fetchSegmentsExperience(
					duplicateSegmentsExperienceId));
		}
	}

	private void _assertDraftSegmentsExperience(
			CTCollection ctCollection, String name)
		throws Exception {

		_assertDraftSegmentsExperienceIds(ctCollection);

		Assert.assertEquals(
			Collections.emptyMap(),
			_ctCollectionLocalService.checkConflicts(ctCollection));

		CTEntry ctEntry = _ctEntryLocalService.fetchCTEntry(
			ctCollection.getCtCollectionId(),
			PortalUtil.getClassNameId(SegmentsExperience.class),
			_draftSegmentsExperienceId2);

		Assert.assertEquals(
			CTConstants.CT_CHANGE_TYPE_MODIFICATION, ctEntry.getChangeType());

		SegmentsExperience segmentsExperience =
			_segmentsExperienceLocalService.getSegmentsExperience(
				_draftSegmentsExperienceId2);

		Assert.assertNotEquals(
			name, segmentsExperience.getName(LocaleUtil.getSiteDefault()));

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			segmentsExperience =
				_segmentsExperienceLocalService.getSegmentsExperience(
					_draftSegmentsExperienceId2);

			Assert.assertEquals(
				name, segmentsExperience.getName(LocaleUtil.getSiteDefault()));
		}
	}

	private void _assertDraftSegmentsExperienceIds(CTCollection ctCollection) {
		_assertSegmentsExperienceId(
			_draftSegmentsExperienceId1, _fragmentEntryLink1,
			_layoutPageTemplateStructureRel1);
		_assertSegmentsExperienceId(
			_draftSegmentsExperienceId2, _fragmentEntryLink2,
			_layoutPageTemplateStructureRel2);

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			_assertSegmentsExperienceId(
				_draftSegmentsExperienceId1, _fragmentEntryLink1,
				_layoutPageTemplateStructureRel1);
			_assertSegmentsExperienceId(
				_draftSegmentsExperienceId2, _fragmentEntryLink2,
				_layoutPageTemplateStructureRel2);
		}
	}

	private void _assertDraftSegmentsExperiencePriority(
			CTCollection ctCollection, int priority)
		throws Exception {

		SegmentsExperience segmentsExperience = _fetchDraftSegmentsExperience(
			ctCollection);

		Assert.assertEquals(priority, segmentsExperience.getPriority());
	}

	private void _assertLayoutPageTemplateStructureRel(
		CTCollection ctCollection, String data,
		LayoutPageTemplateStructureRel layoutPageTemplateStructureRel) {

		Assert.assertNull(
			_ctEntryLocalService.fetchCTEntry(
				ctCollection.getCtCollectionId(),
				PortalUtil.getClassNameId(LayoutPageTemplateStructureRel.class),
				layoutPageTemplateStructureRel.
					getLayoutPageTemplateStructureRelId()));

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			Assert.assertNull(
				_layoutPageTemplateStructureRelLocalService.
					fetchLayoutPageTemplateStructureRel(
						layoutPageTemplateStructureRel.
							getLayoutPageTemplateStructureRelId()));

			Layout draftLayout = _layout.fetchDraftLayout();

			layoutPageTemplateStructureRel =
				_fetchLayoutPageTemplateStructureRel(
					draftLayout.getPlid(), _draftSegmentsExperienceId2);

			Assert.assertEquals(
				_layoutPageTemplateStructureRel2.
					getLayoutPageTemplateStructureRelId(),
				layoutPageTemplateStructureRel.
					getLayoutPageTemplateStructureRelId());
			Assert.assertEquals(data, layoutPageTemplateStructureRel.getData());
		}
	}

	private void _assertSegmentsExperience(
		SegmentsExperience segmentsExperience) {

		CTEntry ctEntry = _ctEntryLocalService.fetchCTEntry(
			segmentsExperience.getCtCollectionId(),
			PortalUtil.getClassNameId(SegmentsExperience.class),
			segmentsExperience.getSegmentsExperienceId());

		Assert.assertEquals(
			CTConstants.CT_CHANGE_TYPE_ADDITION, ctEntry.getChangeType());

		Assert.assertNull(
			_segmentsExperienceLocalService.fetchSegmentsExperience(
				segmentsExperience.getSegmentsExperienceId()));

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					segmentsExperience.getCtCollectionId())) {

			Assert.assertNotNull(
				_segmentsExperienceLocalService.fetchSegmentsExperience(
					segmentsExperience.getSegmentsExperienceId()));
		}
	}

	private void _assertSegmentsExperienceId(
		long expectedSegmentsExperienceId, FragmentEntryLink fragmentEntryLink,
		LayoutPageTemplateStructureRel layoutPageTemplateStructureRel) {

		fragmentEntryLink =
			_fragmentEntryLinkLocalService.fetchFragmentEntryLink(
				fragmentEntryLink.getFragmentEntryLinkId());

		Assert.assertEquals(
			expectedSegmentsExperienceId,
			fragmentEntryLink.getSegmentsExperienceId());

		layoutPageTemplateStructureRel =
			_layoutPageTemplateStructureRelLocalService.
				fetchLayoutPageTemplateStructureRel(
					layoutPageTemplateStructureRel.
						getLayoutPageTemplateStructureRelId());

		Assert.assertEquals(
			expectedSegmentsExperienceId,
			layoutPageTemplateStructureRel.getSegmentsExperienceId());
	}

	private void _assertSegmentsExperiences(
		SegmentsExperience segmentsExperience1,
		SegmentsExperience segmentsExperience2,
		SegmentsExperience segmentsExperience3,
		SegmentsExperience segmentsExperience4) {

		_assertSegmentsExperience(segmentsExperience1);
		_assertSegmentsExperience(segmentsExperience2);
		_assertSegmentsExperience(segmentsExperience3);

		Assert.assertNull(
			_ctEntryLocalService.fetchCTEntry(
				segmentsExperience4.getCtCollectionId(),
				PortalUtil.getClassNameId(SegmentsExperience.class),
				segmentsExperience4.getSegmentsExperienceId()));
	}

	private SegmentsExperience _fetchDraftSegmentsExperience(
			CTCollection ctCollection)
		throws Exception {

		SegmentsExperience segmentsExperience =
			_segmentsExperienceLocalService.getSegmentsExperience(
				_draftSegmentsExperienceId2);

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			Layout draftLayout = _layout.fetchDraftLayout();

			return _segmentsExperienceLocalService.fetchSegmentsExperience(
				_group.getGroupId(),
				segmentsExperience.getSegmentsExperienceKey(),
				draftLayout.getPlid());
		}
	}

	private LayoutPageTemplateStructureRel _fetchLayoutPageTemplateStructureRel(
		long plid, long segmentsExperienceId) {

		LayoutPageTemplateStructure layoutPageTemplateStructure =
			_layoutPageTemplateStructureLocalService.
				fetchLayoutPageTemplateStructure(_group.getGroupId(), plid);

		return _layoutPageTemplateStructureRelLocalService.
			fetchLayoutPageTemplateStructureRel(
				layoutPageTemplateStructure.getLayoutPageTemplateStructureId(),
				segmentsExperienceId);
	}

	private void _runUpgrade() throws Exception {
		UpgradeProcess[] upgradeProcesses = UpgradeTestUtil.getUpgradeSteps(
			_upgradeStepRegistrator, new Version(4, 2, 2));

		for (UpgradeProcess upgradeProcess : upgradeProcesses) {
			upgradeProcess.upgrade();
		}

		_entityCache.clearCache();
		_multiVMPool.clear();
	}

	private void _testUpgradeWithCTCollectionDeletedDraftSegmentsExperience()
		throws Exception {

		_addLayout();

		CTCollection ctCollection = _addCTCollection();

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			_segmentsExperienceLocalService.deleteSegmentsExperience(
				_draftSegmentsExperienceId2);

			_updateSegmentsExperience(
				RandomTestUtil.randomString(), _publishedSegmentsExperienceId2);
		}

		_runUpgrade();

		Assert.assertNull(_fetchDraftSegmentsExperience(ctCollection));

		_runUpgrade();

		Assert.assertNull(_fetchDraftSegmentsExperience(ctCollection));
	}

	private void _testUpgradeWithCTCollectionDraftLayout() throws Exception {
		_addLayout();

		CTCollection ctCollection = _addCTCollection();

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			_updateSegmentsExperience(
				RandomTestUtil.randomString(), _draftSegmentsExperienceId2);
			_updateSegmentsExperience(
				RandomTestUtil.randomString(), _publishedSegmentsExperienceId2);

			_updateSegmentsExperienceIds();
		}

		_runUpgrade();

		_assertDraftSegmentsExperienceIds(ctCollection);

		_runUpgrade();

		_assertDraftSegmentsExperienceIds(ctCollection);
	}

	private void _testUpgradeWithCTCollectionDraftLayoutPageTemplateStructureRel()
		throws Exception {

		_addLayout();

		CTCollection ctCollection = _addCTCollection();
		String data = RandomTestUtil.randomString();
		LayoutPageTemplateStructureRel layoutPageTemplateStructureRel = null;

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			_updateSegmentsExperienceIds();

			Layout draftLayout = _layout.fetchDraftLayout();

			LayoutPageTemplateStructure layoutPageTemplateStructure =
				_layoutPageTemplateStructureLocalService.
					fetchLayoutPageTemplateStructure(
						_group.getGroupId(), draftLayout.getPlid());

			layoutPageTemplateStructureRel =
				_layoutPageTemplateStructureRelLocalService.
					addLayoutPageTemplateStructureRel(
						TestPropsValues.getUserId(), _group.getGroupId(),
						layoutPageTemplateStructure.
							getLayoutPageTemplateStructureId(),
						_draftSegmentsExperienceId2, data,
						ServiceContextTestUtil.getServiceContext(
							_group.getGroupId()));
		}

		_runUpgrade();

		_assertLayoutPageTemplateStructureRel(
			ctCollection, data, layoutPageTemplateStructureRel);

		_runUpgrade();

		_assertLayoutPageTemplateStructureRel(
			ctCollection, data, layoutPageTemplateStructureRel);
	}

	private void _testUpgradeWithCTCollectionDuplicateDraftSegmentsExperience()
		throws Exception {

		_addLayout();

		CTCollection ctCollection = _addCTCollection();
		long duplicateSegmentsExperienceId = RandomTestUtil.nextLong();

		_db.runSQL(
			StringBundler.concat(
				"insert into SegmentsExperience (mvccVersion, ctCollectionId, ",
				"uuid_, externalReferenceCode, segmentsExperienceId, groupId, ",
				"companyId, userId, userName, createDate, modifiedDate, ",
				"segmentsEntryERC, segmentsEntryScopeERC, ",
				"segmentsExperienceKey, plid, name, priority, active_, ",
				"typeSettings, lastPublishDate) select mvccVersion, ",
				ctCollection.getCtCollectionId(), ", '",
				RandomTestUtil.randomString(), "', '",
				RandomTestUtil.randomString(), "', ",
				duplicateSegmentsExperienceId,
				", groupId, companyId, userId, userName, createDate, ",
				"modifiedDate, segmentsEntryERC, segmentsEntryScopeERC, ",
				"segmentsExperienceKey, plid, name, priority, active_, ",
				"typeSettings, lastPublishDate from SegmentsExperience where ",
				"ctCollectionId = 0 and segmentsExperienceId = ",
				_draftSegmentsExperienceId2));

		String name = RandomTestUtil.randomString();

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			_updateSegmentsExperience(name, _publishedSegmentsExperienceId2);

			_fragmentEntryLink2 = _updateSegmentsExperienceId(
				_fragmentEntryLink2, duplicateSegmentsExperienceId);
			_layoutPageTemplateStructureRel2 = _updateSegmentsExperienceId(
				_layoutPageTemplateStructureRel2,
				duplicateSegmentsExperienceId);
		}

		_runUpgrade();

		_assertDraftSegmentsExperience(
			ctCollection, duplicateSegmentsExperienceId, name);

		_runUpgrade();

		_assertDraftSegmentsExperience(
			ctCollection, duplicateSegmentsExperienceId, name);
	}

	private void _testUpgradeWithCTCollectionDuplicateSegmentsExperiencePriority()
		throws Exception {

		_addLayout();

		CTCollection ctCollection = _addCTCollection();
		String name = RandomTestUtil.randomString();

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			SegmentsExperience segmentsExperience =
				SegmentsTestUtil.addSegmentsExperience(
					_group.getGroupId(), _layout.getPlid());

			_segmentsExperienceLocalService.updateSegmentsExperiencePriority(
				TestPropsValues.getUserId(), _publishedSegmentsExperienceId2,
				segmentsExperience.getPriority());

			_updateSegmentsExperience(name, _publishedSegmentsExperienceId2);

			Layout draftLayout = _layout.fetchDraftLayout();

			SegmentsTestUtil.addSegmentsExperience(
				_group.getGroupId(), draftLayout.getPlid());
		}

		_runUpgrade();

		_assertDraftSegmentsExperience(ctCollection, name);
		_assertDraftSegmentsExperiencePriority(ctCollection, -3);

		_runUpgrade();

		_assertDraftSegmentsExperience(ctCollection, name);
		_assertDraftSegmentsExperiencePriority(ctCollection, -3);
	}

	private void _testUpgradeWithCTCollectionModifiedSegmentsExperience()
		throws Exception {

		_addLayout();

		CTCollection ctCollection = _addCTCollection();
		String name = RandomTestUtil.randomString();

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			_updateSegmentsExperience(name, _publishedSegmentsExperienceId2);

			_updateSegmentsExperienceIds();
		}

		_runUpgrade();

		_assertDraftSegmentsExperience(ctCollection, name);

		_runUpgrade();

		_assertDraftSegmentsExperience(ctCollection, name);
	}

	private void _testUpgradeWithCTCollectionSegmentsExperienceWithoutCTEntry()
		throws Exception {

		_addLayout();

		SegmentsExperience segmentsExperience1 =
			_addSegmentsExperienceWithoutCTEntry(
				WorkflowConstants.STATUS_DRAFT);
		SegmentsExperience segmentsExperience2 =
			_addSegmentsExperienceWithoutCTEntry(
				WorkflowConstants.STATUS_EXPIRED);
		SegmentsExperience segmentsExperience3 =
			_addSegmentsExperienceWithoutCTEntry(
				WorkflowConstants.STATUS_SCHEDULED);
		SegmentsExperience segmentsExperience4 =
			_addSegmentsExperienceWithoutCTEntry(
				WorkflowConstants.STATUS_APPROVED);

		_runUpgrade();

		_assertSegmentsExperiences(
			segmentsExperience1, segmentsExperience2, segmentsExperience3,
			segmentsExperience4);

		_runUpgrade();

		_assertSegmentsExperiences(
			segmentsExperience1, segmentsExperience2, segmentsExperience3,
			segmentsExperience4);

		_db.runSQL(
			"delete from SegmentsExperience where ctCollectionId = " +
				segmentsExperience4.getCtCollectionId());
	}

	private void _testUpgradeWithClassPKColumns() throws Exception {
		_addLayout();

		CTCollection ctCollection = _addCTCollection();

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			_updateSegmentsExperienceIds();
		}

		try (Connection connection = DataAccess.getConnection()) {
			try {
				_db.alterColumnName(
					connection, "FragmentEntryLink", "plid", "plid2 LONG");
				_db.alterColumnName(
					connection, "LayoutPageTemplateStructure", "plid",
					"classPK LONG");

				_runUpgrade();
				_runUpgrade();
			}
			finally {
				_db.alterColumnName(
					connection, "FragmentEntryLink", "plid2", "plid LONG");
				_db.alterColumnName(
					connection, "LayoutPageTemplateStructure", "classPK",
					"plid LONG");
			}
		}

		_assertDraftSegmentsExperienceIds(ctCollection);
	}

	private void _testUpgradeWithoutCTCollectionIdAndSegmentsExperienceIdColumns()
		throws Exception {

		_addLayout();

		_updateSegmentsExperienceIds();

		try (Connection connection = DataAccess.getConnection()) {
			try {
				_db.alterColumnName(
					connection, "FragmentEntryLink", "ctCollectionId",
					"ctCollectionId2 LONG default 0 not null");
				_db.alterColumnName(
					connection, "FragmentEntryLink", "segmentsExperienceId",
					"segmentsExperienceId2 LONG");
				_db.alterColumnName(
					connection, "LayoutPageTemplateStructure", "plid",
					"classPK LONG");
				_db.alterColumnName(
					connection, "LayoutPageTemplateStructureRel",
					"ctCollectionId",
					"ctCollectionId2 LONG default 0 not null");

				_runUpgrade();
				_runUpgrade();
			}
			finally {
				_db.alterColumnName(
					connection, "FragmentEntryLink", "ctCollectionId2",
					"ctCollectionId LONG default 0 not null");
				_db.alterColumnName(
					connection, "FragmentEntryLink", "segmentsExperienceId2",
					"segmentsExperienceId LONG");
				_db.alterColumnName(
					connection, "LayoutPageTemplateStructure", "classPK",
					"plid LONG");
				_db.alterColumnName(
					connection, "LayoutPageTemplateStructureRel",
					"ctCollectionId2",
					"ctCollectionId LONG default 0 not null");
			}
		}

		_assertSegmentsExperienceId(
			_publishedSegmentsExperienceId1, _fragmentEntryLink1,
			_layoutPageTemplateStructureRel1);
	}

	private void _updateSegmentsExperience(
			String name, long segmentsExperienceId)
		throws Exception {

		SegmentsExperience segmentsExperience =
			_segmentsExperienceLocalService.getSegmentsExperience(
				segmentsExperienceId);

		segmentsExperience.setName(name, LocaleUtil.getSiteDefault());

		_segmentsExperienceLocalService.updateSegmentsExperience(
			segmentsExperience);
	}

	private FragmentEntryLink _updateSegmentsExperienceId(
		FragmentEntryLink fragmentEntryLink, long segmentsExperienceId) {

		fragmentEntryLink.setSegmentsExperienceId(segmentsExperienceId);

		return _fragmentEntryLinkLocalService.updateFragmentEntryLink(
			fragmentEntryLink);
	}

	private LayoutPageTemplateStructureRel _updateSegmentsExperienceId(
		LayoutPageTemplateStructureRel layoutPageTemplateStructureRel,
		long segmentsExperienceId) {

		layoutPageTemplateStructureRel.setSegmentsExperienceId(
			segmentsExperienceId);

		return _layoutPageTemplateStructureRelLocalService.
			updateLayoutPageTemplateStructureRel(
				layoutPageTemplateStructureRel);
	}

	private void _updateSegmentsExperienceIds() {
		_fragmentEntryLink1 = _updateSegmentsExperienceId(
			_fragmentEntryLink1, _publishedSegmentsExperienceId1);
		_fragmentEntryLink2 = _updateSegmentsExperienceId(
			_fragmentEntryLink2, _publishedSegmentsExperienceId2);
		_layoutPageTemplateStructureRel1 = _updateSegmentsExperienceId(
			_layoutPageTemplateStructureRel1, _publishedSegmentsExperienceId1);
		_layoutPageTemplateStructureRel2 = _updateSegmentsExperienceId(
			_layoutPageTemplateStructureRel2, _publishedSegmentsExperienceId2);
	}

	@Inject
	private CTCollectionLocalService _ctCollectionLocalService;

	@Inject
	private CTEntryLocalService _ctEntryLocalService;

	private final DB _db = DBManagerUtil.getDB();
	private long _draftSegmentsExperienceId1;
	private long _draftSegmentsExperienceId2;

	@Inject
	private EntityCache _entityCache;

	private FragmentEntryLink _fragmentEntryLink1;
	private FragmentEntryLink _fragmentEntryLink2;

	@Inject
	private FragmentEntryLinkLocalService _fragmentEntryLinkLocalService;

	private Group _group;
	private Layout _layout;

	@Inject
	private LayoutPageTemplateStructureLocalService
		_layoutPageTemplateStructureLocalService;

	private LayoutPageTemplateStructureRel _layoutPageTemplateStructureRel1;
	private LayoutPageTemplateStructureRel _layoutPageTemplateStructureRel2;

	@Inject
	private LayoutPageTemplateStructureRelLocalService
		_layoutPageTemplateStructureRelLocalService;

	@Inject
	private MultiVMPool _multiVMPool;

	private long _publishedSegmentsExperienceId1;
	private long _publishedSegmentsExperienceId2;

	@Inject
	private SegmentsExperienceLocalService _segmentsExperienceLocalService;

	@Inject(
		filter = "(&(component.name=com.liferay.segments.internal.upgrade.registry.SegmentsServiceUpgradeStepRegistrator))"
	)
	private UpgradeStepRegistrator _upgradeStepRegistrator;

}