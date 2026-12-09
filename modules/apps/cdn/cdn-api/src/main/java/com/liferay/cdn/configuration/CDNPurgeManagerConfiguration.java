/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.configuration;

import aQute.bnd.annotation.metatype.Meta;

import com.liferay.portal.configuration.metatype.annotations.ExtendedObjectClassDefinition;

/**
 * @author Lourdes Fernández Besada
 */
@ExtendedObjectClassDefinition(
	category = "cdn", featureFlagKey = "LPD-107638",
	scope = ExtendedObjectClassDefinition.Scope.SYSTEM
)
@Meta.OCD(
	id = "com.liferay.cdn.configuration.CDNPurgeManagerConfiguration",
	localization = "content/Language",
	name = "cdn-purge-manager-configuration-name"
)
public interface CDNPurgeManagerConfiguration {

	@Meta.AD(
		deflt = "1", description = "cdn-purge-thread-pool-size-help", min = "1",
		name = "purge-thread-pool-size", required = false
	)
	public int purgeThreadPoolSize();

}