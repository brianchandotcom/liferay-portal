/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.workflow.kaleo.runtime.integration.internal.security.permission.resource;

import com.liferay.account.model.AccountEntry;
import com.liferay.account.service.AccountEntryLocalService;
import com.liferay.portal.configuration.metatype.bnd.util.ConfigurableUtil;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.resource.ModelResourcePermission;
import com.liferay.portal.kernel.security.permission.resource.PortletResourcePermission;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.security.permission.PermissionCacheUtil;
import com.liferay.portal.workflow.configuration.WorkflowDefinitionConfiguration;
import com.liferay.portal.workflow.kaleo.model.KaleoDefinition;
import com.liferay.portal.workflow.kaleo.service.KaleoDefinitionLocalService;

import java.util.Map;
import java.util.Objects;

import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Modified;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Rafael Praxedes
 */
@Component(
	configurationPid = "com.liferay.portal.workflow.configuration.WorkflowDefinitionConfiguration",
	property = "model.class.name=com.liferay.portal.workflow.kaleo.model.KaleoDefinition",
	service = ModelResourcePermission.class
)
public class KaleoDefinitionModelResourcePermission
	implements ModelResourcePermission<KaleoDefinition> {

	@Override
	public void check(
			PermissionChecker permissionChecker,
			KaleoDefinition kaleoDefinition, String actionId)
		throws PortalException {

		if (!contains(permissionChecker, kaleoDefinition, actionId)) {
			throw new PrincipalException.MustBeCompanyAdmin(
				permissionChecker.getUserId());
		}
	}

	@Override
	public void check(
			PermissionChecker permissionChecker, long primaryKey,
			String actionId)
		throws PortalException {

		check(
			permissionChecker,
			_kaleoDefinitionLocalService.getKaleoDefinition(primaryKey),
			actionId);
	}

	@Override
	public boolean contains(
			PermissionChecker permissionChecker,
			KaleoDefinition kaleoDefinition, String actionId)
		throws PortalException {

		if ((kaleoDefinition != null) &&
			(kaleoDefinition.getCompanyId() !=
				permissionChecker.getCompanyId()) &&
			!permissionChecker.isOmniadmin()) {

			return false;
		}

		if (permissionChecker.isOmniadmin() ||
			((StringUtil.equals(actionId, ActionKeys.VIEW) ||
			  _companyAdministratorCanPublish) &&
			 permissionChecker.isCompanyAdmin()) ||
			_isCMSAdministrator(permissionChecker)) {

			return true;
		}

		if (kaleoDefinition == null) {
			return false;
		}

		long groupId = kaleoDefinition.getGroupId();

		if (groupId == 0) {
			return false;
		}

		Group group = _groupLocalService.fetchGroup(groupId);

		AccountEntry accountEntry =
			_accountEntryLocalService.fetchUserAccountEntry(
				permissionChecker.getUserId(), group.getClassPK());

		if (accountEntry == null) {
			return false;
		}

		if (Objects.equals(ActionKeys.VIEW, actionId) ||
			!Objects.equals(
				accountEntry.getExternalReferenceCode(), "L_AI_HUB")) {

			return true;
		}

		return false;
	}

	@Override
	public boolean contains(
			PermissionChecker permissionChecker, long primaryKey,
			String actionId)
		throws PortalException {

		return contains(
			permissionChecker,
			_kaleoDefinitionLocalService.getKaleoDefinition(primaryKey),
			actionId);
	}

	@Override
	public String getModelName() {
		return KaleoDefinition.class.getName();
	}

	@Override
	public PortletResourcePermission getPortletResourcePermission() {
		return _portletResourcePermission;
	}

	@Activate
	@Modified
	protected void activate(Map<String, Object> properties) {
		WorkflowDefinitionConfiguration workflowDefinitionConfiguration =
			ConfigurableUtil.createConfigurable(
				WorkflowDefinitionConfiguration.class, properties);

		_companyAdministratorCanPublish =
			workflowDefinitionConfiguration.companyAdministratorCanPublish();
	}

	private boolean _isCMSAdministrator(PermissionChecker permissionChecker)
		throws PortalException {

		long userId = permissionChecker.getUserId();
		long companyId = permissionChecker.getCompanyId();

		Boolean value = PermissionCacheUtil.getUserPrimaryKeyRole(
			userId, companyId, RoleConstants.CMS_ADMINISTRATOR);

		if (value == null) {
			value = _roleLocalService.hasUserRole(
				userId, permissionChecker.getCompanyId(),
				RoleConstants.CMS_ADMINISTRATOR, true);

			PermissionCacheUtil.putUserPrimaryKeyRole(
				userId, companyId, RoleConstants.CMS_ADMINISTRATOR, value);
		}

		return value;
	}

	@Reference
	private AccountEntryLocalService _accountEntryLocalService;

	private volatile boolean _companyAdministratorCanPublish;

	@Reference
	private GroupLocalService _groupLocalService;

	@Reference
	private KaleoDefinitionLocalService _kaleoDefinitionLocalService;

	@Reference(
		target = "(resource.name=" + WorkflowConstants.RESOURCE_NAME + ")"
	)
	private PortletResourcePermission _portletResourcePermission;

	@Reference
	private RoleLocalService _roleLocalService;

}