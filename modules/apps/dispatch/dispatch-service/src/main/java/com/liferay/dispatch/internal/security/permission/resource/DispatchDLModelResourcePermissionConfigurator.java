/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.dispatch.internal.security.permission.resource;

import com.liferay.dispatch.constants.DispatchPortletKeys;
import com.liferay.document.library.kernel.model.DLFileEntry;
import com.liferay.document.library.kernel.model.DLFolder;
import com.liferay.portal.kernel.model.GroupedModel;
import com.liferay.portal.kernel.model.Repository;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.resource.ModelResourcePermission;
import com.liferay.portal.kernel.security.permission.resource.ModelResourcePermissionFactory;
import com.liferay.portal.kernel.security.permission.resource.ModelResourcePermissionLogic;
import com.liferay.portal.kernel.service.RepositoryLocalService;
import com.liferay.portal.kernel.util.SetUtil;

import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Brian Wulbern
 */
@Component(
	property = {
		"model.class.name=com.liferay.document.library.kernel.model.DLFileEntry",
		"model.class.name=com.liferay.document.library.kernel.model.DLFolder"
	},
	service = ModelResourcePermissionFactory.ModelResourcePermissionConfigurator.class
)
public class DispatchDLModelResourcePermissionConfigurator
	implements ModelResourcePermissionFactory.
				   ModelResourcePermissionConfigurator<GroupedModel> {

	@Override
	public void configureModelResourcePermissionLogics(
		ModelResourcePermission<GroupedModel> modelResourcePermission,
		Consumer<ModelResourcePermissionLogic<GroupedModel>> consumer) {

		consumer.accept(
			(permissionChecker, name, groupedModel, actionId) -> {
				if (_actionIds.contains(actionId) ||
					permissionChecker.isOmniadmin()) {

					return null;
				}

				Repository repository = _repositoryLocalService.fetchRepository(
					_getRepositoryId(groupedModel));

				if ((repository != null) &&
					Objects.equals(
						repository.getPortletId(),
						DispatchPortletKeys.DISPATCH)) {

					return false;
				}

				return null;
			});
	}

	private long _getRepositoryId(GroupedModel groupedModel) {
		if (groupedModel instanceof DLFolder) {
			DLFolder dlFolder = (DLFolder)groupedModel;

			return dlFolder.getRepositoryId();
		}

		DLFileEntry dlFileEntry = (DLFileEntry)groupedModel;

		return dlFileEntry.getRepositoryId();
	}

	private static final Set<String> _actionIds = SetUtil.fromArray(
		ActionKeys.ACCESS, ActionKeys.DOWNLOAD, ActionKeys.VIEW);

	@Reference
	private RepositoryLocalService _repositoryLocalService;

}