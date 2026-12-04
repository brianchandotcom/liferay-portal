/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.batch.planner.web.internal.util;

import com.liferay.batch.planner.batch.engine.task.TaskItemUtil;
import com.liferay.batch.planner.configuration.BatchPlannerConfiguration;
import com.liferay.batch.planner.constants.BatchPlannerPolicyConstants;
import com.liferay.batch.planner.exception.BatchPlannerPlanExternalURLException;
import com.liferay.batch.planner.model.BatchPlannerMapping;
import com.liferay.batch.planner.model.BatchPlannerPlan;
import com.liferay.batch.planner.model.BatchPlannerPolicy;
import com.liferay.batch.planner.service.BatchPlannerMappingLocalServiceUtil;
import com.liferay.batch.planner.service.BatchPlannerMappingServiceUtil;
import com.liferay.batch.planner.service.BatchPlannerPlanServiceUtil;
import com.liferay.batch.planner.service.BatchPlannerPolicyLocalServiceUtil;
import com.liferay.batch.planner.service.BatchPlannerPolicyServiceUtil;
import com.liferay.batch.planner.service.persistence.BatchPlannerMappingUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.configuration.module.configuration.ConfigurationProviderUtil;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.feature.flag.FeatureFlagManagerUtil;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.service.CompanyLocalServiceUtil;
import com.liferay.portal.kernel.service.UserLocalServiceUtil;
import com.liferay.portal.kernel.util.ParamUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;

import jakarta.portlet.PortletRequest;

import java.io.File;

import java.net.URI;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * @author Matija Petanjek
 */
public class BatchPlannerPlanUtil {

	public static BatchPlannerPlan addExportBatchPlannerPlan(
			PortletRequest portletRequest, String name)
		throws Exception {

		String externalType = ParamUtil.getString(
			portletRequest, "externalType");
		boolean template = ParamUtil.getBoolean(portletRequest, "template");

		BatchPlannerPlan batchPlannerPlan =
			BatchPlannerPlanServiceUtil.addBatchPlannerPlan(
				true, externalType, StringPool.SLASH,
				TaskItemUtil.getInternalClassName(
					ParamUtil.getString(
						portletRequest, "internalClassNameKey")),
				name, 0,
				TaskItemUtil.getTaskItemDelegateName(
					ParamUtil.getString(
						portletRequest, "internalClassNameKey")),
				template);

		_addBatchPlannerPolicies(
			batchPlannerPlan.getBatchPlannerPlanId(),
			BatchPlannerPolicyConstants.exportPlanPolicyNameTypes,
			portletRequest);

		List<BatchPlannerMapping> batchPlannerMappings =
			_getExportBatchPlannerMappings(portletRequest);

		for (BatchPlannerMapping batchPlannerMapping : batchPlannerMappings) {
			BatchPlannerMappingServiceUtil.addBatchPlannerMapping(
				batchPlannerPlan.getBatchPlannerPlanId(),
				batchPlannerMapping.getExternalFieldName(), "String",
				batchPlannerMapping.getInternalFieldName(), "String",
				StringPool.BLANK);
		}

		return batchPlannerPlan;
	}

	public static BatchPlannerPlan addImportBatchPlannerPlan(
			PortletRequest portletRequest, String name, String importFileURI)
		throws Exception {

		String externalType = ParamUtil.getString(
			portletRequest, "externalType", "CSV");
		String internalClassName = TaskItemUtil.getInternalClassName(
			ParamUtil.getString(portletRequest, "internalClassNameKey"));
		String taskItemDelegateName = TaskItemUtil.getTaskItemDelegateName(
			ParamUtil.getString(portletRequest, "internalClassNameKey"));
		boolean template = ParamUtil.getBoolean(portletRequest, "template");

		int size = 0;

		if (!template) {
			File file = new File(new URI(importFileURI));

			size = (int)file.length();
		}

		BatchPlannerPlan batchPlannerPlan =
			BatchPlannerPlanServiceUtil.addBatchPlannerPlan(
				false, externalType, importFileURI, internalClassName, name,
				size, taskItemDelegateName, template);

		_addBatchPlannerPolicies(
			batchPlannerPlan.getBatchPlannerPlanId(),
			BatchPlannerPolicyConstants.importPlanPolicyNameTypes,
			portletRequest);

		List<BatchPlannerMapping> batchPlannerMappings =
			_getImportBatchPlannerMappings(portletRequest);

		for (BatchPlannerMapping batchPlannerMapping : batchPlannerMappings) {
			BatchPlannerMappingServiceUtil.addBatchPlannerMapping(
				batchPlannerPlan.getBatchPlannerPlanId(),
				batchPlannerMapping.getExternalFieldName(), "String",
				batchPlannerMapping.getInternalFieldName(), "String",
				StringPool.BLANK);
		}

		return batchPlannerPlan;
	}

	public static BatchPlannerPlan copyBatchPlannerPlan(
			long userId, long batchPlannerPlanId, String externalURL,
			String name)
		throws Exception {

		User user = UserLocalServiceUtil.fetchUser(userId);

		if (FeatureFlagManagerUtil.isEnabled(
				user.getCompanyId(), "LPD-119190")) {

			externalURL = _getExternalURL(user.getCompanyId(), externalURL);
		}
		else if (!externalURL.startsWith("file://")) {
			externalURL = "file://" + externalURL;
		}

		PermissionChecker permissionChecker =
			PermissionThreadLocal.getPermissionChecker();

		PermissionThreadLocal.setPermissionChecker(
			PermissionCheckerFactoryUtil.create(user));

		try {
			return _copyBatchPlannerPlan(batchPlannerPlanId, externalURL, name);
		}
		finally {
			PermissionThreadLocal.setPermissionChecker(permissionChecker);
		}
	}

	public static BatchPlannerPlan updateExportBatchPlannerPlan(
			PortletRequest portletRequest)
		throws PortalException {

		return _updateBatchPlannerPlan(
			portletRequest, _getExportBatchPlannerMappings(portletRequest),
			BatchPlannerPolicyConstants.exportPlanPolicyNameTypes);
	}

	public static BatchPlannerPlan updateImportBatchPlannerPlan(
			PortletRequest portletRequest)
		throws PortalException {

		return _updateBatchPlannerPlan(
			portletRequest, _getImportBatchPlannerMappings(portletRequest),
			BatchPlannerPolicyConstants.importPlanPolicyNameTypes);
	}

	private static void _addBatchPlannerPolicies(
			long batchPlannerPlanId, Map<String, String> planPolicyNameTypes,
			PortletRequest portletRequest)
		throws Exception {

		for (Map.Entry<String, String> entry : planPolicyNameTypes.entrySet()) {
			String name = entry.getKey();

			String value = ParamUtil.getString(portletRequest, name);

			if (Objects.equals(entry.getValue(), "checkbox")) {
				value = _getCheckboxValue(portletRequest, name);
			}

			if (Validator.isNull(value)) {
				continue;
			}

			BatchPlannerPolicyServiceUtil.addBatchPlannerPolicy(
				batchPlannerPlanId, name, value);
		}
	}

	private static BatchPlannerPlan _copyBatchPlannerPlan(
			long batchPlannerPlanId, String externalURL, String name)
		throws Exception {

		BatchPlannerPlan templateBatchPlannerPlan =
			BatchPlannerPlanServiceUtil.fetchBatchPlannerPlan(
				batchPlannerPlanId);

		if ((templateBatchPlannerPlan == null) ||
			!templateBatchPlannerPlan.isTemplate()) {

			throw new IllegalArgumentException(
				"Bbatch planner plan " + batchPlannerPlanId +
					" is not a template");
		}

		File file = new File(new URI(externalURL));

		BatchPlannerPlan batchPlannerPlan =
			BatchPlannerPlanServiceUtil.addBatchPlannerPlan(
				templateBatchPlannerPlan.isExport(),
				templateBatchPlannerPlan.getExternalType(), externalURL,
				templateBatchPlannerPlan.getInternalClassName(), name,
				(int)file.length(),
				templateBatchPlannerPlan.getTaskItemDelegateName(), false);

		List<BatchPlannerMapping> batchPlannerMappings =
			BatchPlannerMappingServiceUtil.getBatchPlannerMappings(
				templateBatchPlannerPlan.getBatchPlannerPlanId());

		for (BatchPlannerMapping batchPlannerMapping : batchPlannerMappings) {
			BatchPlannerMappingLocalServiceUtil.addBatchPlannerMapping(
				batchPlannerPlan.getUserId(),
				batchPlannerPlan.getBatchPlannerPlanId(),
				batchPlannerMapping.getExternalFieldName(),
				batchPlannerMapping.getExternalFieldType(),
				batchPlannerMapping.getInternalFieldName(),
				batchPlannerMapping.getInternalFieldType(),
				batchPlannerMapping.getScript());
		}

		List<BatchPlannerPolicy> batchPlannerPolicies =
			BatchPlannerPolicyServiceUtil.getBatchPlannerPolicies(
				templateBatchPlannerPlan.getBatchPlannerPlanId());

		for (BatchPlannerPolicy batchPlannerPolicy : batchPlannerPolicies) {
			BatchPlannerPolicyLocalServiceUtil.addBatchPlannerPolicy(
				batchPlannerPlan.getUserId(),
				batchPlannerPlan.getBatchPlannerPlanId(),
				batchPlannerPolicy.getName(), batchPlannerPolicy.getValue());
		}

		return batchPlannerPlan;
	}

	private static String _getCheckboxValue(
		PortletRequest portletRequest, String name) {

		String value = portletRequest.getParameter(name);

		if (value == null) {
			return Boolean.FALSE.toString();
		}

		return Boolean.TRUE.toString();
	}

	private static List<BatchPlannerMapping> _getExportBatchPlannerMappings(
		PortletRequest portletRequest) {

		String[] fieldNames = ParamUtil.getStringValues(
			portletRequest, "fieldName");

		if (fieldNames == null) {
			return Collections.emptyList();
		}

		List<BatchPlannerMapping> batchPlannerMappings = new ArrayList<>();

		for (String fieldName : fieldNames) {
			BatchPlannerMapping batchPlannerMapping =
				BatchPlannerMappingUtil.create(0);

			batchPlannerMapping.setExternalFieldName(fieldName);
			batchPlannerMapping.setInternalFieldName(fieldName);

			batchPlannerMappings.add(batchPlannerMapping);
		}

		return batchPlannerMappings;
	}

	private static String _getExternalURL(long companyId, String externalURL)
		throws Exception {

		Path path = null;

		if (StringUtil.startsWith(externalURL, "file:")) {
			path = Paths.get(new URI(externalURL));
		}
		else {
			path = Paths.get(externalURL);
		}

		BatchPlannerConfiguration batchPlannerConfiguration =
			ConfigurationProviderUtil.getSystemConfiguration(
				BatchPlannerConfiguration.class);

		Company company = CompanyLocalServiceUtil.getCompany(companyId);

		Path externalFileDirectoryPath = Paths.get(
			batchPlannerConfiguration.externalFileDirectory(), "batch-planner",
			company.getWebId());

		if (path.isAbsolute()) {
			if (!batchPlannerConfiguration.allowAbsoluteExternalFilePaths()) {
				throw new BatchPlannerPlanExternalURLException(
					"Absolute external file path " + externalURL +
						" is not allowed");
			}

			if (_log.isWarnEnabled()) {
				_log.warn(
					StringBundler.concat(
						"Absolute external file paths are deprecated. Move ",
						path, " to ", externalFileDirectoryPath,
						" and use a relative path."));
			}

			return String.valueOf(path.toUri());
		}

		if (!externalFileDirectoryPath.isAbsolute()) {
			throw new BatchPlannerPlanExternalURLException(
				"External file directory " + externalFileDirectoryPath +
					" is not an absolute path");
		}

		if (!Files.isDirectory(externalFileDirectoryPath)) {
			throw new BatchPlannerPlanExternalURLException(
				StringBundler.concat(
					"External file directory ", externalFileDirectoryPath,
					" does not exist. Create it and put the files to import ",
					"there."));
		}

		externalFileDirectoryPath = externalFileDirectoryPath.toRealPath();

		Path externalFilePath = externalFileDirectoryPath.resolve(path);

		externalFilePath = externalFilePath.normalize();

		if (!externalFilePath.startsWith(externalFileDirectoryPath)) {
			throw new BatchPlannerPlanExternalURLException(
				"External file path " + externalURL +
					" is outside the external file directory");
		}

		if (!Files.isRegularFile(externalFilePath)) {
			throw new BatchPlannerPlanExternalURLException(
				StringBundler.concat(
					"External file ", externalURL, " does not exist in ",
					externalFileDirectoryPath));
		}

		externalFilePath = externalFilePath.toRealPath();

		if (!externalFilePath.startsWith(externalFileDirectoryPath)) {
			throw new BatchPlannerPlanExternalURLException(
				"External file path " + externalURL +
					" is outside the external file directory");
		}

		return String.valueOf(externalFilePath.toUri());
	}

	private static List<BatchPlannerMapping> _getImportBatchPlannerMappings(
		PortletRequest portletRequest) {

		List<BatchPlannerMapping> batchPlannerMappings = new ArrayList<>();

		Enumeration<String> enumeration = portletRequest.getParameterNames();

		while (enumeration.hasMoreElements()) {
			String parameterName = enumeration.nextElement();

			if (!parameterName.startsWith("externalFieldName_") ||
				Validator.isNull(
					ParamUtil.getString(portletRequest, parameterName))) {

				continue;
			}

			String suffix = parameterName.substring(
				"externalFieldName_".length());

			String internalFieldName = ParamUtil.getString(
				portletRequest, "internalFieldName_" + suffix);

			if (Validator.isNull(internalFieldName) &&
				parameterName.contains("properties_") &&
				Validator.isNotNull(
					ParamUtil.getString(
						portletRequest,
						"internalFieldName_properties_" + suffix))) {

				internalFieldName = suffix;
			}

			BatchPlannerMapping batchPlannerMapping =
				BatchPlannerMappingUtil.create(0);

			batchPlannerMapping.setExternalFieldName(
				ParamUtil.getString(portletRequest, parameterName));
			batchPlannerMapping.setInternalFieldName(internalFieldName);

			batchPlannerMappings.add(batchPlannerMapping);
		}

		return batchPlannerMappings;
	}

	private static BatchPlannerPlan _updateBatchPlannerPlan(
			PortletRequest portletRequest,
			List<BatchPlannerMapping> batchPlannerMappings,
			Map<String, String> planPolicyNameTypes)
		throws PortalException {

		long batchPlannerPlanId = ParamUtil.getLong(
			portletRequest, "batchPlannerPlanId");

		String externalType = ParamUtil.getString(
			portletRequest, "externalType");
		String internalClassName = ParamUtil.getString(
			portletRequest, "internalClassNameKey");
		String name = ParamUtil.getString(portletRequest, "name");

		BatchPlannerPlan batchPlannerPlan =
			BatchPlannerPlanServiceUtil.updateBatchPlannerPlan(
				batchPlannerPlanId, externalType, internalClassName, name);

		_updateBatchPlannerPolicies(
			batchPlannerPlanId, planPolicyNameTypes, portletRequest);

		BatchPlannerMappingServiceUtil.deleteBatchPlannerMappings(
			batchPlannerPlanId);

		for (BatchPlannerMapping batchPlannerMapping : batchPlannerMappings) {
			BatchPlannerMappingServiceUtil.addBatchPlannerMapping(
				batchPlannerPlanId, batchPlannerMapping.getExternalFieldName(),
				"String", batchPlannerMapping.getInternalFieldName(), "String",
				StringPool.BLANK);
		}

		return batchPlannerPlan;
	}

	private static void _updateBatchPlannerPolicies(
			long batchPlannerPlanId, Map<String, String> planPolicyNameTypes,
			PortletRequest portletRequest)
		throws PortalException {

		for (Map.Entry<String, String> entry : planPolicyNameTypes.entrySet()) {
			String name = entry.getKey();

			String value = ParamUtil.getString(portletRequest, name);

			if (Objects.equals(entry.getValue(), "checkbox")) {
				value = _getCheckboxValue(portletRequest, name);
			}

			BatchPlannerPolicy batchPlannerPolicy =
				BatchPlannerPolicyLocalServiceUtil.fetchBatchPlannerPolicy(
					batchPlannerPlanId, name);

			if (Validator.isNull(value) && (batchPlannerPolicy != null)) {
				BatchPlannerPolicyServiceUtil.deleteBatchPlannerPolicy(
					batchPlannerPlanId, name);

				continue;
			}

			if (batchPlannerPolicy != null) {
				BatchPlannerPolicyServiceUtil.updateBatchPlannerPolicy(
					batchPlannerPlanId, name, value);

				continue;
			}

			BatchPlannerPolicyServiceUtil.addBatchPlannerPolicy(
				batchPlannerPlanId, name, value);
		}
	}

	private static final Log _log = LogFactoryUtil.getLog(
		BatchPlannerPlanUtil.class);

}