/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.security.audit.router.internal.context;

import com.liferay.osgi.service.tracker.collections.map.ServiceTrackerMap;
import com.liferay.osgi.service.tracker.collections.map.ServiceTrackerMapFactory;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.security.audit.constants.AuditEventConstants;
import com.liferay.portal.security.audit.context.AuditMessageContext;
import com.liferay.portal.security.audit.context.AuditMessageContextRegistry;

import org.osgi.framework.BundleContext;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;

/**
 * @author Álvaro Saugar
 */
@Component(service = AuditMessageContextRegistry.class)
public class AuditMessageContextRegistryImpl
	implements AuditMessageContextRegistry {

	@Override
	public AuditMessageContext getAuditMessageContext(String name) {
		if (name == null) {
			return null;
		}

		if (name.equals(AuditEventConstants.CONTEXT_NAME_INSTANCE)) {
			return _instanceAuditMessageContext;
		}

		return _serviceTrackerMap.getService(name);
	}

	@Activate
	protected void activate(BundleContext bundleContext) {
		_serviceTrackerMap = ServiceTrackerMapFactory.openSingleValueMap(
			bundleContext, AuditMessageContext.class, null,
			(serviceReference, emitter) -> {
				String name = GetterUtil.getString(
					serviceReference.getProperty("audit.message.context.name"));

				if (Validator.isBlank(name)) {
					if (_log.isWarnEnabled()) {
						_log.warn("Audit message context name is blank");
					}

					return;
				}

				if (name.length() > 75) {
					if (_log.isWarnEnabled()) {
						_log.warn(
							"Audit message context name " + name +
								" is longer than 75 characters");
					}

					return;
				}

				if (StringUtil.equalsIgnoreCase(
						name, AuditEventConstants.CONTEXT_NAME_INSTANCE)) {

					if (_log.isWarnEnabled()) {
						_log.warn(
							"Audit message context name " + name +
								" is reserved");
					}

					return;
				}

				emitter.emit(name);
			});
	}

	@Deactivate
	protected void deactivate() {
		_serviceTrackerMap.close();
	}

	private static final Log _log = LogFactoryUtil.getLog(
		AuditMessageContextRegistryImpl.class);

	private final AuditMessageContext _instanceAuditMessageContext =
		new AuditMessageContext() {
		};
	private ServiceTrackerMap<String, AuditMessageContext> _serviceTrackerMap;

}