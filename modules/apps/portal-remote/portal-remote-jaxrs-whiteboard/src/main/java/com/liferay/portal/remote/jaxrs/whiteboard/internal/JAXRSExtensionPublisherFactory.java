/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.remote.jaxrs.whiteboard.internal;

import com.liferay.petra.reflect.ReflectionUtil;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.StringUtil;

import java.lang.reflect.Constructor;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;

import org.apache.aries.component.dsl.CachingServiceReference;
import org.apache.aries.component.dsl.OSGi;
import org.apache.aries.component.dsl.OSGiResult;
import org.apache.aries.jax.rs.whiteboard.internal.AriesJaxrsServiceRuntime;
import org.apache.aries.jax.rs.whiteboard.internal.Registry;
import org.apache.aries.jax.rs.whiteboard.internal.Whiteboard;
import org.apache.aries.jax.rs.whiteboard.internal.cxf.CxfJaxrsServiceRegistrator;
import org.apache.aries.jax.rs.whiteboard.internal.utils.ServiceTuple;

import org.osgi.framework.Bundle;
import org.osgi.framework.BundleContext;
import org.osgi.framework.Constants;
import org.osgi.framework.Filter;
import org.osgi.framework.FrameworkUtil;
import org.osgi.framework.InvalidSyntaxException;
import org.osgi.framework.ServiceObjects;
import org.osgi.framework.ServiceReference;
import org.osgi.service.jaxrs.runtime.JaxrsServiceRuntime;
import org.osgi.service.jaxrs.whiteboard.JaxrsWhiteboardConstants;

/**
 * @author Shuyang Zhou
 */
public class JAXRSExtensionPublisherFactory {

	public static Function<CachingServiceReference<Object>, Runnable> create(
		AriesJaxrsServiceRuntime ariesJaxrsServiceRuntime,
		BundleContext bundleContext,
		Registry<CxfJaxrsServiceRegistrator> registry,
		ServiceReference<JaxrsServiceRuntime> serviceReference) {

		return cachingServiceReference -> {
			if (!_isValid(cachingServiceReference)) {
				ariesJaxrsServiceRuntime.addInvalidExtension(
					cachingServiceReference);

				return () -> ariesJaxrsServiceRuntime.removeInvalidExtension(
					cachingServiceReference);
			}

			Object applicationSelect = cachingServiceReference.getProperty(
				JaxrsWhiteboardConstants.JAX_RS_APPLICATION_SELECT);

			if (applicationSelect == null) {
				OSGi<CxfJaxrsServiceRegistrator> osgi = registry.waitForService(
					"(osgi.jaxrs.name=.default)");

				OSGiResult osgiResult = osgi.run(
					bundleContext,
					cxfJaxrsServiceRegistrator -> _bind(
						ariesJaxrsServiceRuntime, bundleContext,
						cachingServiceReference, cxfJaxrsServiceRegistrator,
						serviceReference));

				return osgiResult::close;
			}

			ariesJaxrsServiceRuntime.addApplicationDependentExtension(
				cachingServiceReference);

			OSGi<CxfJaxrsServiceRegistrator> osgi = registry.waitForService(
				applicationSelect.toString());

			AtomicInteger count = new AtomicInteger();

			OSGiResult osgiResult = osgi.run(
				bundleContext,
				cxfJaxrsServiceRegistrator -> {
					if (count.getAndIncrement() == 0) {
						ariesJaxrsServiceRuntime.
							removeApplicationDependentExtension(
								cachingServiceReference);
					}

					OSGiResult bindingOSGiResult = _bind(
						ariesJaxrsServiceRuntime, bundleContext,
						cachingServiceReference, cxfJaxrsServiceRegistrator,
						serviceReference);

					return () -> {
						bindingOSGiResult.close();

						if (count.decrementAndGet() == 0) {
							ariesJaxrsServiceRuntime.
								addApplicationDependentExtension(
									cachingServiceReference);
						}
					};
				});

			return () -> {
				osgiResult.close();

				ariesJaxrsServiceRuntime.removeApplicationDependentExtension(
					cachingServiceReference);
			};
		};
	}

	private static OSGiResult _bind(
		AriesJaxrsServiceRuntime ariesJaxrsServiceRuntime,
		BundleContext bundleContext,
		CachingServiceReference<Object> cachingServiceReference,
		CxfJaxrsServiceRegistrator cxfJaxrsServiceRegistrator,
		ServiceReference<JaxrsServiceRuntime> serviceReference) {

		Binding binding = new Binding(
			ariesJaxrsServiceRuntime, bundleContext, cachingServiceReference,
			cxfJaxrsServiceRegistrator, serviceReference);

		binding._open();

		return binding::_close;
	}

	private static boolean _isFilter(Object value) {
		if (!(value instanceof String filterString)) {
			return false;
		}

		try {
			FrameworkUtil.createFilter(filterString);

			return true;
		}
		catch (InvalidSyntaxException invalidSyntaxException) {
			if (_log.isDebugEnabled()) {
				_log.debug(invalidSyntaxException);
			}
		}

		return false;
	}

	private static boolean _isValid(
		CachingServiceReference<Object> cachingServiceReference) {

		if (!ArrayUtil.exists(
				(String[])cachingServiceReference.getProperty(
					Constants.OBJECTCLASS),
				Whiteboard.SUPPORTED_EXTENSION_INTERFACES::containsKey)) {

			return false;
		}

		Object name = cachingServiceReference.getProperty(
			JaxrsWhiteboardConstants.JAX_RS_NAME);

		if (name != null) {
			String nameString = name.toString();

			if (nameString.startsWith(".") &&
				!nameString.equals(
					JaxrsWhiteboardConstants.JAX_RS_DEFAULT_APPLICATION)) {

				if (_log.isWarnEnabled()) {
					_log.warn(
						JaxrsWhiteboardConstants.JAX_RS_NAME +
							" is invalid in " + cachingServiceReference);
				}

				return false;
			}
		}

		Object applicationSelect = cachingServiceReference.getProperty(
			JaxrsWhiteboardConstants.JAX_RS_APPLICATION_SELECT);

		if ((applicationSelect != null) && !_isFilter(applicationSelect)) {
			if (_log.isWarnEnabled()) {
				_log.warn(
					JaxrsWhiteboardConstants.JAX_RS_APPLICATION_SELECT +
						" is invalid in " + cachingServiceReference);
			}

			return false;
		}

		for (String filterString :
				_toStrings(
					cachingServiceReference.getProperty(
						JaxrsWhiteboardConstants.JAX_RS_EXTENSION_SELECT))) {

			if (!_isFilter(filterString)) {
				if (_log.isWarnEnabled()) {
					_log.warn(
						JaxrsWhiteboardConstants.JAX_RS_EXTENSION_SELECT +
							" is invalid in " + cachingServiceReference);
				}

				return false;
			}
		}

		return true;
	}

	private static String[] _toStrings(Object value) {
		if (value == null) {
			return new String[0];
		}

		if (value instanceof Collection<?> collection) {
			return ArrayUtil.toStringArray(collection);
		}

		if (value instanceof String[] strings) {
			return strings;
		}

		return new String[] {value.toString()};
	}

	private static final Log _log = LogFactoryUtil.getLog(
		JAXRSExtensionPublisherFactory.class);

	private static final Constructor<?> _serviceTupleConstructor;

	static {
		try {
			_serviceTupleConstructor =
				ServiceTuple.class.getDeclaredConstructor(
					CachingServiceReference.class, ServiceObjects.class,
					Object.class);

			_serviceTupleConstructor.setAccessible(true);
		}
		catch (NoSuchMethodException noSuchMethodException) {
			throw new ExceptionInInitializerError(noSuchMethodException);
		}
	}

	private static class Binding {

		private Binding(
			AriesJaxrsServiceRuntime ariesJaxrsServiceRuntime,
			BundleContext bundleContext,
			CachingServiceReference<Object> cachingServiceReference,
			CxfJaxrsServiceRegistrator cxfJaxrsServiceRegistrator,
			ServiceReference<JaxrsServiceRuntime> serviceReference) {

			_ariesJaxrsServiceRuntime = ariesJaxrsServiceRuntime;
			_bundleContext = bundleContext;
			_cachingServiceReference = cachingServiceReference;
			_cxfJaxrsServiceRegistrator = cxfJaxrsServiceRegistrator;
			_serviceReference = serviceReference;

			_properties = cxfJaxrsServiceRegistrator.getProperties();
		}

		private void _close() {
			for (OSGiResult osgiResult : _osgiResults) {
				osgiResult.close();
			}

			_unregister();

			_ariesJaxrsServiceRuntime.removeDependentExtensionFromApplication(
				_properties, _cachingServiceReference);
		}

		private ServiceTuple<Object> _getServiceTuple() {
			Bundle bundle = _bundleContext.getBundle(
				GetterUtil.getLong(
					_properties.get(Constants.SERVICE_BUNDLEID)));

			BundleContext bundleContext = bundle.getBundleContext();

			ServiceObjects<Object> serviceObjects =
				bundleContext.getServiceObjects(
					_cachingServiceReference.getServiceReference());

			Object service = serviceObjects.getService();

			if (service == null) {
				return null;
			}

			try {
				return (ServiceTuple<Object>)
					_serviceTupleConstructor.newInstance(
						_cachingServiceReference, serviceObjects, service);
			}
			catch (ReflectiveOperationException reflectiveOperationException) {
				return ReflectionUtil.throwException(
					reflectiveOperationException);
			}
		}

		private boolean _isSatisfied(String filterString) {
			try {
				Filter filter = FrameworkUtil.createFilter(
					StringUtil.replace(
						filterString, "(objectClass=",
						"(original.objectClass="));

				if (filter.match(_serviceReference) ||
					filter.matches(_properties)) {

					return true;
				}

				return false;
			}
			catch (InvalidSyntaxException invalidSyntaxException) {
				if (_log.isDebugEnabled()) {
					_log.debug(invalidSyntaxException);
				}
			}

			return true;
		}

		private void _open() {
			String[] filterStrings = _toStrings(
				_cachingServiceReference.getProperty(
					JaxrsWhiteboardConstants.JAX_RS_EXTENSION_SELECT));

			List<String> unsatisfiedFilterStrings = new ArrayList<>();

			for (String filterString : filterStrings) {
				if (_isSatisfied(filterString)) {
					continue;
				}

				unsatisfiedFilterStrings.add(filterString);
			}

			if (unsatisfiedFilterStrings.isEmpty()) {
				_register();

				return;
			}

			_ariesJaxrsServiceRuntime.addDependentExtensionInApplication(
				_properties, _cachingServiceReference);

			for (String filterString : unsatisfiedFilterStrings) {
				OSGi<CachingServiceReference<?>> osgi =
					_cxfJaxrsServiceRegistrator.waitForExtension(filterString);

				AtomicInteger count = new AtomicInteger();

				_osgiResults.add(
					osgi.run(
						_bundleContext,
						extensionCachingServiceReference -> {
							if ((count.getAndIncrement() == 0) &&
								(_openGatesCount.incrementAndGet() ==
									unsatisfiedFilterStrings.size())) {

								_ariesJaxrsServiceRuntime.
									removeDependentExtensionFromApplication(
										_properties, _cachingServiceReference);

								_register();
							}

							return () -> {
								if ((count.decrementAndGet() == 0) &&
									(_openGatesCount.getAndDecrement() ==
										unsatisfiedFilterStrings.size())) {

									_unregister();

									_ariesJaxrsServiceRuntime.
										addDependentExtensionInApplication(
											_properties,
											_cachingServiceReference);
								}
							};
						}));
			}
		}

		private void _register() {
			ServiceTuple<Object> serviceTuple = _getServiceTuple();

			if (serviceTuple == null) {
				_ariesJaxrsServiceRuntime.addNotGettableExtension(
					_cachingServiceReference);

				_runnableReference.set(
					() -> _ariesJaxrsServiceRuntime.removeNotGettableExtension(
						_cachingServiceReference));

				return;
			}

			try {
				_cxfJaxrsServiceRegistrator.addProvider(serviceTuple);
			}
			catch (Exception exception) {
				serviceTuple.dispose();

				_log.error(
					"Unable to add extension " + _cachingServiceReference,
					exception);

				_ariesJaxrsServiceRuntime.addErroredExtension(
					_cachingServiceReference);

				_runnableReference.set(
					() -> _ariesJaxrsServiceRuntime.removeErroredExtension(
						_cachingServiceReference));

				return;
			}

			Object service = serviceTuple.getService();

			_ariesJaxrsServiceRuntime.addApplicationExtension(
				_properties::get, _cachingServiceReference, service.getClass());

			_cxfJaxrsServiceRegistrator.registerExtension(
				_cachingServiceReference);

			_runnableReference.set(
				() -> {
					_cxfJaxrsServiceRegistrator.unregisterExtension(
						_cachingServiceReference);

					_ariesJaxrsServiceRuntime.removeApplicationExtension(
						_properties::get, _cachingServiceReference);

					try {
						_cxfJaxrsServiceRegistrator.removeProvider(
							serviceTuple);
					}
					catch (Exception exception) {
						_log.error(
							"Unable to remove extension " +
								_cachingServiceReference,
							exception);
					}

					serviceTuple.dispose();
				});
		}

		private void _unregister() {
			Runnable runnable = _runnableReference.getAndSet(null);

			if (runnable != null) {
				runnable.run();
			}
		}

		private final AriesJaxrsServiceRuntime _ariesJaxrsServiceRuntime;
		private final BundleContext _bundleContext;
		private final CachingServiceReference<Object> _cachingServiceReference;
		private final CxfJaxrsServiceRegistrator _cxfJaxrsServiceRegistrator;
		private final AtomicInteger _openGatesCount = new AtomicInteger();
		private final List<OSGiResult> _osgiResults = new ArrayList<>();
		private final Map<String, ?> _properties;
		private final AtomicReference<Runnable> _runnableReference =
			new AtomicReference<>();
		private final ServiceReference<JaxrsServiceRuntime> _serviceReference;

	}

}