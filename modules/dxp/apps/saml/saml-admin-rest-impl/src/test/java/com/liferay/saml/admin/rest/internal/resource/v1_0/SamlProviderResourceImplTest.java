/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.saml.admin.rest.internal.resource.v1_0;

import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.UnicodeProperties;
import com.liferay.portal.test.rule.LiferayUnitTestRule;
import com.liferay.saml.admin.rest.dto.v1_0.SamlProvider;
import com.liferay.saml.admin.rest.dto.v1_0.Sp;
import com.liferay.saml.constants.SamlProviderConfigurationKeys;
import com.liferay.saml.runtime.configuration.SamlProviderConfiguration;
import com.liferay.saml.runtime.configuration.SamlProviderConfigurationHelper;
import com.liferay.saml.util.PortletPropsKeys;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

/**
 * @author Jorge García Jiménez
 */
public class SamlProviderResourceImplTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() {
		PermissionChecker permissionChecker = Mockito.mock(
			PermissionChecker.class);

		Mockito.when(
			permissionChecker.isCompanyAdmin(Mockito.anyLong())
		).thenReturn(
			true
		);

		PermissionThreadLocal.setPermissionChecker(permissionChecker);

		Mockito.when(
			_samlProviderConfigurationHelper.getSamlProviderConfiguration()
		).thenReturn(
			_samlProviderConfiguration
		);

		ReflectionTestUtil.setFieldValue(
			_samlProviderResourceImpl, "_samlProviderConfigurationHelper",
			_samlProviderConfigurationHelper);
	}

	@After
	public void tearDown() {
		PermissionThreadLocal.setPermissionChecker(null);
	}

	@Test
	public void testGetSamlProvider() throws Exception {
		String host1 = RandomTestUtil.randomString();
		String host2 = RandomTestUtil.randomString();

		Mockito.when(
			_samlProviderConfiguration.hostsAllowed()
		).thenReturn(
			host1 + ", " + host2
		);

		Mockito.when(
			_samlProviderConfiguration.role()
		).thenReturn(
			SamlProviderConfigurationKeys.SAML_ROLE_SP
		);

		SamlProvider samlProvider = _samlProviderResourceImpl.getSamlProvider();

		Sp sp = samlProvider.getSp();

		Assert.assertArrayEquals(
			new String[] {host1, host2}, sp.getHostsAllowed());
	}

	@Test
	public void testPatchSamlProvider() throws Exception {
		Sp sp = new Sp();

		String host1 = RandomTestUtil.randomString();
		String host2 = RandomTestUtil.randomString();

		sp.setHostsAllowed(new String[] {host1, host2});

		UnicodeProperties unicodeProperties = _patchSamlProvider(sp);

		Assert.assertEquals(
			host1 + "," + host2,
			unicodeProperties.getProperty(
				PortletPropsKeys.SAML_SP_HOSTS_ALLOWED));

		// Without hosts allowed

		String hostsAllowed = RandomTestUtil.randomString();

		Mockito.when(
			_samlProviderConfiguration.hostsAllowed()
		).thenReturn(
			hostsAllowed
		);

		unicodeProperties = _patchSamlProvider(new Sp());

		Assert.assertEquals(
			hostsAllowed,
			unicodeProperties.getProperty(
				PortletPropsKeys.SAML_SP_HOSTS_ALLOWED));
	}

	private UnicodeProperties _patchSamlProvider(Sp sp) throws Exception {
		Mockito.clearInvocations(_samlProviderConfigurationHelper);

		SamlProvider samlProvider = new SamlProvider();

		samlProvider.setSp(sp);

		_samlProviderResourceImpl.patchSamlProvider(samlProvider);

		ArgumentCaptor<UnicodeProperties> argumentCaptor =
			ArgumentCaptor.forClass(UnicodeProperties.class);

		Mockito.verify(
			_samlProviderConfigurationHelper
		).updateProperties(
			argumentCaptor.capture()
		);

		return argumentCaptor.getValue();
	}

	private final SamlProviderConfiguration _samlProviderConfiguration =
		Mockito.mock(SamlProviderConfiguration.class);
	private final SamlProviderConfigurationHelper
		_samlProviderConfigurationHelper = Mockito.mock(
			SamlProviderConfigurationHelper.class);
	private final SamlProviderResourceImpl _samlProviderResourceImpl =
		new SamlProviderResourceImpl();

}