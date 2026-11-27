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
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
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

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.junit.AfterClass;
import org.junit.Assert;
import org.junit.Before;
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

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();

		_publishedLayout = LayoutTestUtil.addTypeContentLayout(_group);

		_draftLayout = _publishedLayout.fetchDraftLayout();

		try {
			ServiceContextThreadLocal.pushServiceContext(
				ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

			ContentLayoutTestUtil.addFragmentEntryLinkToLayout(
				"{}", _draftLayout,
				_segmentsExperienceLocalService.
					fetchDefaultSegmentsExperienceId(_draftLayout.getPlid()));

			SegmentsExperience segmentsExperience =
				SegmentsTestUtil.addSegmentsExperience(
					_group.getGroupId(), _draftLayout.getPlid());

			ContentLayoutTestUtil.addFragmentEntryLinkToLayout(
				"{}", _draftLayout,
				segmentsExperience.getSegmentsExperienceId());

			ContentLayoutTestUtil.publishLayout(_draftLayout, _publishedLayout);
		}
		finally {
			ServiceContextThreadLocal.popServiceContext();
		}
	}

	@Test
	@TestInfo("LPD-54314")
	public void testUpgrade() throws Exception {
		_deleteSegmentsExperiences();

		SegmentsExperience segmentsExperience =
			_segmentsExperienceLocalService.addSegmentsExperience(
				null, TestPropsValues.getUserId(), _group.getGroupId(), null,
				null, SegmentsExperienceConstants.KEY_DEFAULT,
				RandomTestUtil.randomLong(),
				RandomTestUtil.randomLocaleStringMap(), 0, true,
				new UnicodeProperties(true),
				ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		runUpgrade();

		_assertSegmentsExperiences();

		Assert.assertNotNull(
			_segmentsExperienceLocalService.getSegmentsExperience(
				segmentsExperience.getSegmentsExperienceId()));
	}

	@Test
	@TestInfo("LPD-113912")
	public void testUpgradeWithCTCollectionDraftLayout() throws Exception {
		_deleteSegmentsExperiences();

		CTCollection ctCollection = _addCTCollection();

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			_updateFragmentEntryLinks();
			_updateLayoutPageTemplateStructureRels();
		}

		runUpgrade();

		_assertSegmentsExperiences(ctCollection);

		runUpgrade();

		_assertSegmentsExperiences(ctCollection);
	}

	@Test
	public void testUpgradeWithClassPKColumns() throws Exception {
		_deleteSegmentsExperiences();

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

		_assertSegmentsExperiences();
	}

	@Test
	@TestInfo("LPD-111365")
	public void testUpgradeWithDraftLayoutSegmentsExperiences()
		throws Exception {

		_updateFragmentEntryLinks();
		_updateLayoutPageTemplateStructureRels();

		runUpgrade();

		_assertSegmentsExperiences();

		runUpgrade();

		_assertSegmentsExperiences();
	}

	@Test
	public void testUpgradeWithFragmentEntryLinkClassPKColumn()
		throws Exception {

		_deleteSegmentsExperiences();

		try {
			_db.alterColumnName(
				_connection, "FragmentEntryLink", "plid", "plid2");

			runUpgrade();
		}
		finally {
			_db.alterColumnName(
				_connection, "FragmentEntryLink", "plid2", "plid");
		}

		_assertSegmentsExperiences();
	}

	@Test
	public void testUpgradeWithLayoutPageTemplateStructureClassPKColumn()
		throws Exception {

		_deleteSegmentsExperiences();

		try {
			_db.alterColumnName(
				_connection, "LayoutPageTemplateStructure", "plid", "classPK");

			runUpgrade();
		}
		finally {
			_db.alterColumnName(
				_connection, "LayoutPageTemplateStructure", "classPK", "plid");
		}

		_assertSegmentsExperiences();
	}

	@Test
	@TestInfo("LPD-113912")
	public void testUpgradeWithMultipleCTCollections() throws Exception {
		_deleteSegmentsExperiences();

		CTCollection ctCollection1 = _addCTCollection();

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection1.getCtCollectionId())) {

			for (SegmentsExperience segmentsExperience :
					_segmentsExperienceLocalService.getSegmentsExperiences(
						_group.getGroupId(), _publishedLayout.getPlid())) {

				updateCTModel(segmentsExperience);

				SegmentsExperience draftSegmentsExperience =
					(SegmentsExperience)segmentsExperience.clone();

				draftSegmentsExperience.setUuid(PortalUUIDUtil.generate());
				draftSegmentsExperience.setExternalReferenceCode(
					PortalUUIDUtil.generate());
				draftSegmentsExperience.setSegmentsExperienceId(
					RandomTestUtil.nextLong());
				draftSegmentsExperience.setPlid(_draftLayout.getPlid());
				draftSegmentsExperience.setNew(true);

				_segmentsExperienceLocalService.addSegmentsExperience(
					draftSegmentsExperience);
			}
		}

		CTCollection ctCollection2 = _addCTCollection();

		_updateCTModels(ctCollection2);

		runUpgrade();

		_assertSegmentsExperiences(ctCollection2);

		runUpgrade();

		_assertSegmentsExperiences(ctCollection2);
	}

	@Test
	@TestInfo("LPD-113912")
	public void testUpgradeWithMultipleCTCollectionsWithoutProductionSegmentsExperiences()
		throws Exception {

		_deleteSegmentsExperiences();

		CTCollection ctCollection1 = _addCTCollection();

		_updateCTModels(ctCollection1);

		CTCollection ctCollection2 = _addCTCollection();

		_updateCTModels(ctCollection2);

		_deleteSegmentsExperiences(
			_segmentsExperienceLocalService.getSegmentsExperiences(
				_group.getGroupId(), _publishedLayout.getPlid()));

		runUpgrade();

		_assertDraftSegmentsExperienceIds(ctCollection1);
		_assertDraftSegmentsExperienceIds(ctCollection2);

		runUpgrade();

		_assertDraftSegmentsExperienceIds(ctCollection1);
		_assertDraftSegmentsExperienceIds(ctCollection2);
	}

	@Test
	public void testUpgradeWithoutCtCollectionIdAndSegmentsExperienceIdColumns()
		throws Exception {

		_deleteSegmentsExperiences();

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

		_assertSegmentsExperiences(0);
	}

	@Test
	public void testUpgradeWithoutCtCollectionIdColumns() throws Exception {
		_deleteSegmentsExperiences();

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

		_assertSegmentsExperiences();
	}

	@Override
	protected CTModel<?> addCTModel() throws Exception {
		return SegmentsTestUtil.addSegmentsExperience(
			_group.getGroupId(), SegmentsExperienceConstants.KEY_DEFAULT, null,
			_draftLayout.getPlid());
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

	private CTCollection _addCTCollection() throws Exception {
		CTCollection ctCollection = _ctCollectionLocalService.addCTCollection(
			null, _group.getCompanyId(), TestPropsValues.getUserId(), 0,
			RandomTestUtil.randomString(), RandomTestUtil.randomString());

		_ctCollections.add(ctCollection);

		return ctCollection;
	}

	private void _assertDraftSegmentsExperienceIds(CTCollection ctCollection)
		throws Exception {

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
				ctCollection.getCtCollectionId(), _draftLayout.getPlid(),
				_draftLayout.getPlid()));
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
				ctCollection.getCtCollectionId(), _draftLayout.getPlid()));
	}

	private void _assertFragmentEntryLinks(
		int expectedCount, List<SegmentsExperience> segmentsExperiences) {

		for (SegmentsExperience segmentsExperience : segmentsExperiences) {
			List<FragmentEntryLink> fragmentEntryLinks =
				_fragmentEntryLinkLocalService.
					getFragmentEntryLinksBySegmentsExperienceId(
						_group.getGroupId(),
						segmentsExperience.getSegmentsExperienceId(),
						_draftLayout.getPlid());

			Assert.assertEquals(
				fragmentEntryLinks.toString(), expectedCount,
				fragmentEntryLinks.size());
		}
	}

	private void _assertLayoutPageTemplateStructureRels(long expectedPlid) {
		LayoutPageTemplateStructure layoutPageTemplateStructure =
			_layoutPageTemplateStructureLocalService.
				fetchLayoutPageTemplateStructure(
					_group.getGroupId(), _draftLayout.getPlid());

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

	private void _assertSegmentsExperiences() {
		_assertSegmentsExperiences(1);
	}

	private void _assertSegmentsExperiences(CTCollection ctCollection) {
		_assertSegmentsExperiences();

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			_assertSegmentsExperiences();
		}
	}

	private void _assertSegmentsExperiences(
		int fragmentEntryLinksExpectedCount) {

		List<SegmentsExperience> segmentsExperiences =
			_segmentsExperienceLocalService.getSegmentsExperiences(
				_group.getGroupId(), _draftLayout.getPlid());

		_assertFragmentEntryLinks(
			fragmentEntryLinksExpectedCount, segmentsExperiences);

		_assertLayoutPageTemplateStructureRels(_draftLayout.getPlid());
		_assertSegmentsExperiences(2, segmentsExperiences);
	}

	private void _assertSegmentsExperiences(
		int expectedCount, List<SegmentsExperience> segmentsExperiences) {

		Assert.assertEquals(
			segmentsExperiences.toString(), expectedCount,
			segmentsExperiences.size());

		for (SegmentsExperience segmentsExperience : segmentsExperiences) {
			Assert.assertNotNull(
				_segmentsExperienceLocalService.fetchSegmentsExperience(
					_group.getGroupId(),
					segmentsExperience.getSegmentsExperienceKey(),
					_publishedLayout.getPlid()));
		}
	}

	private void _deleteSegmentsExperiences() throws Exception {
		_updateFragmentEntryLinks();
		_updateLayoutPageTemplateStructureRels();

		List<SegmentsExperience> segmentsExperiences =
			_segmentsExperienceLocalService.getSegmentsExperiences(
				_group.getGroupId(), _draftLayout.getPlid());

		_deleteSegmentsExperiences(segmentsExperiences);

		_assertFragmentEntryLinks(0, segmentsExperiences);

		_assertLayoutPageTemplateStructureRels(_publishedLayout.getPlid());
		_assertSegmentsExperiences(0, Collections.emptyList());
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
		long plid, long segmentsExperienceId) {

		SegmentsExperience draftSegmentsExperience =
			_segmentsExperienceLocalService.fetchSegmentsExperience(
				segmentsExperienceId);

		SegmentsExperience publishedSegmentsExperience =
			_segmentsExperienceLocalService.fetchSegmentsExperience(
				_group.getGroupId(),
				draftSegmentsExperience.getSegmentsExperienceKey(), plid);

		return publishedSegmentsExperience.getSegmentsExperienceId();
	}

	private void _updateCTModels(CTCollection ctCollection) throws Exception {
		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			_updateFragmentEntryLinks();
			_updateLayoutPageTemplateStructureRels();
			_updateSegmentsExperiences();
		}
	}

	private void _updateFragmentEntryLinks() {
		for (FragmentEntryLink fragmentEntryLink :
				_fragmentEntryLinkLocalService.getFragmentEntryLinksByPlid(
					_group.getGroupId(), _draftLayout.getPlid())) {

			fragmentEntryLink.setSegmentsExperienceId(
				_getPublishedSegmentsExperienceId(
					_publishedLayout.getPlid(),
					fragmentEntryLink.getSegmentsExperienceId()));

			_fragmentEntryLinkLocalService.updateFragmentEntryLink(
				fragmentEntryLink);
		}
	}

	private void _updateLayoutPageTemplateStructureRels() {
		LayoutPageTemplateStructure layoutPageTemplateStructure =
			_layoutPageTemplateStructureLocalService.
				fetchLayoutPageTemplateStructure(
					_group.getGroupId(), _draftLayout.getPlid());

		for (LayoutPageTemplateStructureRel layoutPageTemplateStructureRel :
				_layoutPageTemplateStructureRelLocalService.
					getLayoutPageTemplateStructureRels(
						layoutPageTemplateStructure.
							getLayoutPageTemplateStructureId())) {

			layoutPageTemplateStructureRel.setSegmentsExperienceId(
				_getPublishedSegmentsExperienceId(
					_publishedLayout.getPlid(),
					layoutPageTemplateStructureRel.getSegmentsExperienceId()));

			_layoutPageTemplateStructureRelLocalService.
				updateLayoutPageTemplateStructureRel(
					layoutPageTemplateStructureRel);
		}
	}

	private void _updateSegmentsExperiences() throws Exception {
		for (SegmentsExperience segmentsExperience :
				_segmentsExperienceLocalService.getSegmentsExperiences(
					_group.getGroupId(), _publishedLayout.getPlid())) {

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

	@DeleteAfterTestRun
	private final List<CTCollection> _ctCollections = new ArrayList<>();

	private Layout _draftLayout;

	@Inject
	private FragmentEntryLinkLocalService _fragmentEntryLinkLocalService;

	@DeleteAfterTestRun
	private Group _group;

	@Inject
	private LayoutPageTemplateStructureLocalService
		_layoutPageTemplateStructureLocalService;

	@Inject
	private LayoutPageTemplateStructureRelLocalService
		_layoutPageTemplateStructureRelLocalService;

	@Inject
	private MultiVMPool _multiVMPool;

	private Layout _publishedLayout;

	@Inject
	private ResourceLocalService _resourceLocalService;

	@Inject
	private SegmentsExperienceLocalService _segmentsExperienceLocalService;

	@Inject(
		filter = "(&(component.name=com.liferay.segments.internal.upgrade.registry.SegmentsServiceUpgradeStepRegistrator))"
	)
	private UpgradeStepRegistrator _upgradeStepRegistrator;

}