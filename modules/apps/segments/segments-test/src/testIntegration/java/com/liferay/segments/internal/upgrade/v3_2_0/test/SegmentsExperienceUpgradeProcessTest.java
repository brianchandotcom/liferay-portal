/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.segments.internal.upgrade.v3_2_0.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.change.tracking.model.CTCollection;
import com.liferay.change.tracking.service.CTCollectionLocalService;
import com.liferay.change.tracking.test.util.BaseCTUpgradeProcessTestCase;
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
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.change.tracking.CTModel;
import com.liferay.portal.kernel.service.ResourceLocalService;
import com.liferay.portal.kernel.service.ServiceContextThreadLocal;
import com.liferay.portal.kernel.service.change.tracking.CTService;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.upgrade.UpgradeProcess;
import com.liferay.portal.kernel.util.UnicodeProperties;
import com.liferay.portal.kernel.uuid.PortalUUIDUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.portal.upgrade.registry.UpgradeStepRegistrator;
import com.liferay.portal.upgrade.test.util.UpgradeTestUtil;
import com.liferay.segments.constants.SegmentsExperienceConstants;
import com.liferay.segments.model.SegmentsExperience;
import com.liferay.segments.service.SegmentsExperienceLocalService;
import com.liferay.segments.test.util.SegmentsTestUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

import java.util.List;

import org.junit.AfterClass;
import org.junit.Assert;
import org.junit.BeforeClass;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Eudaldo Alonso
 */
@RunWith(Arquillian.class)
public class SegmentsExperienceUpgradeProcessTest
	extends BaseCTUpgradeProcessTestCase {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@BeforeClass
	public static void setUpClass() throws Exception {
		_connection = DataAccess.getConnection();
		_db = DBManagerUtil.getDB();

		_db.alterTableAddColumn(
			_connection, "SegmentsExperience", "segmentsEntryId", "LONG");
	}

	@AfterClass
	public static void tearDownClass() throws Exception {
		_db.alterTableDropColumn(
			_connection, "SegmentsExperience", "segmentsEntryId");

		DataAccess.cleanUp(_connection);
	}

	@Test
	@TestInfo({"LPD-54314", "LPD-111365", "LPD-113912"})
	public void testUpgrade() throws Exception {
		_testUpgradeWithCTCollectionDraftLayout();
		_testUpgradeWithClassPKColumns();
		_testUpgradeWithDraftLayoutSegmentsExperiences();
		_testUpgradeWithFragmentEntryLinkClassPKColumn();
		_testUpgradeWithLayoutPageTemplateStructureClassPKColumn();
		_testUpgradeWithMultipleCTCollections();
		_testUpgradeWithMultipleCTCollectionsWithoutProductionSegmentsExperiences();
		_testUpgradeWithSegmentsExperienceWithoutLayout();
		_testUpgradeWithoutCTCollectionIdAndSegmentsExperienceIdColumns();
		_testUpgradeWithoutCTCollectionIdColumns();
	}

	@Override
	protected CTModel<?> addCTModel() throws Exception {
		Layout layout = _addLayout();

		Layout draftLayout = layout.fetchDraftLayout();

		return SegmentsTestUtil.addSegmentsExperience(
			layout.getGroupId(), SegmentsExperienceConstants.KEY_DEFAULT, null,
			draftLayout.getPlid());
	}

	@Override
	protected void deleteCTModel(long primaryKey) throws Exception {
		_segmentsExperienceLocalService.deleteSegmentsExperience(primaryKey);
	}

	@Override
	protected CTService<?> getCTService() {
		return _segmentsExperienceLocalService;
	}

	@Override
	protected void runUpgrade() throws Exception {
		UpgradeProcess upgradeProcess = UpgradeTestUtil.getUpgradeStep(
			_upgradeStepRegistrator, _CLASS_NAME);

		upgradeProcess.upgrade();

		_multiVMPool.clear();
	}

	@Override
	protected CTModel<?> updateCTModel(CTModel<?> ctModel) throws Exception {
		SegmentsExperience segmentsExperience = (SegmentsExperience)ctModel;

		segmentsExperience.setName(RandomTestUtil.randomString());

		return _segmentsExperienceLocalService.updateSegmentsExperience(
			segmentsExperience);
	}

	private CTCollection _addCTCollection(Layout layout) throws Exception {
		return _ctCollectionLocalService.addCTCollection(
			null, layout.getCompanyId(), TestPropsValues.getUserId(), 0,
			RandomTestUtil.randomString(), RandomTestUtil.randomString());
	}

	private Layout _addLayout() throws Exception {
		Group group = GroupTestUtil.addGroup();

		Layout layout = LayoutTestUtil.addTypeContentLayout(group);

		Layout draftLayout = layout.fetchDraftLayout();

		try {
			ServiceContextThreadLocal.pushServiceContext(
				ServiceContextTestUtil.getServiceContext(group.getGroupId()));

			ContentLayoutTestUtil.addFragmentEntryLinkToLayout(
				"{}", draftLayout,
				_segmentsExperienceLocalService.
					fetchDefaultSegmentsExperienceId(draftLayout.getPlid()));

			SegmentsExperience segmentsExperience =
				SegmentsTestUtil.addSegmentsExperience(
					group.getGroupId(), draftLayout.getPlid());

			ContentLayoutTestUtil.addFragmentEntryLinkToLayout(
				"{}", draftLayout,
				segmentsExperience.getSegmentsExperienceId());

			ContentLayoutTestUtil.publishLayout(draftLayout, layout);
		}
		finally {
			ServiceContextThreadLocal.popServiceContext();
		}

		return layout;
	}

	private void _assertDraftSegmentsExperienceIds(
			CTCollection ctCollection, Layout layout)
		throws Exception {

		Layout draftLayout = layout.fetchDraftLayout();

		Assert.assertEquals(
			2,
			_getCount(
				StringBundler.concat(
					"select count(*) from FragmentEntryLink inner join ",
					"SegmentsExperience on SegmentsExperience.ctCollectionId ",
					"= FragmentEntryLink.ctCollectionId and ",
					"SegmentsExperience.segmentsExperienceId = ",
					"FragmentEntryLink.segmentsExperienceId where ",
					"FragmentEntryLink.ctCollectionId = ? and ",
					"FragmentEntryLink.plid = ? and SegmentsExperience.plid = ",
					"?"),
				ctCollection.getCtCollectionId(), draftLayout.getPlid(),
				draftLayout.getPlid()));
		Assert.assertEquals(
			2,
			_getCount(
				StringBundler.concat(
					"select count(*) from LayoutPageTemplateStructureRel ",
					"inner join SegmentsExperience on ",
					"SegmentsExperience.ctCollectionId = ",
					"LayoutPageTemplateStructureRel.ctCollectionId and ",
					"SegmentsExperience.segmentsExperienceId = ",
					"LayoutPageTemplateStructureRel.segmentsExperienceId ",
					"where LayoutPageTemplateStructureRel.ctCollectionId = ? ",
					"and SegmentsExperience.plid = ?"),
				ctCollection.getCtCollectionId(), draftLayout.getPlid()));
	}

	private void _assertFragmentEntryLinks(
		int expectedCount, Layout layout,
		List<SegmentsExperience> segmentsExperiences) {

		Layout draftLayout = layout.fetchDraftLayout();

		for (SegmentsExperience segmentsExperience : segmentsExperiences) {
			List<FragmentEntryLink> fragmentEntryLinks =
				_fragmentEntryLinkLocalService.
					getFragmentEntryLinksBySegmentsExperienceId(
						layout.getGroupId(),
						segmentsExperience.getSegmentsExperienceId(),
						draftLayout.getPlid());

			Assert.assertEquals(
				fragmentEntryLinks.toString(), expectedCount,
				fragmentEntryLinks.size());
		}
	}

	private void _assertLayoutPageTemplateStructureRels(
		long expectedPlid, Layout layout) {

		Layout draftLayout = layout.fetchDraftLayout();

		LayoutPageTemplateStructure layoutPageTemplateStructure =
			_layoutPageTemplateStructureLocalService.
				fetchLayoutPageTemplateStructure(
					layout.getGroupId(), draftLayout.getPlid());

		for (LayoutPageTemplateStructureRel layoutPageTemplateStructureRel :
				_layoutPageTemplateStructureRelLocalService.
					getLayoutPageTemplateStructureRels(
						layoutPageTemplateStructure.
							getLayoutPageTemplateStructureId())) {

			SegmentsExperience segmentsExperience =
				_segmentsExperienceLocalService.fetchSegmentsExperience(
					layoutPageTemplateStructureRel.getSegmentsExperienceId());

			Assert.assertEquals(expectedPlid, segmentsExperience.getPlid());
		}
	}

	private void _assertSegmentsExperiences(
		CTCollection ctCollection, Layout layout) {

		_assertSegmentsExperiences(1, layout);

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			_assertSegmentsExperiences(1, layout);
		}
	}

	private void _assertSegmentsExperiences(
		int fragmentEntryLinksExpectedCount, Layout layout) {

		Layout draftLayout = layout.fetchDraftLayout();

		List<SegmentsExperience> segmentsExperiences =
			_segmentsExperienceLocalService.getSegmentsExperiences(
				layout.getGroupId(), draftLayout.getPlid());

		_assertFragmentEntryLinks(
			fragmentEntryLinksExpectedCount, layout, segmentsExperiences);

		_assertLayoutPageTemplateStructureRels(draftLayout.getPlid(), layout);
		_assertSegmentsExperiences(2, layout, segmentsExperiences);
	}

	private void _assertSegmentsExperiences(
		int expectedCount, Layout layout,
		List<SegmentsExperience> segmentsExperiences) {

		Assert.assertEquals(
			segmentsExperiences.toString(), expectedCount,
			segmentsExperiences.size());

		for (SegmentsExperience segmentsExperience : segmentsExperiences) {
			Assert.assertNotNull(
				_segmentsExperienceLocalService.fetchSegmentsExperience(
					layout.getGroupId(),
					segmentsExperience.getSegmentsExperienceKey(),
					layout.getPlid()));
		}
	}

	private void _deleteSegmentsExperiences(Layout layout) throws Exception {
		_updateFragmentEntryLinks(layout);
		_updateLayoutPageTemplateStructureRels(layout);

		Layout draftLayout = layout.fetchDraftLayout();

		List<SegmentsExperience> segmentsExperiences =
			_segmentsExperienceLocalService.getSegmentsExperiences(
				layout.getGroupId(), draftLayout.getPlid());

		_deleteSegmentsExperiences(segmentsExperiences);

		_assertFragmentEntryLinks(0, layout, segmentsExperiences);

		_assertLayoutPageTemplateStructureRels(layout.getPlid(), layout);
	}

	private void _deleteSegmentsExperiences(
			List<SegmentsExperience> segmentsExperiences)
		throws Exception {

		for (SegmentsExperience segmentsExperience : segmentsExperiences) {
			_resourceLocalService.deleteResource(
				segmentsExperience, ResourceConstants.SCOPE_INDIVIDUAL);

			_db.runSQL(
				"delete from SegmentsExperience where ctCollectionId = 0 and " +
					"segmentsExperienceId = " +
						segmentsExperience.getSegmentsExperienceId());
		}

		_multiVMPool.clear();
	}

	private int _getCount(String sql, long... values) throws Exception {
		try (PreparedStatement preparedStatement = _connection.prepareStatement(
				sql)) {

			for (int i = 0; i < values.length; i++) {
				preparedStatement.setLong(i + 1, values[i]);
			}

			try (ResultSet resultSet = preparedStatement.executeQuery()) {
				resultSet.next();

				return resultSet.getInt(1);
			}
		}
	}

	private long _getPublishedSegmentsExperienceId(
		Layout layout, long segmentsExperienceId) {

		SegmentsExperience draftSegmentsExperience =
			_segmentsExperienceLocalService.fetchSegmentsExperience(
				segmentsExperienceId);

		SegmentsExperience publishedSegmentsExperience =
			_segmentsExperienceLocalService.fetchSegmentsExperience(
				layout.getGroupId(),
				draftSegmentsExperience.getSegmentsExperienceKey(),
				layout.getPlid());

		return publishedSegmentsExperience.getSegmentsExperienceId();
	}

	private void _testUpgradeWithCTCollectionDraftLayout() throws Exception {
		Layout layout = _addLayout();

		_deleteSegmentsExperiences(layout);

		CTCollection ctCollection = _addCTCollection(layout);

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			_updateFragmentEntryLinks(layout);
			_updateLayoutPageTemplateStructureRels(layout);
		}

		runUpgrade();

		_assertSegmentsExperiences(ctCollection, layout);

		runUpgrade();

		_assertSegmentsExperiences(ctCollection, layout);

		_ctCollectionLocalService.deleteCTCollection(ctCollection);
	}

	private void _testUpgradeWithClassPKColumns() throws Exception {
		Layout layout = _addLayout();

		_deleteSegmentsExperiences(layout);

		try {
			_db.alterColumnName(
				_connection, "LayoutPageTemplateStructure", "plid", "classPK");
			_db.alterColumnName(
				_connection, "FragmentEntryLink", "plid", "plid2");

			runUpgrade();
		}
		finally {
			_db.alterColumnName(
				_connection, "LayoutPageTemplateStructure", "classPK", "plid");
			_db.alterColumnName(
				_connection, "FragmentEntryLink", "plid2", "plid");
		}

		_assertSegmentsExperiences(1, layout);
	}

	private void _testUpgradeWithDraftLayoutSegmentsExperiences()
		throws Exception {

		Layout layout = _addLayout();

		_updateFragmentEntryLinks(layout);
		_updateLayoutPageTemplateStructureRels(layout);

		runUpgrade();

		_assertSegmentsExperiences(1, layout);

		runUpgrade();

		_assertSegmentsExperiences(1, layout);
	}

	private void _testUpgradeWithFragmentEntryLinkClassPKColumn()
		throws Exception {

		Layout layout = _addLayout();

		_deleteSegmentsExperiences(layout);

		try {
			_db.alterColumnName(
				_connection, "FragmentEntryLink", "plid", "plid2");

			runUpgrade();
		}
		finally {
			_db.alterColumnName(
				_connection, "FragmentEntryLink", "plid2", "plid");
		}

		_assertSegmentsExperiences(1, layout);
	}

	private void _testUpgradeWithLayoutPageTemplateStructureClassPKColumn()
		throws Exception {

		Layout layout = _addLayout();

		_deleteSegmentsExperiences(layout);

		try {
			_db.alterColumnName(
				_connection, "LayoutPageTemplateStructure", "plid", "classPK");

			runUpgrade();
		}
		finally {
			_db.alterColumnName(
				_connection, "LayoutPageTemplateStructure", "classPK", "plid");
		}

		_assertSegmentsExperiences(1, layout);
	}

	private void _testUpgradeWithMultipleCTCollections() throws Exception {
		Layout layout = _addLayout();

		_deleteSegmentsExperiences(layout);

		CTCollection ctCollection1 = _addCTCollection(layout);

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection1.getCtCollectionId())) {

			Layout draftLayout = layout.fetchDraftLayout();

			for (SegmentsExperience segmentsExperience :
					_segmentsExperienceLocalService.getSegmentsExperiences(
						layout.getGroupId(), layout.getPlid())) {

				updateCTModel(segmentsExperience);

				SegmentsExperience draftSegmentsExperience =
					(SegmentsExperience)segmentsExperience.clone();

				draftSegmentsExperience.setUuid(PortalUUIDUtil.generate());
				draftSegmentsExperience.setExternalReferenceCode(
					PortalUUIDUtil.generate());
				draftSegmentsExperience.setSegmentsExperienceId(
					RandomTestUtil.nextLong());
				draftSegmentsExperience.setPlid(draftLayout.getPlid());
				draftSegmentsExperience.setNew(true);

				_segmentsExperienceLocalService.addSegmentsExperience(
					draftSegmentsExperience);
			}
		}

		CTCollection ctCollection2 = _addCTCollection(layout);

		_updateCTModels(ctCollection2, layout);

		runUpgrade();

		_assertSegmentsExperiences(ctCollection2, layout);

		runUpgrade();

		_assertSegmentsExperiences(ctCollection2, layout);

		_ctCollectionLocalService.deleteCTCollection(ctCollection1);
		_ctCollectionLocalService.deleteCTCollection(ctCollection2);
	}

	private void _testUpgradeWithMultipleCTCollectionsWithoutProductionSegmentsExperiences()
		throws Exception {

		Layout layout = _addLayout();

		_deleteSegmentsExperiences(layout);

		CTCollection ctCollection1 = _addCTCollection(layout);

		_updateCTModels(ctCollection1, layout);

		CTCollection ctCollection2 = _addCTCollection(layout);

		_updateCTModels(ctCollection2, layout);

		_deleteSegmentsExperiences(
			_segmentsExperienceLocalService.getSegmentsExperiences(
				layout.getGroupId(), layout.getPlid()));

		runUpgrade();

		_assertDraftSegmentsExperienceIds(ctCollection1, layout);
		_assertDraftSegmentsExperienceIds(ctCollection2, layout);

		runUpgrade();

		_assertDraftSegmentsExperienceIds(ctCollection1, layout);
		_assertDraftSegmentsExperienceIds(ctCollection2, layout);

		_ctCollectionLocalService.deleteCTCollection(ctCollection1);
		_ctCollectionLocalService.deleteCTCollection(ctCollection2);
	}

	private void _testUpgradeWithSegmentsExperienceWithoutLayout()
		throws Exception {

		Layout layout = _addLayout();

		_deleteSegmentsExperiences(layout);

		SegmentsExperience segmentsExperience =
			_segmentsExperienceLocalService.addSegmentsExperience(
				null, TestPropsValues.getUserId(), layout.getGroupId(), null,
				null, SegmentsExperienceConstants.KEY_DEFAULT,
				RandomTestUtil.randomLong(),
				RandomTestUtil.randomLocaleStringMap(), 0, true,
				new UnicodeProperties(true),
				ServiceContextTestUtil.getServiceContext(layout.getGroupId()));

		runUpgrade();

		_assertSegmentsExperiences(1, layout);

		Assert.assertNotNull(
			_segmentsExperienceLocalService.getSegmentsExperience(
				segmentsExperience.getSegmentsExperienceId()));
	}

	private void _testUpgradeWithoutCTCollectionIdAndSegmentsExperienceIdColumns()
		throws Exception {

		Layout layout = _addLayout();

		_deleteSegmentsExperiences(layout);

		try {
			_db.alterColumnName(
				_connection, "LayoutPageTemplateStructure", "plid", "classPK");
			_db.alterTableDropColumn(
				_connection, "FragmentEntryLink", "segmentsExperienceId");
			_db.alterTableDropColumn(
				_connection, "LayoutPageTemplateStructureRel",
				"ctCollectionId");

			runUpgrade();
		}
		finally {
			_db.alterColumnName(
				_connection, "LayoutPageTemplateStructure", "classPK", "plid");
			_db.alterTableAddColumn(
				_connection, "FragmentEntryLink", "segmentsExperienceId",
				"LONG");
			_db.alterTableAddColumn(
				_connection, "LayoutPageTemplateStructureRel", "ctCollectionId",
				"LONG default 0 not null");
		}

		_assertSegmentsExperiences(0, layout);
	}

	private void _testUpgradeWithoutCTCollectionIdColumns() throws Exception {
		Layout layout = _addLayout();

		_deleteSegmentsExperiences(layout);

		try {
			_db.alterColumnName(
				_connection, "LayoutPageTemplateStructure", "plid", "classPK");
			_db.alterTableDropColumn(
				_connection, "FragmentEntryLink", "ctCollectionId");
			_db.alterTableDropColumn(
				_connection, "LayoutPageTemplateStructureRel",
				"ctCollectionId");

			runUpgrade();
		}
		finally {
			_db.alterColumnName(
				_connection, "LayoutPageTemplateStructure", "classPK", "plid");
			_db.alterTableAddColumn(
				_connection, "FragmentEntryLink", "ctCollectionId",
				"LONG default 0 not null");
			_db.alterTableAddColumn(
				_connection, "LayoutPageTemplateStructureRel", "ctCollectionId",
				"LONG default 0 not null");
		}

		_assertSegmentsExperiences(1, layout);
	}

	private void _updateCTModels(CTCollection ctCollection, Layout layout)
		throws Exception {

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			_updateFragmentEntryLinks(layout);
			_updateLayoutPageTemplateStructureRels(layout);
			_updateSegmentsExperiences(layout);
		}
	}

	private void _updateFragmentEntryLinks(Layout layout) {
		Layout draftLayout = layout.fetchDraftLayout();

		for (FragmentEntryLink fragmentEntryLink :
				_fragmentEntryLinkLocalService.getFragmentEntryLinksByPlid(
					layout.getGroupId(), draftLayout.getPlid())) {

			fragmentEntryLink.setSegmentsExperienceId(
				_getPublishedSegmentsExperienceId(
					layout, fragmentEntryLink.getSegmentsExperienceId()));

			_fragmentEntryLinkLocalService.updateFragmentEntryLink(
				fragmentEntryLink);
		}
	}

	private void _updateLayoutPageTemplateStructureRels(Layout layout) {
		Layout draftLayout = layout.fetchDraftLayout();

		LayoutPageTemplateStructure layoutPageTemplateStructure =
			_layoutPageTemplateStructureLocalService.
				fetchLayoutPageTemplateStructure(
					layout.getGroupId(), draftLayout.getPlid());

		for (LayoutPageTemplateStructureRel layoutPageTemplateStructureRel :
				_layoutPageTemplateStructureRelLocalService.
					getLayoutPageTemplateStructureRels(
						layoutPageTemplateStructure.
							getLayoutPageTemplateStructureId())) {

			layoutPageTemplateStructureRel.setSegmentsExperienceId(
				_getPublishedSegmentsExperienceId(
					layout,
					layoutPageTemplateStructureRel.getSegmentsExperienceId()));

			_layoutPageTemplateStructureRelLocalService.
				updateLayoutPageTemplateStructureRel(
					layoutPageTemplateStructureRel);
		}
	}

	private void _updateSegmentsExperiences(Layout layout) throws Exception {
		for (SegmentsExperience segmentsExperience :
				_segmentsExperienceLocalService.getSegmentsExperiences(
					layout.getGroupId(), layout.getPlid())) {

			updateCTModel(segmentsExperience);
		}
	}

	private static final String _CLASS_NAME =
		"com.liferay.segments.internal.upgrade.v3_2_0." +
			"SegmentsExperienceUpgradeProcess";

	private static Connection _connection;
	private static DB _db;

	@Inject
	private CTCollectionLocalService _ctCollectionLocalService;

	@Inject
	private FragmentEntryLinkLocalService _fragmentEntryLinkLocalService;

	@Inject
	private LayoutPageTemplateStructureLocalService
		_layoutPageTemplateStructureLocalService;

	@Inject
	private LayoutPageTemplateStructureRelLocalService
		_layoutPageTemplateStructureRelLocalService;

	@Inject
	private MultiVMPool _multiVMPool;

	@Inject
	private ResourceLocalService _resourceLocalService;

	@Inject
	private SegmentsExperienceLocalService _segmentsExperienceLocalService;

	@Inject(
		filter = "(&(component.name=com.liferay.segments.internal.upgrade.registry.SegmentsServiceUpgradeStepRegistrator))"
	)
	private UpgradeStepRegistrator _upgradeStepRegistrator;

}