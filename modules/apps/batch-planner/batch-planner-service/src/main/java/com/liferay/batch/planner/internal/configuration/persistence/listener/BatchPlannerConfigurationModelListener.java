/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.batch.planner.internal.configuration.persistence.listener;

import com.liferay.batch.planner.configuration.BatchPlannerConfiguration;
import com.liferay.portal.configuration.persistence.listener.ConfigurationModelListener;
import com.liferay.portal.configuration.persistence.listener.ConfigurationModelListenerException;
import com.liferay.portal.kernel.feature.flag.FeatureFlagManagerUtil;
import com.liferay.portal.kernel.resource.manager.ClassLoaderResourceManager;
import com.liferay.portal.kernel.security.auth.CompanyThreadLocal;
import com.liferay.portal.kernel.settings.LocationVariableProtocol;
import com.liferay.portal.kernel.settings.LocationVariableResolver;
import com.liferay.portal.kernel.settings.SettingsLocatorHelper;
import com.liferay.portal.kernel.upload.configuration.UploadServletRequestConfigurationProviderUtil;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.ResourceBundleUtil;
import com.liferay.portal.kernel.util.Validator;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import java.util.Dictionary;
import java.util.ResourceBundle;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Igor Beslic
 */
@Component(
	property = "model.class.name=com.liferay.batch.planner.configuration.BatchPlannerConfiguration",
	service = ConfigurationModelListener.class
)
public class BatchPlannerConfigurationModelListener
	implements ConfigurationModelListener {

	@Override
	public void onBeforeSave(String pid, Dictionary<String, Object> properties)
		throws ConfigurationModelListenerException {

		Object externalFileDirectory = properties.get("externalFileDirectory");

		if (FeatureFlagManagerUtil.isEnabled(
				CompanyThreadLocal.getCompanyId(), "LPD-119190") &&
			(externalFileDirectory != null) &&
			!_isValidExternalFileDirectory(
				GetterUtil.getString(externalFileDirectory))) {

			throw new ConfigurationModelListenerException(
				ResourceBundleUtil.getString(
					_getResourceBundle(),
					"external-file-directory-must-be-an-absolute-path-to-a-" +
						"directory"),
				BatchPlannerConfiguration.class, getClass(), properties);
		}

		long importFileMaxSize = GetterUtil.getLong(
			properties.get("importFileMaxSize"));

		if (!_isValid(importFileMaxSize)) {
			throw new ConfigurationModelListenerException(
				ResourceBundleUtil.getString(
					_getResourceBundle(),
					"import-file-max-size-must-be-within-upload-request-max-" +
						"size-boundaries"),
				BatchPlannerConfiguration.class, getClass(), properties);
		}
	}

	private ResourceBundle _getResourceBundle() {
		return ResourceBundleUtil.getBundle(
			LocaleUtil.getMostRelevantLocale(), getClass());
	}

	private boolean _isValid(long value) {
		if (value >
				UploadServletRequestConfigurationProviderUtil.getMaxSize()) {

			return false;
		}

		return true;
	}

	private boolean _isValidExternalFileDirectory(
		String externalFileDirectory) {

		LocationVariableResolver locationVariableResolver =
			new LocationVariableResolver(
				new ClassLoaderResourceManager(
					BatchPlannerConfigurationModelListener.class.
						getClassLoader()),
				_settingsLocatorHelper);

		if (locationVariableResolver.isLocationVariable(
				externalFileDirectory,
				LocationVariableProtocol.SERVER_PROPERTY)) {

			externalFileDirectory = locationVariableResolver.resolve(
				externalFileDirectory);
		}

		if (Validator.isNull(externalFileDirectory)) {
			return false;
		}

		Path externalFileDirectoryPath = Paths.get(externalFileDirectory);

		if (!externalFileDirectoryPath.isAbsolute() ||
			(Files.exists(externalFileDirectoryPath) &&
			 !Files.isDirectory(externalFileDirectoryPath))) {

			return false;
		}

		return true;
	}

	@Reference
	private SettingsLocatorHelper _settingsLocatorHelper;

}