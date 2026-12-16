/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.elasticsearch8.internal.sidecar;

import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.search.elasticsearch8.internal.configuration.ElasticsearchConfigurationWrapper;
import com.liferay.portal.test.log.LogCapture;
import com.liferay.portal.test.log.LogEntry;
import com.liferay.portal.test.log.LoggerTestUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;

import java.util.List;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.Mockito;

/**
 * @author Shuyang Zhou
 */
public class SidecarTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() throws Exception {
		_sidecarHomePath = Files.createTempDirectory(
			RandomTestUtil.randomString());
	}

	@After
	public void tearDown() {
		PathUtil.deleteDir(_sidecarHomePath);
	}

	@Test
	public void testStartAfterFailedStart() {
		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				Sidecar.class.getName(), LoggerTestUtil.ERROR)) {

			Sidecar sidecar = new Sidecar(
				Mockito.mock(ElasticsearchConfigurationWrapper.class), null,
				_sidecarHomePath, null, null, _sidecarHomePath);

			RuntimeException runtimeException = _start(sidecar);

			Assert.assertTrue(
				runtimeException.getCause() instanceof NoSuchFileException);

			Assert.assertSame(runtimeException, _start(sidecar));

			List<LogEntry> logEntries = logCapture.getLogEntries();

			LogEntry logEntry = logEntries.get(0);

			Assert.assertEquals(
				"Elasticsearch sidecar could not be started. Search will be " +
					"unavailable. Manual installation of Elasticsearch and " +
						"activation of remote mode is recommended.",
				logEntry.getMessage());
			Assert.assertEquals(LoggerTestUtil.ERROR, logEntry.getPriority());
			Assert.assertSame(runtimeException, logEntry.getThrowable());

			Assert.assertEquals(logEntries.toString(), 1, logEntries.size());
		}
	}

	private RuntimeException _start(Sidecar sidecar) {
		try {
			sidecar.start();
		}
		catch (RuntimeException runtimeException) {
			return runtimeException;
		}

		throw new AssertionError();
	}

	private Path _sidecarHomePath;

}