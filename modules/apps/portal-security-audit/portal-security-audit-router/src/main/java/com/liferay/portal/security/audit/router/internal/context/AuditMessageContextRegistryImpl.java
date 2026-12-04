/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.security.audit.router.internal.context;

import com.liferay.osgi.service.tracker.collections.map.ServiceTrackerMap;
import com.liferay.osgi.service.tracker.collections.map.ServiceTrackerMapFactory;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.SetUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.security.audit.constants.AuditEventConstants;
import com.liferay.portal.security.audit.context.AuditDeliveryPath;
import com.liferay.portal.security.audit.context.AuditMessageContext;
import com.liferay.portal.security.audit.context.AuditMessageContextRegistry;

import java.util.Collections;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceReference;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.util.tracker.ServiceTrackerCustomizer;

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
			bundleContext, AuditMessageContext.class, "audit.context.name",
			new AuditMessageContextServiceTrackerCustomizer(bundleContext));
	}

	@Deactivate
	protected void deactivate() {
		_serviceTrackerMap.close();
	}

	private void _validate(
		AuditMessageContext auditMessageContext, String name) {

		if (name.equals(AuditEventConstants.CONTEXT_NAME_INSTANCE)) {
			throw new IllegalArgumentException("Name is reserved");
		}

		Matcher matcher = _namePattern.matcher(name);

		if (!matcher.matches()) {
			throw new IllegalArgumentException(
				"Name does not match pattern " + _namePattern.pattern());
		}

		if (auditMessageContext.getMinimumRetentionDays() < 1) {
			throw new IllegalArgumentException(
				"Minimum retention is less than 1 day");
		}

		if (auditMessageContext.getMaximumRetentionDays() <
				auditMessageContext.getMinimumRetentionDays()) {

			throw new IllegalArgumentException(
				"Maximum retention is less than minimum retention");
		}

		if (Validator.isNull(auditMessageContext.getOAuth2ScopeName())) {
			throw new IllegalArgumentException("OAuth 2 scope name is null");
		}

		Set<AuditDeliveryPath> defaultAuditDeliveryPaths =
			auditMessageContext.getDefaultAuditDeliveryPaths();

		if (SetUtil.isEmpty(defaultAuditDeliveryPaths)) {
			throw new IllegalArgumentException("No default delivery path");
		}

		Set<AuditDeliveryPath> qualifyingAuditDeliveryPaths =
			auditMessageContext.getQualifyingAuditDeliveryPaths();

		if (SetUtil.isNotEmpty(qualifyingAuditDeliveryPaths) &&
			Collections.disjoint(
				defaultAuditDeliveryPaths, qualifyingAuditDeliveryPaths)) {

			throw new IllegalArgumentException(
				"No default delivery path is qualifying");
		}

		Set<String> resourceActions = auditMessageContext.getResourceActions();

		if (resourceActions == null) {
			return;
		}

		String prefix = StringUtil.toLowerCase(name) + StringPool.PERIOD;

		for (String resourceAction : resourceActions) {
			if (!resourceAction.startsWith(prefix)) {
				throw new IllegalArgumentException(
					StringBundler.concat(
						"Resource action ", resourceAction,
						" does not start with prefix ", prefix));
			}
		}
	}

	private static final Log _log = LogFactoryUtil.getLog(
		AuditMessageContextRegistryImpl.class);

	private static final Pattern _namePattern = Pattern.compile("[A-Z0-9_]+");

	private final AuditMessageContext _instanceAuditMessageContext =
		new InstanceAuditMessageContext();
	private ServiceTrackerMap<String, AuditMessageContext> _serviceTrackerMap;

	private class AuditMessageContextServiceTrackerCustomizer
		implements ServiceTrackerCustomizer
			<AuditMessageContext, AuditMessageContext> {

		public AuditMessageContextServiceTrackerCustomizer(
			BundleContext bundleContext) {

			_bundleContext = bundleContext;
		}

		@Override
		public AuditMessageContext addingService(
			ServiceReference<AuditMessageContext> serviceReference) {

			AuditMessageContext auditMessageContext = _bundleContext.getService(
				serviceReference);

			if (auditMessageContext == null) {
				return null;
			}

			String name = GetterUtil.getString(
				serviceReference.getProperty("audit.context.name"));

			try {
				_validate(auditMessageContext, name);

				return auditMessageContext;
			}
			catch (Exception exception) {
				if (_log.isWarnEnabled()) {
					_log.warn(
						"Ignoring audit message context " + name, exception);
				}
			}

			_bundleContext.ungetService(serviceReference);

			return null;
		}

		@Override
		public void modifiedService(
			ServiceReference<AuditMessageContext> serviceReference,
			AuditMessageContext auditMessageContext) {
		}

		@Override
		public void removedService(
			ServiceReference<AuditMessageContext> serviceReference,
			AuditMessageContext auditMessageContext) {

			_bundleContext.ungetService(serviceReference);
		}

		private final BundleContext _bundleContext;

	}

}