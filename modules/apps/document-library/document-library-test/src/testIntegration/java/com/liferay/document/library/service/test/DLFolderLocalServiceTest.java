/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.document.library.service.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.asset.kernel.model.AssetEntry;
import com.liferay.asset.kernel.service.AssetEntryLocalService;
import com.liferay.document.library.kernel.exception.NoSuchFolderException;
import com.liferay.document.library.kernel.model.DLFolder;
import com.liferay.document.library.kernel.model.DLFolderConstants;
import com.liferay.document.library.kernel.service.DLAppService;
import com.liferay.document.library.kernel.service.DLFolderLocalService;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Repository;
import com.liferay.portal.kernel.portletfilerepository.PortletFileRepository;
import com.liferay.portal.kernel.repository.model.Folder;
import com.liferay.portal.kernel.service.RepositoryLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.UnicodeProperties;
import com.liferay.portal.repository.liferayrepository.LiferayRepository;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import java.util.ArrayList;
import java.util.List;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Michael C. Han
 */
@RunWith(Arquillian.class)
public class DLFolderLocalServiceTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();
	}

	@Test
	public void testAddFolder() throws Exception {
		_testAddFolderWithMountPoint();
		_testAddFolderWithMountPointAndParentFolderFromOtherRepository();
		_testAddFolderWithParentFolderFromGroupRepository();
		_testAddFolderWithParentFolderFromOtherRepository();
	}

	@Test
	public void testGetNoAssetEntries() throws Exception {
		Folder folder = _dlAppService.addFolder(
			null, _group.getGroupId(),
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			ServiceContextTestUtil.getServiceContext(
				_group.getGroupId(), TestPropsValues.getUserId()));

		DLFolder dlFolder = _dlFolderLocalService.getDLFolder(
			folder.getFolderId());

		AssetEntry assetEntry = _assetEntryLocalService.fetchEntry(
			DLFolder.class.getName(), dlFolder.getFolderId());

		Assert.assertNotNull(assetEntry);

		List<DLFolder> noAssetDLFolders =
			_dlFolderLocalService.getNoAssetFolders();

		_assetEntryLocalService.deleteAssetEntry(assetEntry);

		List<DLFolder> dlFolders = new ArrayList<>(
			_dlFolderLocalService.getNoAssetFolders());

		dlFolders.removeAll(noAssetDLFolders);

		Assert.assertEquals(dlFolder, dlFolders.get(0));

		Assert.assertEquals(dlFolders.toString(), 1, dlFolders.size());
	}

	@Test
	public void testMoveFolder() throws Exception {
		_testMoveFolderWithMountPoint();
		_testMoveFolderWithParentFolderFromOtherRepository();
	}

	private DLFolder _addDLFolder(long repositoryId, long parentFolderId)
		throws Exception {

		return _dlFolderLocalService.addFolder(
			null, TestPropsValues.getUserId(), _group.getGroupId(),
			repositoryId, false, parentFolderId, RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), false, _getServiceContext());
	}

	private Repository _addPortletRepository() throws Exception {
		return _portletFileRepository.addPortletRepository(
			_group.getGroupId(), RandomTestUtil.randomString(),
			_getServiceContext());
	}

	private Repository _addRepository(long parentFolderId) throws Exception {
		return _repositoryLocalService.addRepository(
			null, TestPropsValues.getUserId(), _group.getGroupId(),
			_portal.getClassNameId(LiferayRepository.class.getName()),
			parentFolderId, RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			new UnicodeProperties(), false, _getServiceContext());
	}

	private ServiceContext _getServiceContext() throws Exception {
		return ServiceContextTestUtil.getServiceContext(
			_group.getGroupId(), TestPropsValues.getUserId());
	}

	private void _testAddFolderWithMountPoint() throws Exception {
		DLFolder parentDLFolder = _addDLFolder(
			_group.getGroupId(), DLFolderConstants.DEFAULT_PARENT_FOLDER_ID);

		Repository repository = _addRepository(parentDLFolder.getFolderId());

		DLFolder dlFolder = _dlFolderLocalService.getDLFolder(
			repository.getDlFolderId());

		Assert.assertEquals(
			parentDLFolder.getFolderId(), dlFolder.getParentFolderId());
		Assert.assertEquals(
			repository.getRepositoryId(), dlFolder.getRepositoryId());
		Assert.assertTrue(dlFolder.isMountPoint());
	}

	private void _testAddFolderWithMountPointAndParentFolderFromOtherRepository()
		throws Exception {

		Repository parentRepository = _addPortletRepository();
		Repository repository = _addPortletRepository();

		Assert.assertThrows(
			NoSuchFolderException.class,
			() -> _dlFolderLocalService.addFolder(
				null, TestPropsValues.getUserId(), _group.getGroupId(),
				repository.getRepositoryId(), true,
				parentRepository.getDlFolderId(), RandomTestUtil.randomString(),
				RandomTestUtil.randomString(), false, _getServiceContext()));
	}

	private void _testAddFolderWithParentFolderFromGroupRepository()
		throws Exception {

		DLFolder parentDLFolder = _addDLFolder(
			_group.getGroupId(), DLFolderConstants.DEFAULT_PARENT_FOLDER_ID);
		Repository repository = _addPortletRepository();

		Assert.assertThrows(
			NoSuchFolderException.class,
			() -> _addDLFolder(
				repository.getRepositoryId(), parentDLFolder.getFolderId()));
	}

	private void _testAddFolderWithParentFolderFromOtherRepository()
		throws Exception {

		Repository repository = _addPortletRepository();

		Assert.assertThrows(
			NoSuchFolderException.class,
			() -> _addDLFolder(
				_group.getGroupId(), repository.getDlFolderId()));
	}

	private void _testMoveFolderWithMountPoint() throws Exception {
		DLFolder parentDLFolder = _addDLFolder(
			_group.getGroupId(), DLFolderConstants.DEFAULT_PARENT_FOLDER_ID);
		Repository repository = _addRepository(
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID);

		DLFolder dlFolder = _dlFolderLocalService.moveFolder(
			TestPropsValues.getUserId(), repository.getDlFolderId(),
			parentDLFolder.getFolderId(), _getServiceContext());

		Assert.assertEquals(
			parentDLFolder.getFolderId(), dlFolder.getParentFolderId());
	}

	private void _testMoveFolderWithParentFolderFromOtherRepository()
		throws Exception {

		DLFolder dlFolder = _addDLFolder(
			_group.getGroupId(), DLFolderConstants.DEFAULT_PARENT_FOLDER_ID);
		Repository repository = _addPortletRepository();

		Assert.assertThrows(
			NoSuchFolderException.class,
			() -> _dlFolderLocalService.moveFolder(
				TestPropsValues.getUserId(), dlFolder.getFolderId(),
				repository.getDlFolderId(), _getServiceContext()));
	}

	@Inject
	private AssetEntryLocalService _assetEntryLocalService;

	@Inject
	private DLAppService _dlAppService;

	@Inject
	private DLFolderLocalService _dlFolderLocalService;

	@DeleteAfterTestRun
	private Group _group;

	@Inject
	private Portal _portal;

	@Inject
	private PortletFileRepository _portletFileRepository;

	@Inject
	private RepositoryLocalService _repositoryLocalService;

}