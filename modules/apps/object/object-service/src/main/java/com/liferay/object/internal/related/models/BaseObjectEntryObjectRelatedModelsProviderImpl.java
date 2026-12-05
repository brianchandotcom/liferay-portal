/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.object.internal.related.models;

import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.related.models.ObjectRelatedModelsProvider;
import com.liferay.object.service.ObjectEntryLocalServiceUtil;
import com.liferay.object.service.ObjectEntryService;
import com.liferay.object.service.ObjectRelationshipLocalService;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.service.ServiceContext;

/**
 * @author Tejesh Boggavarapu
 */
public abstract class BaseObjectEntryObjectRelatedModelsProviderImpl
	implements ObjectRelatedModelsProvider<ObjectEntry> {

	public BaseObjectEntryObjectRelatedModelsProviderImpl(
		ObjectDefinition objectDefinition,
		ObjectEntryService objectEntryService,
		ObjectRelationshipLocalService objectRelationshipLocalService) {

		this.objectEntryService = objectEntryService;
		this.objectRelationshipLocalService = objectRelationshipLocalService;

		_className = objectDefinition.getClassName();
		_companyId = objectDefinition.getCompanyId();
	}

	@Override
	public String getClassName() {
		return _className;
	}

	@Override
	public long getCompanyId() {
		return _companyId;
	}

	protected void deleteObjectEntry(ObjectEntry objectEntry)
		throws PortalException {

		ObjectEntry existingObjectEntry =
			ObjectEntryLocalServiceUtil.fetchObjectEntry(
				objectEntry.getObjectEntryId());

		if (existingObjectEntry == null) {
			return;
		}

		objectEntryService.deleteObjectEntry(
			existingObjectEntry.getObjectEntryId());
	}

	protected void moveObjectEntryToTrash(ObjectEntry objectEntry)
		throws PortalException {

		ObjectEntry existingObjectEntry =
			ObjectEntryLocalServiceUtil.fetchObjectEntry(
				objectEntry.getObjectEntryId());

		if ((existingObjectEntry == null) || existingObjectEntry.isInTrash()) {
			return;
		}

		objectEntryService.moveObjectEntryToTrash(
			existingObjectEntry, new ServiceContext());
	}

	protected void restoreObjectEntryFromTrash(ObjectEntry objectEntry)
		throws PortalException {

		ObjectEntry existingObjectEntry =
			ObjectEntryLocalServiceUtil.fetchObjectEntry(
				objectEntry.getObjectEntryId());

		if ((existingObjectEntry == null) || !existingObjectEntry.isInTrash()) {
			return;
		}

		objectEntryService.restoreObjectEntryFromTrash(
			existingObjectEntry, new ServiceContext());
	}

	protected final ObjectEntryService objectEntryService;
	protected final ObjectRelationshipLocalService
		objectRelationshipLocalService;

	private final String _className;
	private final long _companyId;

}