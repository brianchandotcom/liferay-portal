/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.exportimport.internal.batch.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.exportimport.internal.test.util.RemoteImportProcessTestUtil;
import com.liferay.exportimport.test.util.ExportImportTestUtil;
import com.liferay.object.exception.ObjectFieldReadOnlyException;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.object.service.ObjectEntryLocalService;
import com.liferay.portal.background.task.model.BackgroundTask;
import com.liferay.portal.background.task.service.BackgroundTaskLocalService;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.test.AssertUtils;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.MapUtil;
import com.liferay.portal.test.log.LogCapture;
import com.liferay.portal.test.log.LoggerTestUtil;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import java.io.Serializable;

import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Adolfo Pérez
 */
@FeatureFlag("LPD-71352")
@RunWith(Arquillian.class)
public class RemoteImportProcessObjectDefinitionTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_companyGroup = _groupLocalService.getCompanyGroup(
			TestPropsValues.getCompanyId());
		_exportBackgroundTask =
			RemoteImportProcessTestUtil.addExportBackgroundTask();
		_remoteImportProcessObjectDefinition =
			_objectDefinitionLocalService.getObjectDefinition(
				TestPropsValues.getCompanyId(), "RemoteImportProcess");
		_remoteInstanceObjectEntry =
			RemoteImportProcessTestUtil.addRemoteInstanceObjectEntry();

		_remoteImportProcessObjectEntry = _addRemoteImportProcessObjectEntry();
	}

	@After
	public void tearDown() throws Exception {
		_objectEntryLocalService.deleteObjectEntry(
			_remoteImportProcessObjectEntry.getObjectEntryId());
		_objectEntryLocalService.deleteObjectEntry(
			_remoteInstanceObjectEntry.getObjectEntryId());

		_backgroundTaskLocalService.deleteBackgroundTask(
			_exportBackgroundTask.getBackgroundTaskId());

		RemoteImportProcessTestUtil.deleteRemoteImportBackgroundTasks();
	}

	@Test
	public void testUpdateObjectEntry() throws Exception {
		_testUpdateObjectEntryWithDifferentExportProcessId();
		_testUpdateObjectEntryWithDifferentRemoteInstanceId();
		_testUpdateObjectEntryWithSameExportProcessIdAndRemoteInstanceId();
	}

	private ObjectEntry _addRemoteImportProcessObjectEntry() throws Exception {
		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				"com.liferay.portal.background.task.internal.messaging." +
					"BackgroundTaskMessageListener",
				LoggerTestUtil.ERROR)) {

			ObjectEntry objectEntry = _objectEntryLocalService.addObjectEntry(
				0, TestPropsValues.getUserId(),
				_remoteImportProcessObjectDefinition.getObjectDefinitionId(), 0,
				null,
				HashMapBuilder.<String, Serializable>put(
					"exportProcessId",
					_exportBackgroundTask.getBackgroundTaskId()
				).put(
					"r_remoteInstanceToRemoteImportProcesses_c_" +
						"remoteInstanceId",
					_remoteInstanceObjectEntry.getObjectEntryId()
				).build(),
				ServiceContextTestUtil.getServiceContext());

			ExportImportTestUtil.retryAssert(
				1, TimeUnit.SECONDS, 30, TimeUnit.SECONDS,
				() -> {
					BackgroundTask backgroundTask =
						_fetchRemoteImportBackgroundTask(
							objectEntry.getObjectEntryId());

					Assert.assertNotNull(backgroundTask);
					Assert.assertTrue(backgroundTask.isCompleted());
				});

			return objectEntry;
		}
	}

	private BackgroundTask _fetchRemoteImportBackgroundTask(
		long objectEntryId) {

		List<BackgroundTask> backgroundTasks =
			_backgroundTaskLocalService.getBackgroundTasks(
				_companyGroup.getGroupId(),
				"com.liferay.exportimport.internal.background.task." +
					"RemoteImportBackgroundTaskExecutor");

		for (BackgroundTask backgroundTask : backgroundTasks) {
			Map<String, Serializable> taskContextMap =
				backgroundTask.getTaskContextMap();

			if ((taskContextMap != null) &&
				(MapUtil.getLong(taskContextMap, "objectEntryId") ==
					objectEntryId)) {

				return backgroundTask;
			}
		}

		return null;
	}

	private void _testUpdateObjectEntryWithDifferentExportProcessId()
		throws Exception {

		BackgroundTask exportBackgroundTask =
			RemoteImportProcessTestUtil.addExportBackgroundTask();

		AssertUtils.assertFailure(
			ObjectFieldReadOnlyException.class,
			"Object field exportProcessId is read only",
			() -> _updateObjectEntry(
				RandomTestUtil.randomString(),
				exportBackgroundTask.getBackgroundTaskId(),
				_remoteInstanceObjectEntry.getObjectEntryId()));

		_backgroundTaskLocalService.deleteBackgroundTask(exportBackgroundTask);
	}

	private void _testUpdateObjectEntryWithDifferentRemoteInstanceId()
		throws Exception {

		ObjectEntry remoteInstanceObjectEntry =
			RemoteImportProcessTestUtil.addRemoteInstanceObjectEntry();

		AssertUtils.assertFailure(
			ObjectFieldReadOnlyException.class,
			"Object field r_remoteInstanceToRemoteImportProcesses_c_" +
				"remoteInstanceId is read only",
			() -> _updateObjectEntry(
				RandomTestUtil.randomString(),
				_exportBackgroundTask.getBackgroundTaskId(),
				remoteInstanceObjectEntry.getObjectEntryId()));

		_objectEntryLocalService.deleteObjectEntry(remoteInstanceObjectEntry);
	}

	private void _testUpdateObjectEntryWithSameExportProcessIdAndRemoteInstanceId()
		throws Exception {

		String errorMessage = RandomTestUtil.randomString();

		ObjectEntry objectEntry = _updateObjectEntry(
			errorMessage, _exportBackgroundTask.getBackgroundTaskId(),
			_remoteInstanceObjectEntry.getObjectEntryId());

		Map<String, Serializable> values = objectEntry.getValues();

		Assert.assertEquals(
			errorMessage, MapUtil.getString(values, "errorMessage"));
		Assert.assertEquals(
			_exportBackgroundTask.getBackgroundTaskId(),
			MapUtil.getLong(values, "exportProcessId"));
		Assert.assertEquals(
			_remoteInstanceObjectEntry.getObjectEntryId(),
			MapUtil.getLong(
				values,
				"r_remoteInstanceToRemoteImportProcesses_c_remoteInstanceId"));
	}

	private ObjectEntry _updateObjectEntry(
			String errorMessage, long exportProcessId, long remoteInstanceId)
		throws Exception {

		return _objectEntryLocalService.updateObjectEntry(
			TestPropsValues.getUserId(),
			_remoteImportProcessObjectEntry.getObjectEntryId(), 0,
			HashMapBuilder.<String, Serializable>put(
				"errorMessage", errorMessage
			).put(
				"exportProcessId", exportProcessId
			).put(
				"r_remoteInstanceToRemoteImportProcesses_c_remoteInstanceId",
				remoteInstanceId
			).build(),
			ServiceContextTestUtil.getServiceContext());
	}

	@Inject
	private BackgroundTaskLocalService _backgroundTaskLocalService;

	private Group _companyGroup;
	private BackgroundTask _exportBackgroundTask;

	@Inject
	private GroupLocalService _groupLocalService;

	@Inject
	private ObjectDefinitionLocalService _objectDefinitionLocalService;

	@Inject
	private ObjectEntryLocalService _objectEntryLocalService;

	private ObjectDefinition _remoteImportProcessObjectDefinition;
	private ObjectEntry _remoteImportProcessObjectEntry;
	private ObjectEntry _remoteInstanceObjectEntry;

}