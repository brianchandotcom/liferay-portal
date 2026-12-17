/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.dispatch.talend.web.internal.executor.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.dispatch.constants.DispatchConstants;
import com.liferay.dispatch.executor.DispatchTaskClusterMode;
import com.liferay.dispatch.executor.DispatchTaskStatus;
import com.liferay.dispatch.model.DispatchLog;
import com.liferay.dispatch.model.DispatchTrigger;
import com.liferay.dispatch.repository.DispatchFileRepository;
import com.liferay.dispatch.service.DispatchLogLocalService;
import com.liferay.dispatch.service.DispatchTriggerLocalService;
import com.liferay.document.library.kernel.model.DLFileEntry;
import com.liferay.document.library.kernel.model.DLFolder;
import com.liferay.document.library.kernel.model.DLVersionNumberIncrease;
import com.liferay.document.library.kernel.service.DLAppService;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.messaging.Message;
import com.liferay.portal.kernel.messaging.MessageListener;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.repository.model.FileEntry;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DataGuard;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.UnicodeProperties;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import java.util.Calendar;
import java.util.List;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Igor Beslic
 */
@DataGuard(scope = DataGuard.Scope.METHOD)
@RunWith(Arquillian.class)
public class TalendDispatchTaskExecutorTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Test
	public void testExecute() throws Exception {
		DispatchTrigger dispatchTrigger =
			_dispatchTriggerLocalService.addDispatchTrigger(
				null, TestPropsValues.getUserId(), "talend",
				new UnicodeProperties(), "TalendDispatchTrigger", false);

		FileEntry fileEntry = _dispatchFileRepository.addFileEntry(
			dispatchTrigger.getUserId(), dispatchTrigger.getDispatchTriggerId(),
			_TALEND_CONTEXT_PRINTER_SAMPLE_ZIP, 0, "application/zip",
			TalendDispatchTaskExecutorTest.class.getResourceAsStream(
				"/" + _TALEND_CONTEXT_PRINTER_SAMPLE_ZIP));

		Calendar calendar = Calendar.getInstance();

		int year = calendar.get(Calendar.YEAR) + 1;

		dispatchTrigger = _dispatchTriggerLocalService.updateDispatchTrigger(
			dispatchTrigger.getDispatchTriggerId(), false, "* * * * * *",
			DispatchTaskClusterMode.SINGLE_NODE_PERSISTED, 5, 5, year, 11, 11,
			false, false, 4, 4, year, 0, 0, "UTC");

		_simulateSchedulerEvent(dispatchTrigger.getDispatchTriggerId());

		List<DispatchLog> dispatchLogs =
			_dispatchLogLocalService.getDispatchLogs(
				dispatchTrigger.getDispatchTriggerId(), QueryUtil.ALL_POS,
				QueryUtil.ALL_POS, null);

		DispatchLog dispatchLog = dispatchLogs.get(0);

		Assert.assertEquals(
			dispatchLog.getError(), DispatchTaskStatus.SUCCESSFUL,
			DispatchTaskStatus.valueOf(dispatchLog.getStatus()));

		_testExecuteWithAddedFileEntry(fileEntry);
		_testExecuteWithAddedFolder(fileEntry);
		_testExecuteWithDeletedFileEntry(fileEntry);
		_testExecuteWithGroupRepositoryFileEntry(fileEntry);
		_testExecuteWithUpdatedFileEntry(fileEntry);
		_testExecuteWithUpdatedFolder(fileEntry);
	}

	private void _addResourcePermission(
			Role role, Class<?> clazz, String actionId)
		throws Exception {

		RoleTestUtil.addResourcePermission(
			role, clazz.getName(), ResourceConstants.SCOPE_COMPANY,
			String.valueOf(TestPropsValues.getCompanyId()), actionId);
	}

	private User _addUser() throws Exception {
		UserTestUtil.setUser(TestPropsValues.getUser());

		Role role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);

		_addResourcePermission(role, DLFileEntry.class, ActionKeys.DELETE);
		_addResourcePermission(role, DLFileEntry.class, ActionKeys.UPDATE);
		_addResourcePermission(role, DLFileEntry.class, ActionKeys.VIEW);
		_addResourcePermission(role, DLFolder.class, ActionKeys.ADD_DOCUMENT);
		_addResourcePermission(role, DLFolder.class, ActionKeys.ADD_SUBFOLDER);
		_addResourcePermission(role, DLFolder.class, ActionKeys.UPDATE);
		_addResourcePermission(role, DLFolder.class, ActionKeys.VIEW);
		_addResourcePermission(role, DispatchTrigger.class, ActionKeys.DELETE);
		_addResourcePermission(role, DispatchTrigger.class, ActionKeys.UPDATE);
		_addResourcePermission(role, DispatchTrigger.class, ActionKeys.VIEW);

		User user = UserTestUtil.addUser();

		_userLocalService.addRoleUser(role.getRoleId(), user);

		return user;
	}

	private void _simulateSchedulerEvent(long dispatchTriggerId)
		throws Exception {

		Message message = new Message();

		message.setPayload(
			String.format("{\"dispatchTriggerId\": %d}", dispatchTriggerId));

		_messageListener.receive(message);
	}

	private void _testExecuteWithAddedFileEntry(FileEntry fileEntry)
		throws Exception {

		UserTestUtil.setUser(_addUser());

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(fileEntry.getGroupId());

		Assert.assertThrows(
			PrincipalException.MustHavePermission.class,
			() -> _dlAppService.addFileEntry(
				null, fileEntry.getGroupId(), fileEntry.getFolderId(),
				RandomTestUtil.randomString(), "application/zip",
				RandomTestUtil.randomString(), null, null, null,
				RandomTestUtil.randomBytes(), null, null, null,
				serviceContext));
		Assert.assertThrows(
			PrincipalException.MustHavePermission.class,
			() -> _dlAppService.addFileEntry(
				null, fileEntry.getRepositoryId(), fileEntry.getFolderId(),
				RandomTestUtil.randomString(), "application/zip",
				RandomTestUtil.randomString(), null, null, null,
				RandomTestUtil.randomBytes(), null, null, null,
				serviceContext));
	}

	private void _testExecuteWithAddedFolder(FileEntry fileEntry)
		throws Exception {

		UserTestUtil.setUser(_addUser());

		Assert.assertThrows(
			PrincipalException.MustHavePermission.class,
			() -> _dlAppService.addFolder(
				null, fileEntry.getRepositoryId(), fileEntry.getFolderId(),
				RandomTestUtil.randomString(), RandomTestUtil.randomString(),
				ServiceContextTestUtil.getServiceContext(
					fileEntry.getGroupId())));
	}

	private void _testExecuteWithDeletedFileEntry(FileEntry fileEntry)
		throws Exception {

		UserTestUtil.setUser(_addUser());

		Assert.assertThrows(
			PrincipalException.MustHavePermission.class,
			() -> _dlAppService.deleteFileEntry(fileEntry.getFileEntryId()));

		Assert.assertNotNull(
			_dlAppService.getFileEntry(fileEntry.getFileEntryId()));
	}

	private void _testExecuteWithGroupRepositoryFileEntry(FileEntry fileEntry)
		throws Exception {

		UserTestUtil.setUser(TestPropsValues.getUser());

		DispatchTrigger dispatchTrigger =
			_dispatchTriggerLocalService.addDispatchTrigger(
				null, TestPropsValues.getUserId(), "talend",
				new UnicodeProperties(), RandomTestUtil.randomString(), false);

		String title = String.valueOf(dispatchTrigger.getDispatchTriggerId());

		_dlAppService.addFileEntry(
			null, fileEntry.getGroupId(), fileEntry.getFolderId(), title,
			"application/zip", title, null, null, null,
			RandomTestUtil.randomBytes(), null, null, null,
			ServiceContextTestUtil.getServiceContext(fileEntry.getGroupId()));

		Assert.assertNull(
			_dispatchFileRepository.fetchFileEntry(
				dispatchTrigger.getDispatchTriggerId()));
	}

	private void _testExecuteWithUpdatedFileEntry(FileEntry fileEntry)
		throws Exception {

		UserTestUtil.setUser(_addUser());

		Assert.assertThrows(
			PrincipalException.MustHavePermission.class,
			() -> _dlAppService.updateFileEntry(
				fileEntry.getFileEntryId(), RandomTestUtil.randomString(),
				"application/zip", fileEntry.getTitle(), null, null, null,
				DLVersionNumberIncrease.AUTOMATIC, RandomTestUtil.randomBytes(),
				null, null, null,
				ServiceContextTestUtil.getServiceContext(
					fileEntry.getGroupId())));
	}

	private void _testExecuteWithUpdatedFolder(FileEntry fileEntry)
		throws Exception {

		UserTestUtil.setUser(_addUser());

		Assert.assertThrows(
			PrincipalException.MustHavePermission.class,
			() -> _dlAppService.updateFolder(
				fileEntry.getFolderId(), RandomTestUtil.randomString(),
				RandomTestUtil.randomString(),
				ServiceContextTestUtil.getServiceContext(
					fileEntry.getGroupId())));
	}

	private static final String _TALEND_CONTEXT_PRINTER_SAMPLE_ZIP =
		"etl-talend-context-printer-sample-1.0.zip";

	@Inject
	private DispatchFileRepository _dispatchFileRepository;

	@Inject
	private DispatchLogLocalService _dispatchLogLocalService;

	@Inject
	private DispatchTriggerLocalService _dispatchTriggerLocalService;

	@Inject
	private DLAppService _dlAppService;

	@Inject(
		filter = "destination.name=" + DispatchConstants.EXECUTOR_DESTINATION_NAME
	)
	private MessageListener _messageListener;

	@Inject
	private UserLocalService _userLocalService;

}