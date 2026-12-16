/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.asset.publisher.internal.portlet.action.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.asset.kernel.AssetRendererFactoryRegistryUtil;
import com.liferay.asset.kernel.model.AssetRendererFactory;
import com.liferay.asset.kernel.model.ClassTypeReader;
import com.liferay.dynamic.data.mapping.model.DDMStructure;
import com.liferay.dynamic.data.mapping.test.util.DDMStructureTestUtil;
import com.liferay.journal.model.JournalArticle;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.RoleConstants;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCRenderCommand;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCResourceCommand;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.ResourceActionsUtil;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletRenderRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletRenderResponse;
import com.liferay.portal.kernel.test.portlet.MockLiferayResourceRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayResourceResponse;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import jakarta.portlet.PortletException;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.function.ThrowingRunnable;
import org.junit.runner.RunWith;

/**
 * @author Brian Wulbern
 */
@RunWith(Arquillian.class)
public class SelectStructureFieldMVCRenderCommandTest {

	@ClassRule
	@Rule
	public static final LiferayIntegrationTestRule liferayIntegrationTestRule =
		new LiferayIntegrationTestRule();

	@Test
	public void testRender() throws Exception {
		Group group = GroupTestUtil.addGroup();

		DDMStructure ddmStructure = DDMStructureTestUtil.addStructure(
			group.getGroupId(), JournalArticle.class.getName());

		String resourceName = ResourceActionsUtil.getCompositeModelName(
			DDMStructure.class.getName(), JournalArticle.class.getName());

		RoleTestUtil.removeResourcePermission(
			RoleConstants.GUEST, resourceName,
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(ddmStructure.getStructureId()), ActionKeys.VIEW);

		User user = UserTestUtil.addUser();

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user)) {

			AssetRendererFactory<?> assetRendererFactory =
				AssetRendererFactoryRegistryUtil.
					getAssetRendererFactoryByClassName(
						JournalArticle.class.getName());

			ClassTypeReader classTypeReader =
				assetRendererFactory.getClassTypeReader();

			Assert.assertNotNull(
				classTypeReader.getClassType(
					ddmStructure.getStructureId(),
					LocaleUtil.getSiteDefault()));

			_assertMustHavePermission(() -> _render(ddmStructure));
			_assertMustHavePermission(
				() -> _serveResource(
					ddmStructure, _assetListGetFieldItemMVCResourceCommand));
			_assertMustHavePermission(
				() -> _serveResource(
					ddmStructure, _assetListGetFieldValueMVCResourceCommand));
			_assertMustHavePermission(
				() -> _serveResource(
					ddmStructure,
					_assetPublisherGetFieldItemMVCResourceCommand));
		}

		Role role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);

		_resourcePermissionLocalService.setResourcePermissions(
			group.getCompanyId(), resourceName,
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(ddmStructure.getStructureId()), role.getRoleId(),
			new String[] {ActionKeys.VIEW});

		_userLocalService.addRoleUser(role.getRoleId(), user);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user)) {

			Assert.assertEquals(
				"/select_structure_field.jsp", _render(ddmStructure));
		}

		_groupLocalService.deleteGroup(group);
		_roleLocalService.deleteRole(role);
		_userLocalService.deleteUser(user);
	}

	private void _assertMustHavePermission(ThrowingRunnable throwingRunnable) {
		PortletException portletException = Assert.assertThrows(
			PortletException.class, throwingRunnable);

		PrincipalException.MustHavePermission mustHavePermission =
			(PrincipalException.MustHavePermission)portletException.getCause();

		Assert.assertArrayEquals(
			new String[] {ActionKeys.VIEW}, mustHavePermission.actionId);
	}

	private String _render(DDMStructure ddmStructure) throws Exception {
		MockLiferayPortletRenderRequest mockLiferayPortletRenderRequest =
			new MockLiferayPortletRenderRequest();

		mockLiferayPortletRenderRequest.setParameter(
			"className", JournalArticle.class.getName());
		mockLiferayPortletRenderRequest.setParameter(
			"classTypeId", String.valueOf(ddmStructure.getStructureId()));

		return _mvcRenderCommand.render(
			mockLiferayPortletRenderRequest,
			new MockLiferayPortletRenderResponse());
	}

	private void _serveResource(
			DDMStructure ddmStructure, MVCResourceCommand mvcResourceCommand)
		throws Exception {

		MockLiferayResourceRequest mockLiferayResourceRequest =
			new MockLiferayResourceRequest();

		mockLiferayResourceRequest.setParameter(
			"className", JournalArticle.class.getName());
		mockLiferayResourceRequest.setParameter(
			"classTypeId", String.valueOf(ddmStructure.getStructureId()));

		mvcResourceCommand.serveResource(
			mockLiferayResourceRequest, new MockLiferayResourceResponse());
	}

	@Inject(filter = "mvc.command.name=/asset_list/get_field_item")
	private MVCResourceCommand _assetListGetFieldItemMVCResourceCommand;

	@Inject(filter = "mvc.command.name=/asset_list/get_field_value")
	private MVCResourceCommand _assetListGetFieldValueMVCResourceCommand;

	@Inject(filter = "mvc.command.name=/asset_publisher/get_field_item")
	private MVCResourceCommand _assetPublisherGetFieldItemMVCResourceCommand;

	@Inject
	private GroupLocalService _groupLocalService;

	@Inject(filter = "mvc.command.name=/asset_publisher/select_structure_field")
	private MVCRenderCommand _mvcRenderCommand;

	@Inject
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	@Inject
	private RoleLocalService _roleLocalService;

	@Inject
	private UserLocalService _userLocalService;

}