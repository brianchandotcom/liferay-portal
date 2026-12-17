/**
 * SPDX-FileCopyrightText: (c) 2024 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.document.library.service.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.document.library.kernel.exception.NoSuchFileEntryException;
import com.liferay.document.library.kernel.exception.NoSuchFolderException;
import com.liferay.document.library.kernel.model.DLFileEntry;
import com.liferay.document.library.kernel.model.DLFileShortcut;
import com.liferay.document.library.kernel.model.DLFolder;
import com.liferay.document.library.kernel.model.DLFolderConstants;
import com.liferay.document.library.kernel.service.DLFileShortcutLocalService;
import com.liferay.document.library.test.util.DLTestUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Repository;
import com.liferay.portal.kernel.portletfilerepository.PortletFileRepository;
import com.liferay.portal.kernel.repository.model.Folder;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Jonathan McCann
 */
@RunWith(Arquillian.class)
public class DLFileShortcutLocalServiceTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();

		_serviceContext = ServiceContextTestUtil.getServiceContext(
			_group.getGroupId());
	}

	@Test
	public void testAddDLFileShortcut() throws Exception {
		DLFileEntry dlFileEntry = _addDLFileEntry();

		DLFileShortcut dlFileShortcut =
			_dlFileShortcutLocalService.addFileShortcut(
				null, TestPropsValues.getUserId(), _group.getGroupId(),
				_group.getGroupId(), DLFolderConstants.DEFAULT_PARENT_FOLDER_ID,
				dlFileEntry.getFileEntryId(), _serviceContext);

		Assert.assertEquals(
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			dlFileShortcut.getFolderId());
		Assert.assertEquals(
			dlFileShortcut.getToFileEntryId(), dlFileEntry.getFileEntryId());
	}

	@Test
	public void testAddDLFileShortcutWithDLFolder() throws Exception {
		DLFileEntry dlFileEntry = _addDLFileEntry();

		DLFileShortcut dlFileShortcut =
			_dlFileShortcutLocalService.addFileShortcut(
				null, TestPropsValues.getUserId(), _group.getGroupId(),
				_group.getGroupId(), dlFileEntry.getFolderId(),
				dlFileEntry.getFileEntryId(), _serviceContext);

		Assert.assertEquals(
			dlFileEntry.getFolderId(), dlFileShortcut.getFolderId());
		Assert.assertEquals(
			dlFileEntry.getFileEntryId(), dlFileShortcut.getToFileEntryId());
	}

	@Test(expected = NoSuchFolderException.class)
	public void testAddDLFileShortcutWithDLFolderFromOtherGroup()
		throws Exception {

		Group group = GroupTestUtil.addGroup();

		DLFolder dlFolder = DLTestUtil.addDLFolder(group.getGroupId());

		DLFileEntry dlFileEntry = _addDLFileEntry();

		_dlFileShortcutLocalService.addFileShortcut(
			null, TestPropsValues.getUserId(), _group.getGroupId(),
			_group.getGroupId(), dlFolder.getFolderId(),
			dlFileEntry.getFileEntryId(), _serviceContext);
	}

	@Test(expected = NoSuchFolderException.class)
	public void testAddDLFileShortcutWithDLFolderFromOtherRepository()
		throws Exception {

		Repository repository = _portletFileRepository.addPortletRepository(
			_group.getGroupId(), RandomTestUtil.randomString(),
			_serviceContext);

		Folder folder = _portletFileRepository.addPortletFolder(
			TestPropsValues.getUserId(), repository.getRepositoryId(),
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			RandomTestUtil.randomString(), _serviceContext);

		DLFileEntry dlFileEntry = _addDLFileEntry();

		_dlFileShortcutLocalService.addFileShortcut(
			null, TestPropsValues.getUserId(), _group.getGroupId(),
			_group.getGroupId(), folder.getFolderId(),
			dlFileEntry.getFileEntryId(), _serviceContext);
	}

	@Test(expected = NoSuchFileEntryException.class)
	public void testAddDLFileShortcutWithInvalidDLFileEntry() throws Exception {
		_dlFileShortcutLocalService.addFileShortcut(
			null, TestPropsValues.getUserId(), _group.getGroupId(),
			_group.getGroupId(), DLFolderConstants.DEFAULT_PARENT_FOLDER_ID, -1,
			_serviceContext);
	}

	@Test
	public void testAddDLFileShortcutWithInvalidDLFolder() throws Exception {
		DLFileEntry dlFileEntry = _addDLFileEntry();

		DLFileShortcut dlFileShortcut =
			_dlFileShortcutLocalService.addFileShortcut(
				null, TestPropsValues.getUserId(), _group.getGroupId(),
				_group.getGroupId(), -1, dlFileEntry.getFileEntryId(),
				_serviceContext);

		Assert.assertEquals(
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			dlFileShortcut.getFolderId());
		Assert.assertEquals(
			dlFileShortcut.getToFileEntryId(), dlFileEntry.getFileEntryId());
	}

	private DLFileEntry _addDLFileEntry() throws Exception {
		DLFolder dlFolder = DLTestUtil.addDLFolder(_group.getGroupId());

		return DLTestUtil.addDLFileEntry(dlFolder.getFolderId());
	}

	@Inject
	private DLFileShortcutLocalService _dlFileShortcutLocalService;

	@DeleteAfterTestRun
	private Group _group;

	@Inject
	private PortletFileRepository _portletFileRepository;

	private ServiceContext _serviceContext;

}