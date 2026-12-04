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
import com.liferay.portal.security.audit.constants.AuditEventConstants;
import com.liferay.portal.security.audit.context.AuditMessageContext;
import com.liferay.portal.security.audit.context.AuditMessageContextRegistry;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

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

				try {
					_validate(name);

					emitter.emit(name);
				}
				catch (IllegalArgumentException illegalArgumentException) {
					if (_log.isWarnEnabled()) {
						_log.warn(
							"Ignoring audit message context " + name,
							illegalArgumentException);
					}
				}
			});
	}

	@Deactivate
	protected void deactivate() {
		_serviceTrackerMap.close();
	}

	private void _validate(String name) {
		if (name.equals(AuditEventConstants.CONTEXT_NAME_INSTANCE)) {
			throw new IllegalArgumentException("Name is reserved");
		}

		Matcher matcher = _namePattern.matcher(name);

		if (!matcher.matches()) {
			throw new IllegalArgumentException(
				"Name does not match pattern " + _namePattern.pattern());
		}
	}

	private static final Log _log = LogFactoryUtil.getLog(
		AuditMessageContextRegistryImpl.class);

	private static final Pattern _namePattern = Pattern.compile("[A-Z0-9_]+");

	private final AuditMessageContext _instanceAuditMessageContext =
		new InstanceAuditMessageContext();
	private ServiceTrackerMap<String, AuditMessageContext> _serviceTrackerMap;

}