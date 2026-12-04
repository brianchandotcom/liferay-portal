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
import com.liferay.portal.kernel.util.SetUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.security.audit.constants.AuditEventConstants;
import com.liferay.portal.security.audit.context.AuditDeliveryPath;
import com.liferay.portal.security.audit.context.AuditMessageContext;
import com.liferay.portal.security.audit.context.AuditMessageContextRegistry;
import com.liferay.portal.test.log.LogCapture;
import com.liferay.portal.test.log.LogEntry;
import com.liferay.portal.test.log.LoggerTestUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import java.util.Collections;
import java.util.List;
import java.util.Set;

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
		AuditMessageContext auditMessageContext =
			_auditMessageContextRegistry.getAuditMessageContext(
				AuditEventConstants.CONTEXT_NAME_INSTANCE);

		Assert.assertEquals(
			Collections.singleton(AuditDeliveryPath.DATABASE),
			auditMessageContext.getDefaultAuditDeliveryPaths());
		Assert.assertEquals(
			1825, auditMessageContext.getMaximumRetentionDays());
		Assert.assertEquals(30, auditMessageContext.getMinimumRetentionDays());
		Assert.assertEquals(
			"audit.read", auditMessageContext.getOAuth2ScopeName());
		Assert.assertEquals(
			Collections.emptySet(),
			auditMessageContext.getQualifyingAuditDeliveryPaths());
		Assert.assertEquals(
			Collections.emptySet(), auditMessageContext.getResourceActions());

		Assert.assertNull(
			_auditMessageContextRegistry.getAuditMessageContext(
				RandomTestUtil.randomString()));
		Assert.assertNull(
			_auditMessageContextRegistry.getAuditMessageContext(null));

		String name = StringUtil.toUpperCase(RandomTestUtil.randomString());

		auditMessageContext = _getAuditMessageContext(name);

		ServiceRegistration<AuditMessageContext> serviceRegistration =
			_registerAuditMessageContext(auditMessageContext, name, 0);

		try {
			Assert.assertSame(
				auditMessageContext,
				_auditMessageContextRegistry.getAuditMessageContext(name));

			AuditMessageContext higherRankingAuditMessageContext =
				_getAuditMessageContext(name);

			ServiceRegistration<AuditMessageContext>
				higherRankingServiceRegistration = _registerAuditMessageContext(
					higherRankingAuditMessageContext, name, 1);

			try {
				Assert.assertSame(
					higherRankingAuditMessageContext,
					_auditMessageContextRegistry.getAuditMessageContext(name));
			}
			finally {
				higherRankingServiceRegistration.unregister();
			}

			Assert.assertSame(
				auditMessageContext,
				_auditMessageContextRegistry.getAuditMessageContext(name));
		}
		finally {
			serviceRegistration.unregister();
		}

		Assert.assertNull(
			_auditMessageContextRegistry.getAuditMessageContext(name));

		_testGetAuditMessageContextWithInvalidAuditMessageContext(
			_getAuditMessageContext(AuditEventConstants.CONTEXT_NAME_INSTANCE),
			AuditEventConstants.CONTEXT_NAME_INSTANCE, "Name is reserved");
		_testGetAuditMessageContextWithInvalidAuditMessageContext(
			_getAuditMessageContext(name), StringUtil.toLowerCase(name),
			"Name does not match pattern [A-Z0-9_]+");
		_testGetAuditMessageContextWithInvalidAuditMessageContext(
			new TestAuditMessageContext(
				Collections.emptySet(), 30, 30, RandomTestUtil.randomString(),
				Collections.emptySet(), Collections.emptySet()),
			name, "No default delivery path");
		_testGetAuditMessageContextWithInvalidAuditMessageContext(
			new TestAuditMessageContext(
				Collections.singleton(AuditDeliveryPath.DATABASE), 29, 30,
				RandomTestUtil.randomString(), Collections.emptySet(),
				Collections.emptySet()),
			name, "Maximum retention is less than minimum retention");
		_testGetAuditMessageContextWithInvalidAuditMessageContext(
			new TestAuditMessageContext(
				Collections.singleton(AuditDeliveryPath.DATABASE), 30, 0,
				RandomTestUtil.randomString(), Collections.emptySet(),
				Collections.emptySet()),
			name, "Minimum retention is less than 1 day");

		_testGetAuditMessageContextWithInvalidAuditMessageContext(
			new TestAuditMessageContext(
				Collections.singleton(AuditDeliveryPath.DATABASE), 30, 30,
				RandomTestUtil.randomString(), Collections.emptySet(),
				Collections.singleton("instance.user.add")),
			name,
			StringBundler.concat(
				"Resource action instance.user.add does not start with prefix ",
				StringUtil.toLowerCase(name), "."));
		_testGetAuditMessageContextWithInvalidAuditMessageContext(
			new TestAuditMessageContext(
				Collections.singleton(AuditDeliveryPath.DATABASE), 30, 30,
				RandomTestUtil.randomString(),
				Collections.singleton(AuditDeliveryPath.FILESYSTEM),
				Collections.emptySet()),
			name, "No default delivery path is qualifying");
		_testGetAuditMessageContextWithInvalidAuditMessageContext(
			new TestAuditMessageContext(
				Collections.singleton(AuditDeliveryPath.DATABASE), 30, 30, null,
				Collections.emptySet(), Collections.emptySet()),
			name, "OAuth 2 scope name is null");

		String reason = RandomTestUtil.randomString();

		_testGetAuditMessageContextWithInvalidAuditMessageContext(
			new TestAuditMessageContext(
				Collections.singleton(AuditDeliveryPath.DATABASE), 30, 30,
				RandomTestUtil.randomString(), Collections.emptySet(),
				Collections.emptySet()) {

				@Override
				public Set<String> getResourceActions() {
					throw new IllegalStateException(reason);
				}

			},
			name, reason);
	}

	private AuditMessageContext _getAuditMessageContext(String name) {
		return new TestAuditMessageContext(
			Collections.singleton(AuditDeliveryPath.DATABASE), 730, 30,
			RandomTestUtil.randomString(),
			SetUtil.fromArray(
				AuditDeliveryPath.DATA_PUSH, AuditDeliveryPath.DATABASE),
			Collections.singleton(StringUtil.toLowerCase(name) + ".agent.run"));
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
				"audit.context.name", name
			).put(
				"service.ranking", serviceRanking
			).build());
	}

	private void _testGetAuditMessageContextWithInvalidAuditMessageContext(
		AuditMessageContext auditMessageContext, String name, String reason) {

		AuditMessageContext registeredAuditMessageContext =
			_auditMessageContextRegistry.getAuditMessageContext(name);

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				"com.liferay.portal.security.audit.router.internal.context." +
					"AuditMessageContextRegistryImpl",
				LoggerTestUtil.WARN)) {

			ServiceRegistration<AuditMessageContext> serviceRegistration =
				_registerAuditMessageContext(auditMessageContext, name, 0);

			try {
				Assert.assertSame(
					registeredAuditMessageContext,
					_auditMessageContextRegistry.getAuditMessageContext(name));

				List<LogEntry> logEntries = logCapture.getLogEntries();

				LogEntry logEntry = logEntries.get(0);

				Assert.assertEquals(
					"Ignoring audit message context " + name,
					logEntry.getMessage());

				Throwable throwable = logEntry.getThrowable();

				Assert.assertEquals(reason, throwable.getMessage());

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