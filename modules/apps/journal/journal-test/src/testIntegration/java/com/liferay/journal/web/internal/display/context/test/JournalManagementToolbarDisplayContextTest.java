/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.journal.web.internal.display.context.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.dynamic.data.mapping.model.DDMStructure;
import com.liferay.dynamic.data.mapping.model.DDMTemplate;
import com.liferay.dynamic.data.mapping.test.util.DDMStructureTestUtil;
import com.liferay.dynamic.data.mapping.test.util.DDMTemplateTestUtil;
import com.liferay.journal.model.JournalArticle;
import com.liferay.journal.test.util.JournalTestUtil;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.dao.search.SearchContainer;
import com.liferay.portal.kernel.language.LanguageUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.portlet.LiferayPortletURL;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCPortlet;
import com.liferay.portal.kernel.portlet.bridges.mvc.constants.MVCRenderConstants;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletRenderRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletRenderResponse;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletURL;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.JavaConstants;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.portlet.test.MockLiferayPortletContext;

import jakarta.portlet.Portlet;

import java.lang.reflect.Constructor;

import java.util.List;
import java.util.Map;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.springframework.mock.web.MockHttpServletRequest;

/**
 * @author Ben Demetrius
 */
@RunWith(Arquillian.class)
public class JournalManagementToolbarDisplayContextTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();

		_ddmStructure = DDMStructureTestUtil.addStructure(
			_group.getGroupId(), JournalArticle.class.getName());

		_ddmStructureId = String.valueOf(_ddmStructure.getStructureId());

		_ddmStructureLabel = StringBundler.concat(
			LanguageUtil.get(LocaleUtil.getDefault(), "structures"), ": ",
			_ddmStructure.getName(LocaleUtil.getDefault()));
	}

	@Test
	public void testGetFilterLabelItems() throws Exception {
		Assert.assertEquals(
			List.of(_ddmStructureLabel),
			_getFilterLabels(
				HashMapBuilder.put(
					"ddmStructureId", _ddmStructureId
				).build()));
		Assert.assertEquals(
			List.of(),
			_getFilterLabels(
				HashMapBuilder.put(
					"ddmStructureId", _ddmStructureId
				).put(
					"highlightedDDMStructureId", _ddmStructureId
				).build()));

		User user = TestPropsValues.getUser();

		Assert.assertEquals(
			List.of(
				StringBundler.concat(
					LanguageUtil.get(LocaleUtil.getDefault(), "owner"), ": ",
					user.getFullName()),
				_ddmStructureLabel),
			_getFilterLabels(_getNavigationMineParameters()));

		Assert.assertEquals(
			List.of(
				LanguageUtil.get(LocaleUtil.getDefault(), "recent[items]"),
				_ddmStructureLabel),
			_getFilterLabels(_getNavigationRecentParameters()));
	}

	@Test
	public void testGetFilterNavigationDropdownItems() throws Exception {
		Assert.assertFalse(
			_isFilterNavigationDropdownItemActive(
				"all",
				HashMapBuilder.put(
					"ddmStructureId", _ddmStructureId
				).build()));
		Assert.assertTrue(
			_isFilterNavigationDropdownItemActive(
				"structures",
				HashMapBuilder.put(
					"ddmStructureId", _ddmStructureId
				).build()));
		Assert.assertTrue(
			_isFilterNavigationDropdownItemActive(
				"structures", _getNavigationMineParameters()));
		Assert.assertTrue(
			_isFilterNavigationDropdownItemActive(
				"structures", _getNavigationRecentParameters()));
		Assert.assertFalse(
			_isFilterNavigationDropdownItemActive(
				"structures",
				HashMapBuilder.put(
					"navigation", "recent"
				).put(
					"navigationRecent", "true"
				).build()));
	}

	@Test
	public void testGetSearchContainer() throws Exception {
		JournalArticle journalArticle = _addJournalArticle(_ddmStructure);

		_addJournalArticle(
			DDMStructureTestUtil.addStructure(
				_group.getGroupId(), JournalArticle.class.getName()));

		_testGetSearchContainer(_getNavigationMineParameters(), journalArticle);
		_testGetSearchContainer(
			_getNavigationRecentParameters(), journalArticle);

		SearchContainer<?> searchContainer = ReflectionTestUtil.getFieldValue(
			_getJournalManagementToolbarDisplayContext(
				HashMapBuilder.put(
					"ddmStructureId", _ddmStructureId
				).put(
					"highlightedDDMStructureId", _ddmStructureId
				).build()),
			"searchContainer");

		LiferayPortletURL liferayPortletURL =
			(LiferayPortletURL)searchContainer.getIteratorURL();

		Assert.assertNull(liferayPortletURL.getParameter("ddmStructureId"));
	}

	@Test
	public void testIsDisabled() throws Exception {
		Assert.assertFalse(
			ReflectionTestUtil.invoke(
				_getJournalManagementToolbarDisplayContext(
					HashMapBuilder.put(
						"ddmStructureId", _ddmStructureId
					).build()),
				"isDisabled", new Class<?>[0]));
	}

	private JournalArticle _addJournalArticle(DDMStructure ddmStructure)
		throws Exception {

		DDMTemplate ddmTemplate = DDMTemplateTestUtil.addTemplate(
			_group.getGroupId(), ddmStructure.getStructureId(),
			PortalUtil.getClassNameId(JournalArticle.class));

		return JournalTestUtil.addArticleWithXMLContent(
			_group.getGroupId(),
			DDMStructureTestUtil.getSampleStructuredContent(),
			ddmStructure.getStructureKey(), ddmTemplate.getTemplateKey());
	}

	private List<String> _getFilterLabels(Map<String, String> parameters)
		throws Exception {

		List<Map<String, Object>> filterLabelItems = ReflectionTestUtil.invoke(
			_getJournalManagementToolbarDisplayContext(parameters),
			"getFilterLabelItems", new Class<?>[0]);

		return TransformUtil.transform(
			filterLabelItems, labelItem -> (String)labelItem.get("label"));
	}

	private Object _getJournalManagementToolbarDisplayContext(
			Map<String, String> parameters)
		throws Exception {

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setParameters(parameters);

		MockLiferayPortletRenderRequest mockLiferayPortletRenderRequest =
			new MockLiferayPortletRenderRequest(mockHttpServletRequest);

		mockHttpServletRequest.removeAttribute(
			JavaConstants.JAKARTA_PORTLET_CONFIG);

		mockLiferayPortletRenderRequest.setAttribute(
			StringBundler.concat(
				mockLiferayPortletRenderRequest.getPortletName(), "-",
				WebKeys.CURRENT_PORTLET_URL),
			new MockLiferayPortletURL());

		String path = "/view.jsp";

		mockLiferayPortletRenderRequest.setAttribute(
			MVCRenderConstants.
				PORTLET_CONTEXT_OVERRIDE_REQUEST_ATTIBUTE_NAME_PREFIX + path,
			new MockLiferayPortletContext(path));

		ThemeDisplay themeDisplay = new ThemeDisplay();

		themeDisplay.setCompany(
			_companyLocalService.getCompany(_group.getCompanyId()));
		themeDisplay.setLocale(LocaleUtil.getDefault());
		themeDisplay.setPermissionChecker(
			PermissionCheckerFactoryUtil.create(TestPropsValues.getUser()));
		themeDisplay.setScopeGroupId(_group.getGroupId());
		themeDisplay.setSiteGroupId(_group.getGroupId());
		themeDisplay.setUser(TestPropsValues.getUser());

		mockLiferayPortletRenderRequest.setAttribute(
			WebKeys.THEME_DISPLAY, themeDisplay);

		mockLiferayPortletRenderRequest.setParameter("mvcPath", path);

		MockLiferayPortletRenderResponse mockLiferayPortletRenderResponse =
			new MockLiferayPortletRenderResponse();
		MVCPortlet mvcPortlet = (MVCPortlet)_portlet;

		mvcPortlet.render(
			mockLiferayPortletRenderRequest, mockLiferayPortletRenderResponse);

		Class<?> clazz = _portlet.getClass();

		ClassLoader classLoader = clazz.getClassLoader();

		Class<?> displayContextClass = classLoader.loadClass(
			"com.liferay.journal.web.internal.display.context." +
				"JournalManagementToolbarDisplayContext");

		Constructor<?>[] constructors = displayContextClass.getConstructors();

		return constructors[0].newInstance(
			mockLiferayPortletRenderRequest.getHttpServletRequest(),
			mockLiferayPortletRenderRequest, mockLiferayPortletRenderResponse,
			mockLiferayPortletRenderRequest.getAttribute(
				"com.liferay.journal.web.internal.display.context." +
					"JournalDisplayContext"),
			mockLiferayPortletRenderRequest.getAttribute("TRASH_HELPER"));
	}

	private Map<String, String> _getNavigationMineParameters() {
		return HashMapBuilder.put(
			"ddmStructureId", _ddmStructureId
		).put(
			"navigation", "mine"
		).put(
			"navigationMine", "true"
		).build();
	}

	private Map<String, String> _getNavigationRecentParameters() {
		return HashMapBuilder.put(
			"ddmStructureId", _ddmStructureId
		).put(
			"navigation", "recent"
		).put(
			"navigationRecent", "true"
		).build();
	}

	private boolean _isFilterNavigationDropdownItemActive(
			String key, Map<String, String> parameters)
		throws Exception {

		List<Map<String, Object>> dropdownItems = ReflectionTestUtil.invoke(
			_getJournalManagementToolbarDisplayContext(parameters),
			"getFilterNavigationDropdownItems", new Class<?>[0]);

		String label = LanguageUtil.get(LocaleUtil.getDefault(), key);

		for (Map<String, Object> dropdownItem : dropdownItems) {
			if (label.equals(dropdownItem.get("label"))) {
				return (Boolean)dropdownItem.get("active");
			}
		}

		throw new AssertionError("No dropdown item was labeled " + label);
	}

	private void _testGetSearchContainer(
			Map<String, String> parameters, JournalArticle journalArticle)
		throws Exception {

		SearchContainer<?> searchContainer = ReflectionTestUtil.getFieldValue(
			_getJournalManagementToolbarDisplayContext(parameters),
			"searchContainer");

		LiferayPortletURL liferayPortletURL =
			(LiferayPortletURL)searchContainer.getIteratorURL();

		Assert.assertEquals(
			_ddmStructureId, liferayPortletURL.getParameter("ddmStructureId"));

		Assert.assertEquals(
			List.of(journalArticle.getArticleId()),
			TransformUtil.transform(
				searchContainer.getResults(),
				result -> {
					JournalArticle resultJournalArticle =
						(JournalArticle)result;

					return resultJournalArticle.getArticleId();
				}));
	}

	@Inject
	private CompanyLocalService _companyLocalService;

	private DDMStructure _ddmStructure;
	private String _ddmStructureId;
	private String _ddmStructureLabel;

	@DeleteAfterTestRun
	private Group _group;

	@Inject(
		filter = "component.name=com.liferay.journal.web.internal.portlet.JournalPortlet"
	)
	private Portlet _portlet;

}