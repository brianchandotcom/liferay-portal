/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.batch.planner.web.internal.util;

import com.liferay.batch.planner.configuration.BatchPlannerConfiguration;
import com.liferay.batch.planner.exception.BatchPlannerPlanExternalURLException;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.configuration.module.configuration.ConfigurationProviderUtil;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.service.CompanyLocalServiceUtil;
import com.liferay.portal.kernel.test.AssertUtils;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.test.log.LogCapture;
import com.liferay.portal.test.log.LogEntry;
import com.liferay.portal.test.log.LoggerTestUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.io.File;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import java.util.List;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import org.mockito.MockedStatic;
import org.mockito.Mockito;

/**
 * @author Adolfo Pérez
 */
public class BatchPlannerPlanUtilTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() throws Exception {
		File baseDir = temporaryFolder.newFolder();

		_baseDirPath = baseDir.toPath();

		_companyId = RandomTestUtil.randomLong();

		File file = temporaryFolder.newFile();

		_filePath = file.toPath();

		_webId = RandomTestUtil.randomString();

		_externalFileDirPath = Files.createDirectories(
			_baseDirPath.resolve("batch-planner/" + _webId));

		Company company = Mockito.mock(Company.class);

		Mockito.when(
			company.getWebId()
		).thenReturn(
			_webId
		);

		_companyLocalServiceUtilMockedStatic.when(
			() -> CompanyLocalServiceUtil.getCompany(_companyId)
		).thenReturn(
			company
		);
	}

	@After
	public void tearDown() {
		_companyLocalServiceUtilMockedStatic.close();
		_configurationProviderUtilMockedStatic.close();
	}

	@Test
	public void testGetExternalURL() throws Exception {
		_testGetExternalURLWithAbsolutePath();
		_testGetExternalURLWithMissingExternalFileDirectory();
		_testGetExternalURLWithRelativeExternalFileDirectory();
		_testGetExternalURLWithRelativePath();
		_testGetExternalURLWithRelativePathOutsideExternalFileDirectory();
		_testGetExternalURLWithRelativePathToMissingFile();
	}

	@Rule
	public TemporaryFolder temporaryFolder = new TemporaryFolder();

	private String _getExternalURL(String externalURL) throws Exception {
		return ReflectionTestUtil.invoke(
			BatchPlannerPlanUtil.class, "_getExternalURL",
			new Class<?>[] {long.class, String.class}, _companyId, externalURL);
	}

	private void _setUpBatchPlannerConfiguration(
		boolean allowAbsoluteExternalFilePaths, Path baseDirPath) {

		BatchPlannerConfiguration batchPlannerConfiguration = Mockito.mock(
			BatchPlannerConfiguration.class);

		Mockito.when(
			batchPlannerConfiguration.allowAbsoluteExternalFilePaths()
		).thenReturn(
			allowAbsoluteExternalFilePaths
		);

		Mockito.when(
			batchPlannerConfiguration.externalFileDirectory()
		).thenReturn(
			String.valueOf(baseDirPath)
		);

		_configurationProviderUtilMockedStatic.when(
			() -> ConfigurationProviderUtil.getSystemConfiguration(
				BatchPlannerConfiguration.class)
		).thenReturn(
			batchPlannerConfiguration
		);
	}

	private void _testGetExternalURLWithAbsolutePath() throws Exception {
		_setUpBatchPlannerConfiguration(false, _baseDirPath);

		AssertUtils.assertFailure(
			BatchPlannerPlanExternalURLException.class,
			"Absolute external file path " + _filePath + " is not allowed",
			() -> _getExternalURL(String.valueOf(_filePath)));

		String externalURL = String.valueOf(_filePath.toUri());

		AssertUtils.assertFailure(
			BatchPlannerPlanExternalURLException.class,
			"Absolute external file path " + externalURL + " is not allowed",
			() -> _getExternalURL(externalURL));

		_setUpBatchPlannerConfiguration(true, _baseDirPath);

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				BatchPlannerPlanUtil.class.getName(), LoggerTestUtil.WARN)) {

			Assert.assertEquals(externalURL, _getExternalURL(externalURL));

			List<LogEntry> logEntries = logCapture.getLogEntries();

			LogEntry logEntry = logEntries.get(0);

			Assert.assertEquals(
				StringBundler.concat(
					"Absolute external file paths are deprecated. Move ",
					_filePath, " to ", _externalFileDirPath,
					" and use a relative path."),
				logEntry.getMessage());

			Assert.assertEquals(logEntries.toString(), 1, logEntries.size());
		}
	}

	private void _testGetExternalURLWithMissingExternalFileDirectory()
		throws Exception {

		Path baseDirPath = _baseDirPath.resolve(RandomTestUtil.randomString());

		_setUpBatchPlannerConfiguration(false, baseDirPath);

		AssertUtils.assertFailure(
			BatchPlannerPlanExternalURLException.class,
			StringBundler.concat(
				"External file directory ",
				baseDirPath.resolve("batch-planner/" + _webId),
				" does not exist. Create it and put the files to import ",
				"there."),
			() -> _getExternalURL(RandomTestUtil.randomString()));
	}

	private void _testGetExternalURLWithRelativeExternalFileDirectory()
		throws Exception {

		Path baseDirPath = Paths.get(RandomTestUtil.randomString());

		_setUpBatchPlannerConfiguration(false, baseDirPath);

		AssertUtils.assertFailure(
			BatchPlannerPlanExternalURLException.class,
			"External file directory " +
				baseDirPath.resolve("batch-planner/" + _webId) +
					" is not an absolute path",
			() -> _getExternalURL(RandomTestUtil.randomString()));
	}

	private void _testGetExternalURLWithRelativePath() throws Exception {
		_setUpBatchPlannerConfiguration(false, _baseDirPath);

		Path dirPath = Files.createDirectory(
			_externalFileDirPath.resolve(RandomTestUtil.randomString()));

		Path filePath = Files.createFile(
			dirPath.resolve(RandomTestUtil.randomString()));

		Path realFilePath = filePath.toRealPath();

		String externalURL = String.valueOf(realFilePath.toUri());

		Path relativeFilePath = _externalFileDirPath.relativize(filePath);

		Assert.assertEquals(
			externalURL, _getExternalURL(String.valueOf(relativeFilePath)));
		Assert.assertEquals(
			externalURL,
			_getExternalURL(dirPath.getFileName() + "/../" + relativeFilePath));
	}

	private void _testGetExternalURLWithRelativePathOutsideExternalFileDirectory()
		throws Exception {

		_setUpBatchPlannerConfiguration(false, _baseDirPath);

		AssertUtils.assertFailure(
			BatchPlannerPlanExternalURLException.class,
			"External file path ../" + _filePath.getFileName() +
				" is outside the external file directory",
			() -> _getExternalURL("../" + _filePath.getFileName()));

		String dirName = RandomTestUtil.randomString();

		AssertUtils.assertFailure(
			BatchPlannerPlanExternalURLException.class,
			StringBundler.concat(
				"External file path ", dirName, "/../../",
				_filePath.getFileName(),
				" is outside the external file directory"),
			() -> _getExternalURL(
				dirName + "/../../" + _filePath.getFileName()));

		Path symbolicLinkPath = Files.createSymbolicLink(
			_externalFileDirPath.resolve(RandomTestUtil.randomString()),
			_filePath);

		AssertUtils.assertFailure(
			BatchPlannerPlanExternalURLException.class,
			"External file path " + symbolicLinkPath.getFileName() +
				" is outside the external file directory",
			() -> _getExternalURL(
				String.valueOf(symbolicLinkPath.getFileName())));
	}

	private void _testGetExternalURLWithRelativePathToMissingFile()
		throws Exception {

		_setUpBatchPlannerConfiguration(false, _baseDirPath);

		String fileName = RandomTestUtil.randomString();

		AssertUtils.assertFailure(
			BatchPlannerPlanExternalURLException.class,
			StringBundler.concat(
				"External file ", fileName, " does not exist in ",
				_externalFileDirPath),
			() -> _getExternalURL(fileName));

		Path dirPath = Files.createDirectory(
			_externalFileDirPath.resolve(RandomTestUtil.randomString()));

		AssertUtils.assertFailure(
			BatchPlannerPlanExternalURLException.class,
			StringBundler.concat(
				"External file ", dirPath.getFileName(), " does not exist in ",
				_externalFileDirPath),
			() -> _getExternalURL(String.valueOf(dirPath.getFileName())));
	}

	private Path _baseDirPath;
	private long _companyId;
	private final MockedStatic<CompanyLocalServiceUtil>
		_companyLocalServiceUtilMockedStatic = Mockito.mockStatic(
			CompanyLocalServiceUtil.class);
	private final MockedStatic<ConfigurationProviderUtil>
		_configurationProviderUtilMockedStatic = Mockito.mockStatic(
			ConfigurationProviderUtil.class);
	private Path _externalFileDirPath;
	private Path _filePath;
	private String _webId;

}