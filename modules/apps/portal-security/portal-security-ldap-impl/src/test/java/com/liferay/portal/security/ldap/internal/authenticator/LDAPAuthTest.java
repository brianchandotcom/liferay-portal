/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.security.ldap.internal.authenticator;

import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.security.auth.Authenticator;
import com.liferay.portal.kernel.security.ldap.LDAPSettings;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.util.PropsValuesTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.security.ldap.SafeLdapContext;
import com.liferay.portal.security.ldap.SafeLdapFilter;
import com.liferay.portal.security.ldap.SafeLdapName;
import com.liferay.portal.security.ldap.SafePortalLDAP;
import com.liferay.portal.security.ldap.authenticator.configuration.LDAPAuthConfiguration;
import com.liferay.portal.security.ldap.configuration.ConfigurationProvider;
import com.liferay.portal.security.ldap.configuration.LDAPServerConfiguration;
import com.liferay.portal.security.ldap.constants.LDAPConstants;
import com.liferay.portal.security.ldap.exportimport.LDAPUserImporter;
import com.liferay.portal.security.ldap.exportimport.configuration.LDAPImportConfiguration;
import com.liferay.portal.security.ldap.validator.LDAPFilterValidator;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.util.Properties;

import javax.naming.NamingEnumeration;
import javax.naming.directory.Attributes;
import javax.naming.directory.BasicAttributes;
import javax.naming.directory.SearchControls;
import javax.naming.directory.SearchResult;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.Mockito;

/**
 * @author Manuele Castro
 */
public class LDAPAuthTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	public void testAuthenticate() throws Exception {
		ConfigurationProvider<LDAPServerConfiguration>
			ldapServerConfigurationProvider = Mockito.mock(
				ConfigurationProvider.class);

		LDAPServerConfiguration ldapServerConfiguration = Mockito.mock(
			LDAPServerConfiguration.class);

		long ldapServerId = RandomTestUtil.randomLong();

		Mockito.when(
			ldapServerConfiguration.ldapServerId()
		).thenReturn(
			ldapServerId
		);

		Mockito.when(
			ldapServerConfiguration.authSearchFilter()
		).thenReturn(
			"(uid=@screen_name@)"
		);

		Mockito.when(
			ldapServerConfiguration.baseDN()
		).thenReturn(
			"dc=" + RandomTestUtil.randomString()
		);

		long companyId = RandomTestUtil.randomLong();

		Mockito.when(
			ldapServerConfigurationProvider.getConfiguration(
				companyId, ldapServerId)
		).thenReturn(
			ldapServerConfiguration
		);

		ReflectionTestUtil.setFieldValue(
			_ldapAuth, "_ldapServerConfigurationProvider",
			ldapServerConfigurationProvider);

		ReflectionTestUtil.setFieldValue(
			_ldapAuth, "_ldapFilterValidator",
			Mockito.mock(LDAPFilterValidator.class));

		LDAPSettings ldapSettings = Mockito.mock(LDAPSettings.class);

		Mockito.when(
			ldapSettings.getUserMappings(ldapServerId, companyId)
		).thenReturn(
			new Properties()
		);

		ReflectionTestUtil.setFieldValue(
			_ldapAuth, "_ldapSettings", ldapSettings);

		NamingEnumeration<SearchResult> enumeration = Mockito.mock(
			NamingEnumeration.class);

		Mockito.when(
			enumeration.hasMoreElements()
		).thenReturn(
			true
		);

		SearchResult searchResult = new SearchResult(
			StringPool.BLANK, null, new BasicAttributes());

		searchResult.setNameInNamespace("uid=" + RandomTestUtil.randomString());

		Mockito.when(
			enumeration.nextElement()
		).thenReturn(
			searchResult
		);

		SafeLdapContext safeLdapContext = Mockito.mock(SafeLdapContext.class);
		SafePortalLDAP safePortalLDAP = Mockito.mock(SafePortalLDAP.class);

		Mockito.when(
			safeLdapContext.search(
				Mockito.any(SafeLdapName.class),
				Mockito.any(SafeLdapFilter.class),
				Mockito.any(SearchControls.class))
		).thenReturn(
			enumeration
		);

		Mockito.when(
			safePortalLDAP.getSafeLdapContext(ldapServerId, companyId)
		).thenReturn(
			safeLdapContext
		);

		String password = RandomTestUtil.randomString();

		Attributes attributes = new BasicAttributes(
			"userPassword", password.getBytes());

		Mockito.when(
			safePortalLDAP.getUserAttributes(
				Mockito.eq(ldapServerId), Mockito.eq(companyId),
				Mockito.eq(safeLdapContext), Mockito.any(SafeLdapName.class))
		).thenReturn(
			attributes
		);

		ReflectionTestUtil.setFieldValue(
			_ldapAuth, "_portalLDAP", safePortalLDAP);

		ConfigurationProvider<LDAPAuthConfiguration>
			ldapAuthConfigurationProvider = Mockito.mock(
				ConfigurationProvider.class);

		LDAPAuthConfiguration ldapAuthConfiguration = Mockito.mock(
			LDAPAuthConfiguration.class);

		Mockito.when(
			ldapAuthConfiguration.method()
		).thenReturn(
			LDAPConstants.AUTH_METHOD_PASSWORD_COMPARE
		);

		Mockito.when(
			ldapAuthConfigurationProvider.getConfiguration(companyId)
		).thenReturn(
			ldapAuthConfiguration
		);

		ReflectionTestUtil.setFieldValue(
			_ldapAuth, "_ldapAuthConfigurationProvider",
			ldapAuthConfigurationProvider);

		ConfigurationProvider<LDAPImportConfiguration>
			ldapImportConfigurationProvider = Mockito.mock(
				ConfigurationProvider.class);

		Mockito.when(
			ldapImportConfigurationProvider.getConfiguration(companyId)
		).thenReturn(
			Mockito.mock(LDAPImportConfiguration.class)
		);

		ReflectionTestUtil.setFieldValue(
			_ldapAuth, "_ldapImportConfigurationProvider",
			ldapImportConfigurationProvider);

		LDAPUserImporter ldapUserImporter = Mockito.mock(
			LDAPUserImporter.class);

		Mockito.when(
			ldapUserImporter.importUser(
				ldapServerId, companyId, safeLdapContext, attributes, password)
		).thenReturn(
			Mockito.mock(User.class)
		);

		ReflectionTestUtil.setFieldValue(
			_ldapAuth, "_ldapUserImporter", ldapUserImporter);

		Assert.assertEquals(
			Authenticator.FAILURE,
			_authenticate(
				companyId, ldapServerId, RandomTestUtil.randomString()));

		Mockito.verify(
			ldapUserImporter, Mockito.never()
		).importUser(
			Mockito.anyLong(), Mockito.anyLong(),
			Mockito.any(SafeLdapContext.class), Mockito.any(Attributes.class),
			Mockito.nullable(String.class)
		);

		Assert.assertEquals(
			Authenticator.SUCCESS,
			_authenticate(companyId, ldapServerId, password));
	}

	@Test
	public void testGetAuthenticatedResult() {
		ConfigurationProvider<LDAPImportConfiguration>
			ldapImportConfigurationProvider = Mockito.mock(
				ConfigurationProvider.class);

		LDAPImportConfiguration ldapImportConfiguration = Mockito.mock(
			LDAPImportConfiguration.class);

		Mockito.when(
			ldapImportConfigurationProvider.getConfiguration(Mockito.anyLong())
		).thenReturn(
			ldapImportConfiguration
		);

		ReflectionTestUtil.setFieldValue(
			_ldapAuth, "_ldapImportConfigurationProvider",
			ldapImportConfigurationProvider);

		String password = RandomTestUtil.randomString(13);

		Assert.assertEquals(
			Authenticator.SKIP_LIFERAY_CHECK,
			_getAuthenticatedResult(password));

		Mockito.when(
			ldapImportConfiguration.importUserPasswordEnabled()
		).thenReturn(
			true
		);

		Assert.assertEquals(
			Authenticator.SUCCESS, _getAuthenticatedResult(password));

		try (SafeCloseable safeCloseable =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"FIPS_ENABLED", true)) {

			Assert.assertEquals(
				Authenticator.SUCCESS,
				_getAuthenticatedResult(RandomTestUtil.randomString(14)));
			Assert.assertEquals(
				Authenticator.SKIP_LIFERAY_CHECK,
				_getAuthenticatedResult(password));
		}
	}

	private int _authenticate(
		long companyId, long ldapServerId, String password) {

		return ReflectionTestUtil.invoke(
			_ldapAuth, "_authenticate",
			new Class<?>[] {
				long.class, long.class, String.class, String.class, long.class,
				String.class
			},
			ldapServerId, companyId, RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), RandomTestUtil.randomLong(),
			password);
	}

	private int _getAuthenticatedResult(String password) {
		return ReflectionTestUtil.invoke(
			_ldapAuth, "_getAuthenticatedResult",
			new Class<?>[] {long.class, String.class},
			RandomTestUtil.randomLong(), password);
	}

	private static final LDAPAuth _ldapAuth = new LDAPAuth();

}