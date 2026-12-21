/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.content.internal.messaging;

import com.liferay.layout.content.internal.configuration.LayoutContentVersionConfiguration;
import com.liferay.layout.content.internal.constants.LayoutContentVersionPreviewDestinationNames;
import com.liferay.portal.configuration.metatype.bnd.util.ConfigurableUtil;
import com.liferay.portal.kernel.messaging.Destination;
import com.liferay.portal.kernel.messaging.DestinationConfiguration;
import com.liferay.portal.kernel.messaging.DestinationFactory;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;

import java.util.Dictionary;
import java.util.Map;

import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceRegistration;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Lourdes Fernández Besada
 */
@Component(
	configurationPid = "com.liferay.layout.content.internal.configuration.LayoutContentVersionConfiguration",
	service = {}
)
public class LayoutContentVersionPreviewMessagingConfigurator {

	@Activate
	protected void activate(
		BundleContext bundleContext, Map<String, Object> properties) {

		DestinationConfiguration destinationConfiguration =
			new DestinationConfiguration(
				DestinationConfiguration.DESTINATION_TYPE_PARALLEL,
				LayoutContentVersionPreviewDestinationNames.
					LAYOUT_CONTENT_VERSION_PREVIEW_GENERATION);

		LayoutContentVersionConfiguration layoutContentVersionConfiguration =
			ConfigurableUtil.createConfigurable(
				LayoutContentVersionConfiguration.class, properties);

		int workersCoreSize =
			layoutContentVersionConfiguration.
				previewGenerationWorkersCoreSize();

		destinationConfiguration.setWorkersCoreSize(workersCoreSize);

		destinationConfiguration.setWorkersMaxSize(
			Math.max(
				workersCoreSize, destinationConfiguration.getWorkersMaxSize()));

		Destination destination = _destinationFactory.createDestination(
			destinationConfiguration);

		Dictionary<String, Object> dictionary =
			HashMapDictionaryBuilder.<String, Object>put(
				"destination.name", destination.getName()
			).build();

		_serviceRegistration = bundleContext.registerService(
			Destination.class, destination, dictionary);
	}

	@Deactivate
	protected void deactivate() {
		if (_serviceRegistration != null) {
			_serviceRegistration.unregister();
		}
	}

	@Reference
	private DestinationFactory _destinationFactory;

	private ServiceRegistration<Destination> _serviceRegistration;

}