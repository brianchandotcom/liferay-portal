/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.batch.planner.internal.configuration.persistence.listener.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.batch.planner.configuration.BatchPlannerConfiguration;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.configuration.persistence.listener.ConfigurationModelListener;
import com.liferay.portal.configuration.persistence.listener.ConfigurationModelListenerException;
import com.liferay.portal.kernel.test.AssertUtils;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.FeatureFlagTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import java.io.File;

import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.junit.runner.RunWith;

/**
 * @author Adolfo Pérez
 */
@RunWith(Arquillian.class)
public class BatchPlannerConfigurationModelListenerTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@FeatureFlag("LPD-119190")
	@Test
	@TestInfo("LPD-119190")
	public void testOnBeforeSave() throws Exception {
		_testOnBeforeSaveWithAbsolutePath();
		_testOnBeforeSaveWithFeatureFlagDisabled();
		_testOnBeforeSaveWithLocationVariable();
		_testOnBeforeSaveWithRelativePath();
	}

	@Rule
	public TemporaryFolder temporaryFolder = new TemporaryFolder();

	private void _assertOnBeforeSaveFails(String externalFileDirectory) {
		Class<?> clazz = _configurationModelListener.getClass();

		AssertUtils.assertFailure(
			ConfigurationModelListenerException.class,
			StringBundler.concat(
				"The listener ", clazz.getName(),
				" was unable to save configuration ",
				BatchPlannerConfiguration.class.getName(),
				": External file directory must be an absolute path to a ",
				"directory"),
			() -> _onBeforeSave(externalFileDirectory));
	}

	private void _onBeforeSave(String externalFileDirectory)
		throws ConfigurationModelListenerException {

		_configurationModelListener.onBeforeSave(
			StringPool.BLANK,
			HashMapDictionaryBuilder.<String, Object>put(
				"externalFileDirectory", externalFileDirectory
			).build());
	}

	private void _testOnBeforeSaveWithAbsolutePath() throws Exception {
		File dir = temporaryFolder.newFolder();

		_onBeforeSave(dir.getAbsolutePath());

		File missingDir = new File(dir, RandomTestUtil.randomString());

		_onBeforeSave(missingDir.getAbsolutePath());

		File file = temporaryFolder.newFile();

		_assertOnBeforeSaveFails(file.getAbsolutePath());
	}

	private void _testOnBeforeSaveWithFeatureFlagDisabled() throws Exception {
		try (SafeCloseable safeCloseable =
				FeatureFlagTestUtil.setFeatureFlagsWithSafeCloseable(
					false, "LPD-119190")) {

			_onBeforeSave(RandomTestUtil.randomString());
		}
	}

	private void _testOnBeforeSaveWithLocationVariable() throws Exception {
		_onBeforeSave("${server-property://com.liferay.portal/liferay.home}");

		_assertOnBeforeSaveFails(
			"${server-property://com.liferay.portal/" +
				RandomTestUtil.randomString() + "}");
		_assertOnBeforeSaveFails(
			"${server-property://com.liferay.portal/company.default.web.id}");
	}

	private void _testOnBeforeSaveWithRelativePath() {
		_assertOnBeforeSaveFails(RandomTestUtil.randomString());
		_assertOnBeforeSaveFails(StringPool.BLANK);
	}

	@Inject(
		filter = "model.class.name=com.liferay.batch.planner.configuration.BatchPlannerConfiguration"
	)
	private ConfigurationModelListener _configurationModelListener;

}