/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.content.internal.configuration;

import aQute.bnd.annotation.metatype.Meta;

import com.liferay.portal.configuration.metatype.annotations.ExtendedObjectClassDefinition;

/**
 * @author Lourdes Fernández Besada
 */
@ExtendedObjectClassDefinition(
	category = "pages", generateUI = false,
	scope = ExtendedObjectClassDefinition.Scope.SYSTEM
)
@Meta.OCD(
	id = "com.liferay.layout.content.internal.configuration.LayoutContentVersionConfiguration"
)
public interface LayoutContentVersionConfiguration {

	@Meta.AD(deflt = "300000", required = false)
	public long previewGenerationTimeoutMillis();

	@Meta.AD(deflt = "2", required = false)
	public int previewGenerationWorkersCoreSize();

	@Meta.AD(deflt = "5", required = false)
	public int previewGenerationWorkersMaxSize();

}