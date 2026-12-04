/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.batch.planner.configuration;

import aQute.bnd.annotation.metatype.Meta;

import com.liferay.portal.configuration.metatype.annotations.ExtendedAttributeDefinition;
import com.liferay.portal.configuration.metatype.annotations.ExtendedObjectClassDefinition;

import org.osgi.annotation.versioning.ProviderType;

/**
 * @author Igor Beslic
 */
@ExtendedObjectClassDefinition(category = "batch-planner")
@Meta.OCD(
	id = "com.liferay.batch.planner.configuration.BatchPlannerConfiguration",
	localization = "content/Language", name = "batch-planner-configuration-name"
)
@ProviderType
public interface BatchPlannerConfiguration {

	@ExtendedAttributeDefinition(featureFlagKey = "LPD-119190")
	@Meta.AD(
		deflt = "false",
		description = "allow-absolute-external-file-paths-description",
		name = "allow-absolute-external-file-paths", required = false
	)
	public boolean allowAbsoluteExternalFilePaths();

	@ExtendedAttributeDefinition(
		descriptionArguments = "batch-planner/liferay.com",
		featureFlagKey = "LPD-119190"
	)
	@Meta.AD(
		deflt = "${server-property://com.liferay.portal/liferay.home}",
		description = "external-file-directory-description",
		name = "external-file-directory", required = false
	)
	public String externalFileDirectory();

	@Meta.AD(deflt = "102400", name = "import-file-max-size", required = false)
	public long importFileMaxSize();

}