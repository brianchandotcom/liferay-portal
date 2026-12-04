/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.batch.planner.web.internal.executor.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.batch.planner.constants.BatchPlannerPlanConstants;
import com.liferay.batch.planner.exception.BatchPlannerPlanExternalURLException;
import com.liferay.batch.planner.model.BatchPlannerPlan;
import com.liferay.batch.planner.service.BatchPlannerMappingLocalService;
import com.liferay.batch.planner.service.BatchPlannerPlanLocalService;
import com.liferay.batch.planner.service.BatchPlannerPolicyLocalService;
import com.liferay.dispatch.executor.BaseDispatchTaskExecutor;
import com.liferay.dispatch.executor.DispatchTaskExecutor;
import com.liferay.dispatch.executor.DispatchTaskExecutorOutput;
import com.liferay.dispatch.model.DispatchTrigger;
import com.liferay.dispatch.service.DispatchTriggerLocalService;
import com.liferay.petra.function.UnsafeRunnable;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.configuration.test.util.ConfigurationTemporarySwapper;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.test.AssertUtils;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.FeatureFlagTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.FileUtil;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.kernel.util.PropsKeys;
import com.liferay.portal.kernel.util.PropsUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.UnicodePropertiesBuilder;
import com.liferay.portal.test.log.LogCapture;
import com.liferay.portal.test.log.LogEntry;
import com.liferay.portal.test.log.LoggerTestUtil;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import java.io.File;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import java.util.ArrayList;
import java.util.List;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.junit.runner.RunWith;

/**
 * @author Adolfo Pérez
 */
@RunWith(Arquillian.class)
public class BatchPlannerDispatchTaskExecutorTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		File externalFileDir = temporaryFolder.newFolder();

		_externalFileDirPath = externalFileDir.toPath();

		_templateBatchPlannerPlan =
			_batchPlannerPlanLocalService.addBatchPlannerPlan(
				TestPropsValues.getUserId(), false,
				BatchPlannerPlanConstants.EXTERNAL_TYPE_CSV, StringPool.BLANK,
				"com.liferay.headless.admin.user.dto.v1_0.Account",
				RandomTestUtil.randomString(), 0, null, true);

		_batchPlannerPlans.add(_templateBatchPlannerPlan);

		_batchPlannerMappingLocalService.addBatchPlannerMapping(
			TestPropsValues.getUserId(),
			_templateBatchPlannerPlan.getBatchPlannerPlanId(), "name", "String",
			"name", "String", null);

		_batchPlannerPolicyLocalService.addBatchPlannerPolicy(
			TestPropsValues.getUserId(),
			_templateBatchPlannerPlan.getBatchPlannerPlanId(), "onErrorFail",
			"false");

		Company company = _companyLocalService.getCompany(
			TestPropsValues.getCompanyId());

		_companyExternalFileDirPath = Files.createDirectories(
			_externalFileDirPath.resolve(
				"batch-planner/" + company.getWebId()));

		_webId = company.getWebId();
	}

	@FeatureFlag("LPD-119190")
	@Test
	@TestInfo("LPD-119190")
	public void testDoExecute() throws Exception {
		_testDoExecuteWithAbsolutePath();
		_testDoExecuteWithDefaultConfiguration();
		_testDoExecuteWithFeatureFlagDisabled();
		_testDoExecuteWithRelativePath();
		_testDoExecuteWithRelativePathOutsideExternalFileDirectory();
	}

	@Rule
	public TemporaryFolder temporaryFolder = new TemporaryFolder();

	private void _assertDoExecuteFails(String externalURL, String message)
		throws Exception {

		int batchPlannerPlansCount =
			_batchPlannerPlanLocalService.getBatchPlannerPlansCount();

		AssertUtils.assertFailure(
			Exception.class,
			BatchPlannerPlanExternalURLException.class.getName() + ": " +
				message,
			() -> _execute(externalURL));

		Assert.assertEquals(
			batchPlannerPlansCount,
			_batchPlannerPlanLocalService.getBatchPlannerPlansCount());
	}

	private Path _createFile(Path dirPath) throws Exception {
		return Files.writeString(
			dirPath.resolve(RandomTestUtil.randomString() + ".csv"), "name");
	}

	private BatchPlannerPlan _execute(String externalURL) throws Exception {
		DispatchTrigger dispatchTrigger =
			_dispatchTriggerLocalService.createDispatchTrigger(
				RandomTestUtil.nextLong());

		dispatchTrigger.setCompanyId(TestPropsValues.getCompanyId());
		dispatchTrigger.setUserId(TestPropsValues.getUserId());
		dispatchTrigger.setDispatchTaskSettingsUnicodeProperties(
			UnicodePropertiesBuilder.put(
				"batchPlannerPlanId",
				String.valueOf(
					_templateBatchPlannerPlan.getBatchPlannerPlanId())
			).put(
				"external-file-url", externalURL
			).build());
		dispatchTrigger.setName(RandomTestUtil.randomString());

		BaseDispatchTaskExecutor baseDispatchTaskExecutor =
			(BaseDispatchTaskExecutor)_dispatchTaskExecutor;

		baseDispatchTaskExecutor.doExecute(
			dispatchTrigger, new DispatchTaskExecutorOutput());

		for (BatchPlannerPlan batchPlannerPlan :
				_batchPlannerPlanLocalService.getBatchPlannerPlans(
					QueryUtil.ALL_POS, QueryUtil.ALL_POS)) {

			if (StringUtil.startsWith(
					batchPlannerPlan.getName(),
					"Triggered by " + dispatchTrigger.getName() +
						StringPool.COMMA_AND_SPACE)) {

				_batchPlannerPlans.add(batchPlannerPlan);

				return batchPlannerPlan;
			}
		}

		throw new AssertionError();
	}

	private void _runWithBatchPlannerConfiguration(
			boolean allowAbsoluteExternalFilePaths,
			UnsafeRunnable<Exception> unsafeRunnable)
		throws Exception {

		try (ConfigurationTemporarySwapper configurationTemporarySwapper =
				new ConfigurationTemporarySwapper(
					"com.liferay.batch.planner.configuration." +
						"BatchPlannerConfiguration",
					HashMapDictionaryBuilder.<String, Object>put(
						"allowAbsoluteExternalFilePaths",
						allowAbsoluteExternalFilePaths
					).put(
						"externalFileDirectory",
						String.valueOf(_externalFileDirPath)
					).build())) {

			unsafeRunnable.run();
		}
	}

	private void _testDoExecuteWithAbsolutePath() throws Exception {
		File rootDir = temporaryFolder.getRoot();

		Path filePath = _createFile(rootDir.toPath());

		_runWithBatchPlannerConfiguration(
			false,
			() -> _assertDoExecuteFails(
				String.valueOf(filePath),
				"Absolute external file path " + filePath + " is not allowed"));

		Assert.assertTrue(Files.exists(filePath));

		_runWithBatchPlannerConfiguration(
			true,
			() -> {
				try (LogCapture logCapture =
						LoggerTestUtil.configureLog4JLogger(
							"com.liferay.batch.planner.web.internal.util." +
								"BatchPlannerPlanUtil",
							LoggerTestUtil.WARN)) {

					BatchPlannerPlan batchPlannerPlan = _execute(
						String.valueOf(filePath));

					Assert.assertEquals(
						String.valueOf(filePath.toUri()),
						batchPlannerPlan.getExternalURL());

					List<LogEntry> logEntries = logCapture.getLogEntries();

					LogEntry logEntry = logEntries.get(0);

					Assert.assertEquals(
						StringBundler.concat(
							"Absolute external file paths are deprecated. ",
							"Move ", filePath, " to ",
							_companyExternalFileDirPath,
							" and use a relative path."),
						logEntry.getMessage());

					Assert.assertEquals(
						logEntries.toString(), 1, logEntries.size());
				}
			});

		Assert.assertFalse(Files.exists(filePath));
	}

	private void _testDoExecuteWithDefaultConfiguration() throws Exception {
		Path dirPath = Paths.get(
			PropsUtil.get(PropsKeys.LIFERAY_HOME), "batch-planner");

		boolean exists = Files.exists(dirPath);

		try {
			Path filePath = _createFile(
				Files.createDirectories(dirPath.resolve(_webId)));

			Path realFilePath = filePath.toRealPath();

			BatchPlannerPlan batchPlannerPlan = _execute(
				String.valueOf(filePath.getFileName()));

			Assert.assertEquals(
				String.valueOf(realFilePath.toUri()),
				batchPlannerPlan.getExternalURL());

			Assert.assertFalse(Files.exists(filePath));
		}
		finally {
			if (!exists) {
				FileUtil.deltree(dirPath.toFile());
			}
		}
	}

	private void _testDoExecuteWithFeatureFlagDisabled() throws Exception {
		File rootDir = temporaryFolder.getRoot();

		Path filePath = _createFile(rootDir.toPath());

		try (SafeCloseable safeCloseable =
				FeatureFlagTestUtil.setFeatureFlagsWithSafeCloseable(
					false, "LPD-119190")) {

			_runWithBatchPlannerConfiguration(
				false,
				() -> {
					BatchPlannerPlan batchPlannerPlan = _execute(
						String.valueOf(filePath));

					Assert.assertEquals(
						"file://" + filePath,
						batchPlannerPlan.getExternalURL());
				});
		}

		Assert.assertFalse(Files.exists(filePath));
	}

	private void _testDoExecuteWithRelativePath() throws Exception {
		Path filePath = _createFile(_companyExternalFileDirPath);

		Path realFilePath = filePath.toRealPath();

		_runWithBatchPlannerConfiguration(
			false,
			() -> {
				BatchPlannerPlan batchPlannerPlan = _execute(
					String.valueOf(filePath.getFileName()));

				Assert.assertEquals(
					String.valueOf(realFilePath.toUri()),
					batchPlannerPlan.getExternalURL());
			});

		Assert.assertFalse(Files.exists(filePath));
	}

	private void _testDoExecuteWithRelativePathOutsideExternalFileDirectory()
		throws Exception {

		Path filePath = _createFile(_externalFileDirPath);

		_runWithBatchPlannerConfiguration(
			true,
			() -> _assertDoExecuteFails(
				"../" + filePath.getFileName(),
				"External file path ../" + filePath.getFileName() +
					" is outside the external file directory"));

		Assert.assertTrue(Files.exists(filePath));
	}

	@Inject
	private BatchPlannerMappingLocalService _batchPlannerMappingLocalService;

	@Inject
	private BatchPlannerPlanLocalService _batchPlannerPlanLocalService;

	@DeleteAfterTestRun
	private final List<BatchPlannerPlan> _batchPlannerPlans = new ArrayList<>();

	@Inject
	private BatchPlannerPolicyLocalService _batchPlannerPolicyLocalService;

	private Path _companyExternalFileDirPath;

	@Inject
	private CompanyLocalService _companyLocalService;

	@Inject(filter = "dispatch.task.executor.name=batch-planner-executor-name")
	private DispatchTaskExecutor _dispatchTaskExecutor;

	@Inject
	private DispatchTriggerLocalService _dispatchTriggerLocalService;

	private Path _externalFileDirPath;
	private BatchPlannerPlan _templateBatchPlannerPlan;
	private String _webId;

}