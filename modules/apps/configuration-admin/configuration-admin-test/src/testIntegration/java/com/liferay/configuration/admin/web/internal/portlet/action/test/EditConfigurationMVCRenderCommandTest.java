/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.configuration.admin.web.internal.portlet.action.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.configuration.admin.constants.ConfigurationAdminPortletKeys;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.configuration.metatype.annotations.ExtendedObjectClassDefinition;
import com.liferay.portal.configuration.test.util.ConfigurationTestUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.portlet.PortletConfigFactoryUtil;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCRenderCommand;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.PortletLocalService;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletRenderRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletRenderResponse;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.kernel.util.JavaConstants;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.osgi.service.cm.Configuration;
import org.osgi.service.cm.ConfigurationAdmin;

/**
 * @author Thiago Buarque
 */
@RunWith(Arquillian.class)
public class EditConfigurationMVCRenderCommandTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Test
	public void testRender() throws Exception {
		Configuration configuration = _configurationAdmin.getConfiguration(
			_PID, StringPool.QUESTION);

		configuration.update(
			HashMapDictionaryBuilder.<String, Object>put(
				"marker", RandomTestUtil.randomString()
			).build());

		MockLiferayPortletRenderRequest mockLiferayPortletRenderRequest =
			_getMockLiferayPortletRenderRequest(
				ConfigurationAdminPortletKeys.INSTANCE_SETTINGS,
				_getThemeDisplay());

		mockLiferayPortletRenderRequest.setParameter(
			"factoryPid",
			"com.liferay.captcha.configuration.CaptchaConfiguration");
		mockLiferayPortletRenderRequest.setParameter("pid", _PID);

		Assert.assertEquals(
			"/error.jsp",
			_mvcRenderCommand.render(
				mockLiferayPortletRenderRequest,
				new MockLiferayPortletRenderResponse()));

		configuration.delete();

		_testRenderWithCompanyConfiguration();
		_testRenderWithGroupConfiguration();
	}

	private MockLiferayPortletRenderRequest _getMockLiferayPortletRenderRequest(
			String portletId, ThemeDisplay themeDisplay)
		throws Exception {

		MockLiferayPortletRenderRequest mockLiferayPortletRenderRequest =
			new MockLiferayPortletRenderRequest();

		mockLiferayPortletRenderRequest.setAttribute(
			JavaConstants.JAKARTA_PORTLET_CONFIG,
			PortletConfigFactoryUtil.create(
				_portletLocalService.getPortletById(portletId), null));
		mockLiferayPortletRenderRequest.setAttribute(
			WebKeys.THEME_DISPLAY, themeDisplay);

		return mockLiferayPortletRenderRequest;
	}

	private ThemeDisplay _getThemeDisplay() throws Exception {
		ThemeDisplay themeDisplay = new ThemeDisplay();

		themeDisplay.setCompany(
			_companyLocalService.getCompany(TestPropsValues.getCompanyId()));
		themeDisplay.setLocale(LocaleUtil.US);
		themeDisplay.setUser(TestPropsValues.getUser());

		return themeDisplay;
	}

	private String _render(
			String pid, String portletId, ThemeDisplay themeDisplay)
		throws Exception {

		MockLiferayPortletRenderRequest mockLiferayPortletRenderRequest =
			_getMockLiferayPortletRenderRequest(portletId, themeDisplay);

		mockLiferayPortletRenderRequest.setParameter(
			"factoryPid", _COOKIES_PREFERENCE_HANDLING_CONFIGURATION_PID);
		mockLiferayPortletRenderRequest.setParameter("pid", pid);

		return _mvcRenderCommand.render(
			mockLiferayPortletRenderRequest,
			new MockLiferayPortletRenderResponse());
	}

	private void _testRenderWithCompanyConfiguration() throws Exception {
		String pid = ConfigurationTestUtil.createFactoryConfiguration(
			_COOKIES_PREFERENCE_HANDLING_CONFIGURATION_PID + ".scoped",
			HashMapDictionaryBuilder.<String, Object>put(
				ExtendedObjectClassDefinition.Scope.COMPANY.getPropertyKey(),
				TestPropsValues.getCompanyId()
			).put(
				"enabled", true
			).build());

		try {
			Assert.assertEquals(
				"/edit_configuration.jsp",
				_render(
					pid, ConfigurationAdminPortletKeys.INSTANCE_SETTINGS,
					_getThemeDisplay()));
		}
		finally {
			ConfigurationTestUtil.deleteFactoryConfiguration(
				pid,
				_COOKIES_PREFERENCE_HANDLING_CONFIGURATION_PID + ".scoped");
		}
	}

	private void _testRenderWithGroupConfiguration() throws Exception {
		Group group = GroupTestUtil.addGroup();

		String pid = ConfigurationTestUtil.createFactoryConfiguration(
			_COOKIES_PREFERENCE_HANDLING_CONFIGURATION_PID + ".scoped",
			HashMapDictionaryBuilder.<String, Object>put(
				ExtendedObjectClassDefinition.Scope.COMPANY.getPropertyKey(),
				group.getCompanyId()
			).put(
				ExtendedObjectClassDefinition.Scope.GROUP.getPropertyKey(),
				group.getGroupId()
			).put(
				"enabled", true
			).build());

		try {
			ThemeDisplay themeDisplay = _getThemeDisplay();

			themeDisplay.setScopeGroupId(group.getGroupId());

			Assert.assertEquals(
				"/edit_configuration.jsp",
				_render(
					pid, ConfigurationAdminPortletKeys.SITE_SETTINGS,
					themeDisplay));
		}
		finally {
			ConfigurationTestUtil.deleteFactoryConfiguration(
				pid,
				_COOKIES_PREFERENCE_HANDLING_CONFIGURATION_PID + ".scoped");

			GroupTestUtil.deleteGroup(group);
		}
	}

	private static final String _COOKIES_PREFERENCE_HANDLING_CONFIGURATION_PID =
		"com.liferay.cookies.configuration." +
			"CookiesPreferenceHandlingConfiguration";

	private static final String _PID =
		"com.liferay.portal.template.freemarker.configuration." +
			"FreeMarkerEngineConfiguration";

	@Inject
	private CompanyLocalService _companyLocalService;

	@Inject
	private ConfigurationAdmin _configurationAdmin;

	@Inject(
		filter = "mvc.command.name=/configuration_admin/edit_configuration",
		type = MVCRenderCommand.class
	)
	private MVCRenderCommand _mvcRenderCommand;

	@Inject
	private PortletLocalService _portletLocalService;

}