/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.opensearch2.internal.configuration.admin.definition.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.configuration.admin.definition.ConfigurationFieldOptionsProvider;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import java.util.Objects;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Selena Aungst
 */
@RunWith(Arquillian.class)
public class ConnectionIdConfigurationFieldOptionsProviderTest {

	@ClassRule
	@Rule
	public static final LiferayIntegrationTestRule liferayIntegrationTestRule =
		new LiferayIntegrationTestRule();

	@Test
	public void testGetOptions() {
		Assert.assertTrue(
			ListUtil.exists(
				_configurationFieldOptionsProvider.getOptions(),
				option -> Objects.equals(option.getValue(), "REMOTE")));
	}

	@Inject(
		filter = "(&(configuration.field.name=remoteClusterConnectionId)(configuration.pid=com.liferay.portal.search.opensearch2.configuration.OpenSearchConfiguration))"
	)
	private ConfigurationFieldOptionsProvider
		_configurationFieldOptionsProvider;

}