/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.exportimport.internal.background.task.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.exportimport.kernel.configuration.ExportImportConfigurationParameterMapFactoryUtil;
import com.liferay.exportimport.kernel.configuration.ExportImportConfigurationSettingsMapFactoryUtil;
import com.liferay.exportimport.kernel.configuration.constants.ExportImportConfigurationConstants;
import com.liferay.exportimport.kernel.model.ExportImportConfiguration;
import com.liferay.exportimport.kernel.service.ExportImportConfigurationLocalService;
import com.liferay.exportimport.kernel.staging.StagingUtil;
import com.liferay.exportimport.report.constants.ExportImportReportEntryConstants;
import com.liferay.exportimport.report.service.ExportImportReportEntryLocalService;
import com.liferay.exportimport.test.util.ExportImportTestUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.portal.background.task.model.BackgroundTask;
import com.liferay.portal.background.task.service.BackgroundTaskLocalService;
import com.liferay.portal.kernel.backgroundtask.constants.BackgroundTaskConstants;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import java.util.concurrent.TimeUnit;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Sai Tejesh
 */
@RunWith(Arquillian.class)
public class LayoutStagingBackgroundTaskExecutorTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		UserTestUtil.setUser(TestPropsValues.getUser());

		_group = GroupTestUtil.addGroup();

		GroupTestUtil.enableLocalStaging(_group);

		_group = _groupLocalService.getGroup(_group.getGroupId());

		_layout = LayoutTestUtil.addTypeContentLayout(_group.getStagingGroup());
	}

	@Test
	public void testGetStatusCompletedWithErrors() throws Exception {
		_assertStatus(
			BackgroundTaskConstants.STATUS_COMPLETED_WITH_ERRORS,
			ExportImportReportEntryConstants.TYPE_ERROR);
	}

	@FeatureFlag("LPD-96689")
	@Test
	public void testGetStatusCompletedWithErrorsWhenReportEntryTypeIsWarning()
		throws Exception {

		_assertStatus(
			BackgroundTaskConstants.STATUS_COMPLETED_WITH_ERRORS,
			ExportImportReportEntryConstants.TYPE_WARNING);
	}

	@Test
	public void testGetStatusSuccessful() throws Exception {
		_assertStatus(BackgroundTaskConstants.STATUS_SUCCESSFUL, null);
	}

	@Test
	public void testGetStatusSuccessfulWhenReportEntryTypeIsWarning()
		throws Exception {

		_assertStatus(
			BackgroundTaskConstants.STATUS_SUCCESSFUL,
			ExportImportReportEntryConstants.TYPE_WARNING);
	}

	private void _assertStatus(int expectedStatus, Integer reportEntryType)
		throws Exception {

		ExportImportConfiguration exportImportConfiguration =
			_exportImportConfigurationLocalService.
				addDraftExportImportConfiguration(
					TestPropsValues.getUserId(),
					ExportImportConfigurationConstants.
						TYPE_PUBLISH_LAYOUT_LOCAL,
					ExportImportConfigurationSettingsMapFactoryUtil.
						buildPublishLayoutLocalSettingsMap(
							TestPropsValues.getUser(), _layout.getGroupId(),
							_group.getGroupId(), false,
							new long[] {_layout.getLayoutId()},
							ExportImportConfigurationParameterMapFactoryUtil.
								buildParameterMap()));

		if (reportEntryType != null) {
			_exportImportReportEntryLocalService.addExportImportReportEntry(
				_group.getGroupId(), TestPropsValues.getCompanyId(), null,
				PortalUtil.getClassNameId(ExportImportConfiguration.class), 0,
				exportImportConfiguration.getExportImportConfigurationId(),
				reportEntryType, RandomTestUtil.randomString(), null,
				RandomTestUtil.randomString());
		}

		long backgroundTaskId = StagingUtil.publishLayouts(
			TestPropsValues.getUserId(), exportImportConfiguration);

		ExportImportTestUtil.retryAssert(
			1, TimeUnit.SECONDS, 30, TimeUnit.SECONDS,
			() -> {
				BackgroundTask backgroundTask =
					_backgroundTaskLocalService.getBackgroundTask(
						backgroundTaskId);

				Assert.assertEquals(expectedStatus, backgroundTask.getStatus());
			});
	}

	@Inject
	private BackgroundTaskLocalService _backgroundTaskLocalService;

	@Inject
	private ExportImportConfigurationLocalService
		_exportImportConfigurationLocalService;

	@Inject
	private ExportImportReportEntryLocalService
		_exportImportReportEntryLocalService;

	@DeleteAfterTestRun
	private Group _group;

	@Inject
	private GroupLocalService _groupLocalService;

	private Layout _layout;

}