/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.content.internal.scheduler;

import com.liferay.layout.content.internal.configuration.LayoutContentVersionConfiguration;
import com.liferay.layout.content.service.LayoutContentVersionPreviewLocalService;
import com.liferay.petra.function.UnsafeRunnable;
import com.liferay.portal.configuration.metatype.bnd.util.ConfigurableUtil;
import com.liferay.portal.kernel.scheduler.SchedulerJobConfiguration;
import com.liferay.portal.kernel.scheduler.TimeUnit;
import com.liferay.portal.kernel.scheduler.TriggerConfiguration;

import java.util.Map;

import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Modified;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Lourdes Fernández Besada
 */
@Component(
	configurationPid = "com.liferay.layout.content.internal.configuration.LayoutContentVersionConfiguration",
	service = SchedulerJobConfiguration.class
)
public class CheckLayoutContentVersionPreviewsSchedulerJobConfiguration
	implements SchedulerJobConfiguration {

	@Override
	public UnsafeRunnable<Exception> getJobExecutorUnsafeRunnable() {
		return () ->
			_layoutContentVersionPreviewLocalService.
				checkLayoutContentVersionPreviews(
					_layoutContentVersionConfiguration.
						previewGenerationInProgressTimeoutMinutes(),
					_layoutContentVersionConfiguration.
						previewGenerationPendingTimeoutMinutes());
	}

	@Override
	public TriggerConfiguration getTriggerConfiguration() {
		return TriggerConfiguration.createTriggerConfiguration(
			_layoutContentVersionConfiguration.
				previewGenerationCheckIntervalMinutes(),
			TimeUnit.MINUTE);
	}

	@Activate
	@Modified
	protected void activate(Map<String, Object> properties) {
		_layoutContentVersionConfiguration =
			ConfigurableUtil.createConfigurable(
				LayoutContentVersionConfiguration.class, properties);
	}

	private volatile LayoutContentVersionConfiguration
		_layoutContentVersionConfiguration;

	@Reference
	private LayoutContentVersionPreviewLocalService
		_layoutContentVersionPreviewLocalService;

}