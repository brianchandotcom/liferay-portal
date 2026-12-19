/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.asset.categories.admin.web.internal.portlet.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.asset.display.page.constants.AssetDisplayPageConstants;
import com.liferay.asset.display.page.model.AssetDisplayPageEntry;
import com.liferay.asset.display.page.service.AssetDisplayPageEntryLocalService;
import com.liferay.asset.kernel.exception.NoSuchCategoryException;
import com.liferay.asset.kernel.model.AssetCategory;
import com.liferay.asset.kernel.model.AssetCategoryConstants;
import com.liferay.asset.kernel.model.AssetVocabulary;
import com.liferay.asset.kernel.service.AssetCategoryLocalService;
import com.liferay.asset.kernel.service.AssetVocabularyLocalService;
import com.liferay.depot.constants.DepotConstants;
import com.liferay.depot.model.DepotEntry;
import com.liferay.depot.service.DepotEntryGroupRelLocalService;
import com.liferay.depot.service.DepotEntryLocalService;
import com.liferay.layout.page.template.constants.LayoutPageTemplateEntryTypeConstants;
import com.liferay.layout.page.template.model.LayoutPageTemplateEntry;
import com.liferay.layout.page.template.service.LayoutPageTemplateEntryLocalService;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCActionCommand;
import com.liferay.portal.kernel.portlet.bridges.mvc.constants.MVCRenderConstants;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.servlet.SessionErrors;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionResponse;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletRenderRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletRenderResponse;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portlet.test.MockLiferayPortletContext;

import jakarta.portlet.ActionRequest;
import jakarta.portlet.ActionResponse;
import jakarta.portlet.Portlet;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Rubén Pulido
 */
@RunWith(Arquillian.class)
public class AssetCategoryAdminPortletTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		_group1 = GroupTestUtil.addGroup();
		_group2 = GroupTestUtil.addGroup();

		_company = _companyLocalService.getCompany(_group1.getCompanyId());

		_siteAdministratorUser = UserTestUtil.addGroupAdminUser(_group1);
		_user = UserTestUtil.getAdminUser(_company.getCompanyId());
	}

	@Test
	@TestInfo("LPD-120855")
	public void testRender() throws Exception {
		_testRenderWithAssetCategory("/edit_asset_category.jsp", "categoryId");
		_testRenderWithAssetCategory(
			"/edit_asset_category.jsp", "parentCategoryId");
		_testRenderWithAssetCategory("/view.jsp", "categoryId");
		_testRenderWithAssetVocabulary();
		_testRenderWithDepotEntry();
		_testRenderWithGroup(_company.getGroupId());
		_testRenderWithGroup(_group1.getGroupId());
		_testRenderWithNonexistentAssetCategory();
	}

	@Test
	public void testSetCategoryDisplayPageTemplateForSubcategories()
		throws Exception {

		List<AssetCategory> assetCategories = new ArrayList<>();

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(
				_group1.getGroupId(), TestPropsValues.getUserId());

		AssetVocabulary assetVocabulary =
			_assetVocabularyLocalService.addVocabulary(
				TestPropsValues.getUserId(), _group1.getGroupId(),
				RandomTestUtil.randomString(), serviceContext);

		AssetCategory parentAssetCategory =
			_assetCategoryLocalService.addCategory(
				TestPropsValues.getUserId(), _group1.getGroupId(),
				RandomTestUtil.randomString(),
				assetVocabulary.getVocabularyId(), serviceContext);

		AssetCategory childAssetCategory1 =
			_assetCategoryLocalService.addCategory(
				null, TestPropsValues.getUserId(), _group1.getGroupId(),
				parentAssetCategory.getCategoryId(),
				HashMapBuilder.put(
					LocaleUtil.US, RandomTestUtil.randomString()
				).build(),
				null, assetVocabulary.getVocabularyId(), false, null,
				serviceContext);

		assetCategories.add(childAssetCategory1);

		AssetCategory childAssetCategory2 =
			_assetCategoryLocalService.addCategory(
				null, TestPropsValues.getUserId(), _group1.getGroupId(),
				parentAssetCategory.getCategoryId(),
				HashMapBuilder.put(
					LocaleUtil.US, RandomTestUtil.randomString()
				).build(),
				null, assetVocabulary.getVocabularyId(), false, null,
				serviceContext);

		assetCategories.add(childAssetCategory2);

		_testSetCategoryDisplayPageTemplate(assetCategories);
	}

	@Test
	public void testSetCategoryDisplayPageTemplateForTopLevelCategories()
		throws Exception {

		List<AssetCategory> assetCategories = new ArrayList<>();

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(
				_group1.getGroupId(), TestPropsValues.getUserId());

		AssetVocabulary assetVocabulary =
			_assetVocabularyLocalService.addVocabulary(
				TestPropsValues.getUserId(), _group1.getGroupId(),
				RandomTestUtil.randomString(), serviceContext);

		AssetCategory assetCategory1 = _assetCategoryLocalService.addCategory(
			TestPropsValues.getUserId(), _group1.getGroupId(),
			RandomTestUtil.randomString(), assetVocabulary.getVocabularyId(),
			serviceContext);

		assetCategories.add(assetCategory1);

		AssetCategory assetCategory2 = _assetCategoryLocalService.addCategory(
			TestPropsValues.getUserId(), _group1.getGroupId(),
			RandomTestUtil.randomString(), assetVocabulary.getVocabularyId(),
			serviceContext);

		assetCategories.add(assetCategory2);

		_testSetCategoryDisplayPageTemplate(assetCategories);
	}

	private AssetCategory _addAssetCategory(
			long groupId, long parentCategoryId, long vocabularyId)
		throws Exception {

		return _assetCategoryLocalService.addCategory(
			null, TestPropsValues.getUserId(), groupId, parentCategoryId,
			HashMapBuilder.put(
				LocaleUtil.getSiteDefault(), RandomTestUtil.randomString()
			).build(),
			null, vocabularyId, false, null,
			ServiceContextTestUtil.getServiceContext(groupId));
	}

	private AssetVocabulary _addAssetVocabulary(long groupId) throws Exception {
		return _assetVocabularyLocalService.addVocabulary(
			TestPropsValues.getUserId(), groupId, RandomTestUtil.randomString(),
			ServiceContextTestUtil.getServiceContext(groupId));
	}

	private void _assertRender(
			String className, long classPK, String mvcPath, String name)
		throws Exception {

		Assert.assertTrue(
			SessionErrors.isEmpty(
				_render(mvcPath, Collections.singletonMap(name, classPK))));

		RoleTestUtil.removeResourcePermission(
			RoleConstants.GUEST, className, ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(classPK), ActionKeys.VIEW);

		Assert.assertTrue(
			SessionErrors.contains(
				_render(mvcPath, Collections.singletonMap(name, classPK)),
				PrincipalException.MustHavePermission.class.getName()));
	}

	private MockLiferayPortletRenderRequest _render(
			String mvcPath, Map<String, Long> parameters)
		throws Exception {

		MockLiferayPortletRenderRequest mockLiferayPortletRenderRequest =
			new MockLiferayPortletRenderRequest();

		mockLiferayPortletRenderRequest.setAttribute(
			MVCRenderConstants.
				PORTLET_CONTEXT_OVERRIDE_REQUEST_ATTIBUTE_NAME_PREFIX +
					"/error.jsp",
			new MockLiferayPortletContext("/error.jsp"));
		mockLiferayPortletRenderRequest.setAttribute(
			MVCRenderConstants.
				PORTLET_CONTEXT_OVERRIDE_REQUEST_ATTIBUTE_NAME_PREFIX + mvcPath,
			new MockLiferayPortletContext(mvcPath));
		mockLiferayPortletRenderRequest.setParameter("mvcPath", mvcPath);

		for (Map.Entry<String, Long> entry : parameters.entrySet()) {
			mockLiferayPortletRenderRequest.setParameter(
				entry.getKey(), String.valueOf(entry.getValue()));
		}

		ThemeDisplay themeDisplay = new ThemeDisplay();

		PermissionChecker permissionChecker =
			PermissionCheckerFactoryUtil.create(_siteAdministratorUser);

		themeDisplay.setPermissionChecker(permissionChecker);

		mockLiferayPortletRenderRequest.setAttribute(
			WebKeys.THEME_DISPLAY, themeDisplay);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_siteAdministratorUser, permissionChecker)) {

			_portlet.render(
				mockLiferayPortletRenderRequest,
				new MockLiferayPortletRenderResponse());
		}

		return mockLiferayPortletRenderRequest;
	}

	private void _testRenderWithAssetCategory(String mvcPath, String name)
		throws Exception {

		AssetVocabulary assetVocabulary = _addAssetVocabulary(
			_group2.getGroupId());

		AssetCategory assetCategory = _addAssetCategory(
			_group2.getGroupId(),
			AssetCategoryConstants.DEFAULT_PARENT_CATEGORY_ID,
			assetVocabulary.getVocabularyId());

		_assertRender(
			AssetCategory.class.getName(), assetCategory.getCategoryId(),
			mvcPath, name);
	}

	private void _testRenderWithAssetVocabulary() throws Exception {
		AssetVocabulary assetVocabulary = _addAssetVocabulary(
			_group2.getGroupId());

		_assertRender(
			AssetVocabulary.class.getName(), assetVocabulary.getVocabularyId(),
			"/view.jsp", "vocabularyId");
	}

	private void _testRenderWithDepotEntry() throws Exception {
		DepotEntry depotEntry = _depotEntryLocalService.addDepotEntry(
			HashMapBuilder.put(
				LocaleUtil.getDefault(), RandomTestUtil.randomString()
			).build(),
			HashMapBuilder.put(
				LocaleUtil.getDefault(), RandomTestUtil.randomString()
			).build(),
			DepotConstants.TYPE_ASSET_LIBRARY,
			ServiceContextTestUtil.getServiceContext());

		_depotEntryGroupRelLocalService.addDepotEntryGroupRel(
			depotEntry.getDepotEntryId(), _group1.getGroupId());

		_testRenderWithGroup(depotEntry.getGroupId());
	}

	private void _testRenderWithGroup(long groupId) throws Exception {
		AssetVocabulary assetVocabulary = _addAssetVocabulary(groupId);

		AssetCategory parentAssetCategory = _addAssetCategory(
			groupId, AssetCategoryConstants.DEFAULT_PARENT_CATEGORY_ID,
			assetVocabulary.getVocabularyId());

		Map<String, Long> parameters = HashMapBuilder.put(
			"categoryId",
			() -> {
				AssetCategory assetCategory = _addAssetCategory(
					groupId, parentAssetCategory.getCategoryId(),
					assetVocabulary.getVocabularyId());

				return assetCategory.getCategoryId();
			}
		).put(
			"parentCategoryId", parentAssetCategory.getCategoryId()
		).put(
			"vocabularyId", assetVocabulary.getVocabularyId()
		).build();

		Assert.assertTrue(
			SessionErrors.isEmpty(
				_render("/edit_asset_category.jsp", parameters)));
		Assert.assertTrue(
			SessionErrors.isEmpty(_render("/view.jsp", parameters)));
	}

	private void _testRenderWithNonexistentAssetCategory() throws Exception {
		Assert.assertTrue(
			SessionErrors.contains(
				_render(
					"/edit_asset_category.jsp",
					Collections.singletonMap(
						"categoryId", RandomTestUtil.randomLong())),
				NoSuchCategoryException.class.getName()));
	}

	private void _testSetCategoryDisplayPageTemplate(
			List<AssetCategory> assetCategories)
		throws Exception {

		LayoutPageTemplateEntry layoutPageTemplateEntry =
			_layoutPageTemplateEntryLocalService.addLayoutPageTemplateEntry(
				null, TestPropsValues.getUserId(), _group1.getGroupId(), 0,
				null, 0, null, RandomTestUtil.randomString(),
				LayoutPageTemplateEntryTypeConstants.DISPLAY_PAGE, 0, true, 0,
				0, 0, WorkflowConstants.STATUS_APPROVED, new ServiceContext());

		MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
			new MockLiferayPortletActionRequest();

		mockLiferayPortletActionRequest.addParameter(
			"assetDisplayPageId",
			String.valueOf(
				layoutPageTemplateEntry.getLayoutPageTemplateEntryId()));
		mockLiferayPortletActionRequest.addParameter(
			"categoryIds",
			TransformUtil.transformToArray(
				assetCategories,
				assetCategory -> String.valueOf(assetCategory.getCategoryId()),
				String.class));
		mockLiferayPortletActionRequest.addParameter(
			"displayPageType",
			String.valueOf(AssetDisplayPageConstants.TYPE_SPECIFIC));

		ThemeDisplay themeDisplay = new ThemeDisplay();

		themeDisplay.setCompany(_company);
		themeDisplay.setPermissionChecker(
			PermissionCheckerFactoryUtil.create(_user));
		themeDisplay.setScopeGroupId(_group1.getGroupId());
		themeDisplay.setUser(_user);

		mockLiferayPortletActionRequest.setAttribute(
			WebKeys.THEME_DISPLAY, themeDisplay);

		ReflectionTestUtil.invoke(
			_mvcActionCommand, "doProcessAction",
			new Class<?>[] {ActionRequest.class, ActionResponse.class},
			mockLiferayPortletActionRequest,
			new MockLiferayPortletActionResponse());

		long classNameId = _portal.getClassNameId(
			AssetCategory.class.getName());

		for (AssetCategory assetCategory : assetCategories) {
			AssetDisplayPageEntry assetDisplayPageEntry =
				_assetDisplayPageEntryLocalService.fetchAssetDisplayPageEntry(
					themeDisplay.getScopeGroupId(), classNameId,
					assetCategory.getCategoryId());

			Assert.assertEquals(
				layoutPageTemplateEntry.getLayoutPageTemplateEntryId(),
				assetDisplayPageEntry.getLayoutPageTemplateEntryId());
			Assert.assertEquals(
				AssetDisplayPageConstants.TYPE_SPECIFIC,
				assetDisplayPageEntry.getType());
		}
	}

	@Inject
	private AssetCategoryLocalService _assetCategoryLocalService;

	@Inject
	private AssetDisplayPageEntryLocalService
		_assetDisplayPageEntryLocalService;

	@Inject
	private AssetVocabularyLocalService _assetVocabularyLocalService;

	private Company _company;

	@Inject
	private CompanyLocalService _companyLocalService;

	@Inject
	private DepotEntryGroupRelLocalService _depotEntryGroupRelLocalService;

	@Inject
	private DepotEntryLocalService _depotEntryLocalService;

	@DeleteAfterTestRun
	private Group _group1;

	@DeleteAfterTestRun
	private Group _group2;

	@Inject
	private LayoutPageTemplateEntryLocalService
		_layoutPageTemplateEntryLocalService;

	@Inject(
		filter = "mvc.command.name=/asset_categories_admin/set_asset_category_display_page_template"
	)
	private MVCActionCommand _mvcActionCommand;

	@Inject
	private Portal _portal;

	@Inject(
		filter = "component.name=com.liferay.asset.categories.admin.web.internal.portlet.AssetCategoryAdminPortlet"
	)
	private Portlet _portlet;

	@DeleteAfterTestRun
	private User _siteAdministratorUser;

	private User _user;

}