/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.security.audit.router.internal.context.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.security.audit.constants.AuditEventConstants;
import com.liferay.portal.security.audit.context.AuditMessageContext;
import com.liferay.portal.security.audit.context.AuditMessageContextRegistry;
import com.liferay.portal.test.log.LogCapture;
import com.liferay.portal.test.log.LogEntry;
import com.liferay.portal.test.log.LoggerTestUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import java.util.Collections;
import java.util.List;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.osgi.framework.Bundle;
import org.osgi.framework.BundleContext;
import org.osgi.framework.FrameworkUtil;
import org.osgi.framework.ServiceRegistration;

/**
 * @author Álvaro Saugar
 */
@RunWith(Arquillian.class)
public class AuditMessageContextRegistryTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Test
	public void testGetAuditMessageContext() throws Exception {
		AuditMessageContext instanceAuditMessageContext =
			_auditMessageContextRegistry.getAuditMessageContext(
				AuditEventConstants.CONTEXT_NAME_INSTANCE);

		Assert.assertEquals(
			Collections.emptyMap(),
			instanceAuditMessageContext.
				getAdditionalInfoAuditMessageFieldDataTypes());

		Assert.assertNull(
			_auditMessageContextRegistry.getAuditMessageContext(
				RandomTestUtil.randomString()));
		Assert.assertNull(
			_auditMessageContextRegistry.getAuditMessageContext(null));

		AuditMessageContext auditMessageContext1 = new AuditMessageContext() {
		};
		String name = RandomTestUtil.randomString(75);

		ServiceRegistration<AuditMessageContext> serviceRegistration1 =
			_registerAuditMessageContext(auditMessageContext1, name, 0);

		try {
			Assert.assertSame(
				auditMessageContext1,
				_auditMessageContextRegistry.getAuditMessageContext(name));

			AuditMessageContext auditMessageContext2 =
				new AuditMessageContext() {
				};

			ServiceRegistration<AuditMessageContext> serviceRegistration2 =
				_registerAuditMessageContext(auditMessageContext2, name, 1);

			try {
				Assert.assertSame(
					auditMessageContext2,
					_auditMessageContextRegistry.getAuditMessageContext(name));
			}
			finally {
				serviceRegistration2.unregister();
			}

			Assert.assertSame(
				auditMessageContext1,
				_auditMessageContextRegistry.getAuditMessageContext(name));
		}
		finally {
			serviceRegistration1.unregister();
		}

		Assert.assertNull(
			_auditMessageContextRegistry.getAuditMessageContext(name));

		_testGetAuditMessageContextWithInvalidName(
			"Audit message context name INSTANCE is reserved",
			AuditEventConstants.CONTEXT_NAME_INSTANCE);
		_testGetAuditMessageContextWithInvalidName(
			"Audit message context name instance is reserved", "instance");
		_testGetAuditMessageContextWithInvalidName(
			"Audit message context name is blank", null);

		name = RandomTestUtil.randomString(76);

		_testGetAuditMessageContextWithInvalidName(
			StringBundler.concat(
				"Audit message context name ", name,
				" is longer than 75 characters"),
			name);
	}

	private ServiceRegistration<AuditMessageContext>
		_registerAuditMessageContext(
			AuditMessageContext auditMessageContext, String name,
			int serviceRanking) {

		Bundle bundle = FrameworkUtil.getBundle(
			AuditMessageContextRegistryTest.class);

		BundleContext bundleContext = bundle.getBundleContext();

		return bundleContext.registerService(
			AuditMessageContext.class, auditMessageContext,
			HashMapDictionaryBuilder.<String, Object>put(
				"audit.message.context.name", () -> name
			).put(
				"service.ranking", serviceRanking
			).build());
	}

	private void _testGetAuditMessageContextWithInvalidName(
		String message, String name) {

		AuditMessageContext registeredAuditMessageContext =
			_auditMessageContextRegistry.getAuditMessageContext(name);

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				"com.liferay.portal.security.audit.router.internal.context." +
					"AuditMessageContextRegistryImpl",
				LoggerTestUtil.WARN)) {

			ServiceRegistration<AuditMessageContext> serviceRegistration =
				_registerAuditMessageContext(
					new AuditMessageContext() {
					},
					name, 0);

			try {
				Assert.assertSame(
					registeredAuditMessageContext,
					_auditMessageContextRegistry.getAuditMessageContext(name));

				List<LogEntry> logEntries = logCapture.getLogEntries();

				LogEntry logEntry = logEntries.get(0);

				Assert.assertEquals(message, logEntry.getMessage());

				Assert.assertEquals(
					logEntries.toString(), 1, logEntries.size());
			}
			finally {
				serviceRegistration.unregister();
			}
		}

		Assert.assertSame(
			registeredAuditMessageContext,
			_auditMessageContextRegistry.getAuditMessageContext(name));
	}

	@Inject
	private AuditMessageContextRegistry _auditMessageContextRegistry;

}