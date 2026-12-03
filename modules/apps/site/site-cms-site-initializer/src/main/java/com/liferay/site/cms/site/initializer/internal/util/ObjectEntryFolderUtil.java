/**
 * SPDX-FileCopyrightText: (c) 2025 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.cms.site.initializer.internal.util;

import com.liferay.depot.model.DepotEntry;
import com.liferay.document.library.kernel.model.DLFolderConstants;
import com.liferay.document.library.kernel.util.DLAppHelperThreadLocal;
import com.liferay.object.constants.ObjectEntryFolderConstants;
import com.liferay.object.entry.folder.util.ObjectEntryFolderThreadLocal;
import com.liferay.object.field.attachment.AttachmentManager;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectEntryFolder;
import com.liferay.object.model.ObjectEntryFolderTable;
import com.liferay.object.model.ObjectEntryTable;
import com.liferay.object.service.ObjectDefinitionLocalServiceUtil;
import com.liferay.object.service.ObjectEntryFolderLocalServiceUtil;
import com.liferay.object.service.ObjectEntryLocalServiceUtil;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.sql.dsl.DSLQueryFactoryUtil;
import com.liferay.petra.sql.dsl.expression.Predicate;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.language.LanguageUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Repository;
import com.liferay.portal.kernel.module.service.Snapshot;
import com.liferay.portal.kernel.security.permission.InlineSQLHelper;
import com.liferay.portal.kernel.service.RepositoryLocalServiceUtil;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.ServiceContextThreadLocal;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.TempFileEntryUtil;
import com.liferay.portal.kernel.util.UnicodeProperties;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.repository.temporaryrepository.TemporaryFileEntryRepository;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * @author Jürgen Kappler
 * @author Roberto Díaz
 */
public class ObjectEntryFolderUtil {

	public static void addObjectEntryFolders(
			DepotEntry depotEntry, AttachmentManager attachmentManager)
		throws PortalException {

		_addObjectEntryFolder(
			ObjectEntryFolderConstants.EXTERNAL_REFERENCE_CODE_CONTENTS,
			depotEntry.getGroup(), "contents", "Contents");
		_addObjectEntryFolder(
			ObjectEntryFolderConstants.EXTERNAL_REFERENCE_CODE_FILES,
			depotEntry.getGroup(), "files", "Files");

		_addObjectEntryFolderFileRepository(
			depotEntry.getGroup(), attachmentManager);
	}

	public static void deleteObjectEntryFolders(DepotEntry depotEntry)
		throws PortalException {

		try (SafeCloseable safeCloseable =
				ObjectEntryFolderThreadLocal.
					setForceDeleteSystemObjectEntryFolderWithSafeCloseable(
						true)) {

			_deleteObjectEntryFolder(
				ObjectEntryFolderConstants.EXTERNAL_REFERENCE_CODE_CONTENTS,
				depotEntry);
			_deleteObjectEntryFolder(
				ObjectEntryFolderConstants.EXTERNAL_REFERENCE_CODE_FILES,
				depotEntry);
		}
	}

	public static int getObjectEntriesCount(long groupId, String treePath)
		throws PortalException {

		return ObjectEntryLocalServiceUtil.dslQueryCount(
			DSLQueryFactoryUtil.count(
			).from(
				ObjectEntryTable.INSTANCE
			).where(
				getObjectEntriesPredicate(groupId, treePath)
			));
	}

	public static Predicate getObjectEntriesPredicate(
			long groupId, String treePath)
		throws PortalException {

		Predicate predicate = ObjectEntryTable.INSTANCE.groupId.eq(
			groupId
		).and(
			ObjectEntryTable.INSTANCE.objectEntryId.eq(
				ObjectEntryTable.INSTANCE.headObjectEntryId)
		).and(
			ObjectEntryTable.INSTANCE.objectEntryFolderId.neq(
				ObjectEntryFolderConstants.
					PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT)
		).and(
			ObjectEntryTable.INSTANCE.status.neq(
				WorkflowConstants.STATUS_IN_TRASH)
		).and(
			ObjectEntryTable.INSTANCE.treePath.like(
				treePath + StringPool.PERCENT)
		);

		InlineSQLHelper inlineSQLHelper = _inlineSQLHelperSnapshot.get();

		if (!inlineSQLHelper.isEnabled(groupId)) {
			return predicate;
		}

		Predicate permissionWherePredicate = null;

		for (Long objectDefinitionId :
				ObjectEntryLocalServiceUtil.<List<Long>>dslQuery(
					DSLQueryFactoryUtil.selectDistinct(
						ObjectEntryTable.INSTANCE.objectDefinitionId
					).from(
						ObjectEntryTable.INSTANCE
					).where(
						predicate
					))) {

			ObjectDefinition objectDefinition =
				ObjectDefinitionLocalServiceUtil.getObjectDefinition(
					objectDefinitionId);

			permissionWherePredicate = Predicate.or(
				permissionWherePredicate,
				ObjectEntryTable.INSTANCE.objectDefinitionId.eq(
					objectDefinitionId
				).and(
					Predicate.withParentheses(
						inlineSQLHelper.getPermissionWherePredicate(
							objectDefinition.getClassName(),
							ObjectEntryTable.INSTANCE.objectEntryId, groupId))
				));
		}

		return predicate.and(
			Predicate.withParentheses(permissionWherePredicate));
	}

	public static int getObjectEntryFoldersCount(
		ObjectEntryFolder objectEntryFolder) {

		Predicate predicate = ObjectEntryFolderTable.INSTANCE.groupId.eq(
			objectEntryFolder.getGroupId()
		).and(
			ObjectEntryFolderTable.INSTANCE.objectEntryFolderId.neq(
				objectEntryFolder.getObjectEntryFolderId())
		).and(
			ObjectEntryFolderTable.INSTANCE.status.neq(
				WorkflowConstants.STATUS_IN_TRASH)
		).and(
			ObjectEntryFolderTable.INSTANCE.treePath.like(
				objectEntryFolder.getTreePath() + StringPool.PERCENT)
		);

		InlineSQLHelper inlineSQLHelper = _inlineSQLHelperSnapshot.get();

		if (inlineSQLHelper.isEnabled(objectEntryFolder.getGroupId())) {
			predicate = predicate.and(
				Predicate.withParentheses(
					inlineSQLHelper.getPermissionWherePredicate(
						ObjectEntryFolder.class,
						ObjectEntryFolderTable.INSTANCE.objectEntryFolderId,
						objectEntryFolder.getGroupId())));
		}

		return ObjectEntryFolderLocalServiceUtil.dslQueryCount(
			DSLQueryFactoryUtil.count(
			).from(
				ObjectEntryFolderTable.INSTANCE
			).where(
				predicate
			));
	}

	private static void _addObjectEntryFolder(
			String externalReferenceCode, Group group, String labelKey,
			String name)
		throws PortalException {

		ObjectEntryFolder objectEntryFolder =
			ObjectEntryFolderLocalServiceUtil.
				fetchObjectEntryFolderByExternalReferenceCode(
					externalReferenceCode, group.getGroupId(),
					group.getCompanyId());

		if (objectEntryFolder != null) {
			return;
		}

		Map<Locale, String> labels = new HashMap<>();

		Set<Locale> locales = LanguageUtil.getAvailableLocales(
			group.getGroupId());

		for (Locale locale : locales) {
			labels.put(locale, LanguageUtil.get(locale, labelKey, name));
		}

		ObjectEntryFolderLocalServiceUtil.addObjectEntryFolder(
			externalReferenceCode, group.getGroupId(), group.getCreatorUserId(),
			ObjectEntryFolderConstants.PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
			"", labels, name, ServiceContextThreadLocal.getServiceContext());
	}

	private static void _addObjectEntryFolderFileRepository(
			Group group, AttachmentManager attachmentManager)
		throws PortalException {

		ObjectDefinition objectDefinition =
			ObjectDefinitionLocalServiceUtil.
				fetchObjectDefinitionByExternalReferenceCode(
					"L_CMS_BASIC_DOCUMENT", group.getCompanyId());

		if (objectDefinition == null) {
			return;
		}

		ServiceContext serviceContext =
			ServiceContextThreadLocal.getServiceContext();

		if (serviceContext == null) {
			serviceContext = new ServiceContext();
		}

		attachmentManager.getDLFolder(
			objectDefinition.getCompanyId(), group.getGroupId(),
			objectDefinition.getPortletId(), serviceContext,
			group.getCreatorUserId());

		try (SafeCloseable safeCloseable =
				DLAppHelperThreadLocal.setEnabledWithSafeCloseable(false)) {

			Repository repository = RepositoryLocalServiceUtil.fetchRepository(
				group.getGroupId(), TempFileEntryUtil.class.getName(),
				TempFileEntryUtil.class.getName());

			if (repository != null) {
				return;
			}

			RepositoryLocalServiceUtil.addRepository(
				null, group.getCreatorUserId(), group.getGroupId(),
				PortalUtil.getClassNameId(
					TemporaryFileEntryRepository.class.getName()),
				DLFolderConstants.DEFAULT_PARENT_FOLDER_ID,
				TempFileEntryUtil.class.getName(), StringPool.BLANK,
				TempFileEntryUtil.class.getName(), new UnicodeProperties(),
				true, serviceContext);
		}
	}

	private static void _deleteObjectEntryFolder(
			String externalReferenceCode, DepotEntry depotEntry)
		throws PortalException {

		ObjectEntryFolder objectEntryFolder =
			ObjectEntryFolderLocalServiceUtil.
				fetchObjectEntryFolderByExternalReferenceCode(
					externalReferenceCode, depotEntry.getGroupId(),
					depotEntry.getCompanyId());

		if (objectEntryFolder != null) {
			ObjectEntryFolderLocalServiceUtil.deleteObjectEntryFolder(
				objectEntryFolder);
		}
	}

	private static final Snapshot<InlineSQLHelper> _inlineSQLHelperSnapshot =
		new Snapshot<>(ObjectEntryFolderUtil.class, InlineSQLHelper.class);

}