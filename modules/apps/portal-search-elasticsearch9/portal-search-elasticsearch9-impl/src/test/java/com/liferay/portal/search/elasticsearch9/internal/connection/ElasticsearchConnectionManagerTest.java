/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.elasticsearch9.internal.connection;

import co.elastic.clients.elasticsearch.ElasticsearchClient;

import com.liferay.portal.kernel.module.util.SystemBundleUtil;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.kernel.util.Http;
import com.liferay.portal.kernel.util.MapUtil;
import com.liferay.portal.kernel.util.ProxyFactory;
import com.liferay.portal.kernel.util.ProxyUtil;
import com.liferay.portal.search.elasticsearch9.internal.configuration.ElasticsearchConfigurationWrapper;
import com.liferay.portal.search.elasticsearch9.internal.connection.constants.ConnectionConstants;
import com.liferay.portal.security.key.secret.SecretContext;
import com.liferay.portal.security.key.secret.SecretResolver;
import com.liferay.portal.test.log.LogCapture;
import com.liferay.portal.test.log.LogEntry;
import com.liferay.portal.test.log.LoggerTestUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.util.Dictionary;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CountDownLatch;
import java.util.function.Supplier;

import org.junit.AfterClass;
import org.junit.Assert;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.MockedStatic;
import org.mockito.Mockito;

import org.osgi.framework.BundleContext;
import org.osgi.framework.FrameworkUtil;
import org.osgi.framework.ServiceRegistration;
import org.osgi.service.cm.ManagedServiceFactory;

/**
 * @author André de Oliveira
 */
public class ElasticsearchConnectionManagerTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@BeforeClass
	public static void setUpClass() {
		BundleContext bundleContext = SystemBundleUtil.getBundleContext();

		_frameworkUtilMockedStatic.when(
			() -> FrameworkUtil.getBundle(Mockito.any())
		).thenReturn(
			bundleContext.getBundle()
		);
	}

	@AfterClass
	public static void tearDownClass() {
		_frameworkUtilMockedStatic.close();
	}

	@Before
	public void setUp() {
		_resetAndSetUpMocks();

		_elasticsearchConnectionManager = _createElasticsearchConnectionManager(
			_sidecarElasticsearchConnection, _remoteElasticsearchConnection1,
			_remoteElasticsearchConnection2, _remoteElasticsearchConnection3);
	}

	@Test
	public void testActivateRemoteModeDisabled() {
		ElasticsearchConnectionManager elasticsearchConnectionManager =
			Mockito.spy(_elasticsearchConnectionManager);

		elasticsearchConnectionManager.activate(
			SystemBundleUtil.getBundleContext());

		Mockito.verify(
			elasticsearchConnectionManager, Mockito.never()
		).addElasticsearchConnection(
			Mockito.any()
		);

		Mockito.verify(
			elasticsearchConnectionManager
		).removeElasticsearchConnection(
			Mockito.any()
		);
	}

	@Test
	public void testActivateRemoteModeEnabledWithConnectionId() {
		Mockito.when(
			_elasticsearchConfigurationWrapper.productionModeEnabled()
		).thenReturn(
			true
		);

		Mockito.when(
			_elasticsearchConfigurationWrapper.remoteClusterConnectionId()
		).thenReturn(
			"test"
		);

		ElasticsearchConnectionManager elasticsearchConnectionManager =
			Mockito.spy(_elasticsearchConnectionManager);

		elasticsearchConnectionManager.activate(
			SystemBundleUtil.getBundleContext());

		Mockito.verify(
			elasticsearchConnectionManager, Mockito.never()
		).addElasticsearchConnection(
			Mockito.any()
		);

		Mockito.verify(
			elasticsearchConnectionManager, Mockito.never()
		).removeElasticsearchConnection(
			Mockito.any()
		);
	}

	@Test
	public void testActivateRemoteModeEnabledWithoutConnectionId() {
		Mockito.when(
			_elasticsearchConfigurationWrapper.productionModeEnabled()
		).thenReturn(
			true
		);

		Mockito.when(
			_elasticsearchConfigurationWrapper.remoteClusterConnectionId()
		).thenReturn(
			null
		);

		Mockito.when(
			_elasticsearchConfigurationWrapper.networkHostAddresses()
		).thenReturn(
			new String[] {"http://localhost:9200"}
		);

		ElasticsearchConnectionManager elasticsearchConnectionManager =
			Mockito.spy(_elasticsearchConnectionManager);

		elasticsearchConnectionManager.activate(
			SystemBundleUtil.getBundleContext());

		Mockito.verify(
			elasticsearchConnectionManager
		).addElasticsearchConnection(
			Mockito.any()
		);

		Mockito.verify(
			elasticsearchConnectionManager, Mockito.never()
		).removeElasticsearchConnection(
			Mockito.any()
		);
	}

	@Test
	public void testAddConnectionNoConnectionIdAndIsActive() {
		ElasticsearchConnection elasticsearchConnection = Mockito.mock(
			ElasticsearchConnection.class);

		Mockito.when(
			elasticsearchConnection.getConnectionId()
		).thenReturn(
			null
		);

		Mockito.when(
			elasticsearchConnection.isActive()
		).thenReturn(
			true
		);

		_elasticsearchConnectionManager.addElasticsearchConnection(
			elasticsearchConnection);

		Mockito.verify(
			elasticsearchConnection, Mockito.never()
		).isActive();

		Mockito.verify(
			elasticsearchConnection, Mockito.never()
		).connect();
	}

	@Test
	public void testAddConnectionNoConnectionIdAndIsNotActive() {
		ElasticsearchConnection elasticsearchConnection = Mockito.mock(
			ElasticsearchConnection.class);

		Mockito.when(
			elasticsearchConnection.getConnectionId()
		).thenReturn(
			null
		);

		Mockito.when(
			elasticsearchConnection.isActive()
		).thenReturn(
			false
		);

		_elasticsearchConnectionManager.addElasticsearchConnection(
			elasticsearchConnection);

		Mockito.verify(
			elasticsearchConnection, Mockito.never()
		).isActive();

		Mockito.verify(
			elasticsearchConnection, Mockito.never()
		).connect();
	}

	@Test
	public void testAddConnectionWithConnectionIdAndIsActive() {
		ElasticsearchConnection elasticsearchConnection = Mockito.mock(
			ElasticsearchConnection.class);

		Mockito.when(
			elasticsearchConnection.getConnectionId()
		).thenReturn(
			"test"
		);

		Mockito.when(
			elasticsearchConnection.isActive()
		).thenReturn(
			true
		);

		_elasticsearchConnectionManager.addElasticsearchConnection(
			elasticsearchConnection);

		_elasticsearchConnectionManager.getElasticsearchConnection(
			elasticsearchConnection.getConnectionId());

		Mockito.verify(
			elasticsearchConnection
		).isActive();

		Mockito.verify(
			elasticsearchConnection
		).connect();
	}

	@Test
	public void testAddConnectionWithConnectionIdAndIsNotActive() {
		ElasticsearchConnection elasticsearchConnection = Mockito.mock(
			ElasticsearchConnection.class);

		Mockito.when(
			elasticsearchConnection.getConnectionId()
		).thenReturn(
			"test"
		);

		Mockito.when(
			elasticsearchConnection.isActive()
		).thenReturn(
			false
		);

		_elasticsearchConnectionManager.addElasticsearchConnection(
			elasticsearchConnection);

		_elasticsearchConnectionManager.getElasticsearchConnection(
			elasticsearchConnection.getConnectionId());

		Mockito.verify(
			elasticsearchConnection
		).isActive();

		Mockito.verify(
			elasticsearchConnection, Mockito.never()
		).connect();
	}

	@Test
	public void testAddConnectionWithConnectionIdInUse() {
		ElasticsearchConnection elasticsearchConnection1 =
			_mockElasticsearchConnection("test");

		_elasticsearchConnectionManager.addElasticsearchConnection(
			elasticsearchConnection1);

		ElasticsearchConnection elasticsearchConnection2 =
			_mockElasticsearchConnection("test");

		_elasticsearchConnectionManager.addElasticsearchConnection(
			elasticsearchConnection2);

		Mockito.verify(
			elasticsearchConnection1
		).close();

		Assert.assertSame(
			elasticsearchConnection2,
			_elasticsearchConnectionManager.getElasticsearchConnection("test"));
	}

	@Test
	public void testApplyProxyConfigurationInElasticsearchConnection() {
		_enableRemoteMode();

		String[] networkHostAddresses = RandomTestUtil.randomStrings(10);

		Mockito.when(
			_elasticsearchConfigurationWrapper.networkHostAddresses()
		).thenReturn(
			networkHostAddresses
		);

		String proxyHost = RandomTestUtil.randomString();

		Mockito.when(
			_elasticsearchConfigurationWrapper.proxyHost()
		).thenReturn(
			proxyHost
		);

		String proxyPassword = RandomTestUtil.randomString();

		Mockito.when(
			_elasticsearchConfigurationWrapper.proxyPassword()
		).thenReturn(
			proxyPassword
		);

		int proxyPort = RandomTestUtil.randomInt();

		Mockito.when(
			_elasticsearchConfigurationWrapper.proxyPort()
		).thenReturn(
			proxyPort
		);

		String proxyUserName = RandomTestUtil.randomString();

		Mockito.when(
			_elasticsearchConfigurationWrapper.proxyUserName()
		).thenReturn(
			proxyUserName
		);

		_elasticsearchConnectionManager.applyConfigurations();

		ProxyConfig proxyConfig = ReflectionTestUtil.getFieldValue(
			_elasticsearchConnectionManager.getElasticsearchConnection(),
			"_proxyConfig");

		Assert.assertEquals(proxyHost, proxyConfig.getHost());
		Assert.assertEquals(proxyPassword, proxyConfig.getPassword());
		Assert.assertEquals(proxyPort, proxyConfig.getPort());
		Assert.assertEquals(proxyUserName, proxyConfig.getUserName());
	}

	@Test
	public void testDeactivate() throws Exception {
		String connectionId = RandomTestUtil.randomString();

		_updateConnectionConfiguration(
			RandomTestUtil.randomString(),
			HashMapDictionaryBuilder.<String, Object>put(
				"active", true
			).put(
				"connectionId", connectionId
			).build());

		ElasticsearchConnection elasticsearchConnection = _assertConnected(
			connectionId);

		_elasticsearchConnectionManager.deactivate();

		Assert.assertFalse(elasticsearchConnection.isConnected());

		Mockito.verify(
			_remoteElasticsearchConnection1
		).close();
	}

	@Test
	public void testGetActiveConnectionIdsWhileConnecting() throws Exception {
		ElasticsearchConnection elasticsearchConnection =
			_mockElasticsearchConnection("test");

		Mockito.when(
			elasticsearchConnection.isActive()
		).thenReturn(
			true
		);

		CountDownLatch connectCountDownLatch = new CountDownLatch(1);
		CountDownLatch releaseCountDownLatch = new CountDownLatch(1);

		Mockito.doAnswer(
			invocation -> {
				connectCountDownLatch.countDown();

				releaseCountDownLatch.await();

				return null;
			}
		).when(
			elasticsearchConnection
		).connect();

		_elasticsearchConnectionManager.addElasticsearchConnection(
			elasticsearchConnection);

		connectCountDownLatch.await();

		try {
			List<String> connectionIds =
				_elasticsearchConnectionManager.getActiveConnectionIds();

			Assert.assertTrue(connectionIds.contains("test"));
			Assert.assertFalse(connectionIds.contains(_REMOTE_3_CONNECTION_ID));
		}
		finally {
			releaseCountDownLatch.countDown();
		}

		Assert.assertSame(
			elasticsearchConnection,
			_elasticsearchConnectionManager.getElasticsearchConnection("test"));

		Mockito.verify(
			elasticsearchConnection
		).connect();
	}

	@Test
	public void testGetActiveConnectionIdsWithConnectionConfigurations()
		throws Exception {

		List<String> connectionIds =
			_elasticsearchConnectionManager.getActiveConnectionIds();

		String connectionId1 = RandomTestUtil.randomString();

		_updateConnectionConfiguration(
			RandomTestUtil.randomString(),
			HashMapDictionaryBuilder.<String, Object>put(
				"active", true
			).put(
				"connectionId", connectionId1
			).build());

		String connectionId2 = RandomTestUtil.randomString();

		_updateConnectionConfiguration(
			RandomTestUtil.randomString(),
			MapUtil.singletonDictionary("connectionId", connectionId2));

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				ElasticsearchConnectionManager.class.getName(),
				LoggerTestUtil.WARN)) {

			_updateConnectionConfiguration(
				RandomTestUtil.randomString(),
				MapUtil.singletonDictionary("active", true));

			List<LogEntry> logEntries = logCapture.getLogEntries();

			LogEntry logEntry = logEntries.get(0);

			Assert.assertEquals(
				"Skipping connection because connection ID is null",
				logEntry.getMessage());
			Assert.assertEquals(LoggerTestUtil.WARN, logEntry.getPriority());
			Assert.assertNull(logEntry.getThrowable());

			Assert.assertEquals(logEntries.toString(), 1, logEntries.size());
		}

		List<String> newConnectionIds =
			_elasticsearchConnectionManager.getActiveConnectionIds();

		Assert.assertTrue(newConnectionIds.contains(connectionId1));
		Assert.assertFalse(newConnectionIds.contains(connectionId2));
		Assert.assertEquals(
			newConnectionIds.toString(), connectionIds.size() + 1,
			newConnectionIds.size());
	}

	@Test
	public void testGetElasticsearchClientWithRemoteModeDisabled() {
		Assert.assertEquals(
			_sidecarElasticsearchConnection.getElasticsearchClient(),
			_elasticsearchConnectionManager.getElasticsearchClient());
	}

	@Test
	public void testGetElasticsearchClientWithRemoteModeDisabledAndConnectionId() {
		_setRemoteConnectionId(_REMOTE_1_CONNECTION_ID);

		Assert.assertEquals(
			_sidecarElasticsearchConnection.getElasticsearchClient(),
			_elasticsearchConnectionManager.getElasticsearchClient());

		_setRemoteConnectionId(_REMOTE_2_CONNECTION_ID);

		Assert.assertEquals(
			_sidecarElasticsearchConnection.getElasticsearchClient(),
			_elasticsearchConnectionManager.getElasticsearchClient());
	}

	@Test
	public void testGetElasticsearchClientWithRemoteModeEnabled() {
		_enableRemoteMode();

		Assert.assertEquals(
			_defaultRemoteElasticsearchConnection.getElasticsearchClient(),
			_elasticsearchConnectionManager.getElasticsearchClient());
	}

	@Test
	public void testGetElasticsearchClientWithRemoteModeEnabledAndConnectionId() {
		_enableRemoteMode();
		_setRemoteConnectionId(_REMOTE_1_CONNECTION_ID);

		Assert.assertEquals(
			_remoteElasticsearchConnection1.getElasticsearchClient(),
			_elasticsearchConnectionManager.getElasticsearchClient());

		_setRemoteConnectionId(_REMOTE_2_CONNECTION_ID);

		Assert.assertEquals(
			_remoteElasticsearchConnection2.getElasticsearchClient(),
			_elasticsearchConnectionManager.getElasticsearchClient());
	}

	@Test
	public void testGetElasticsearchConnectionAfterFailedConnect()
		throws Exception {

		ElasticsearchConnection elasticsearchConnection =
			_mockElasticsearchConnection("test");

		Mockito.when(
			elasticsearchConnection.isActive()
		).thenReturn(
			true
		);

		CountDownLatch countDownLatch = new CountDownLatch(1);

		Mockito.doAnswer(
			invocation -> {
				countDownLatch.countDown();

				throw new RuntimeException();
			}
		).doNothing(
		).when(
			elasticsearchConnection
		).connect();

		_elasticsearchConnectionManager.addElasticsearchConnection(
			elasticsearchConnection);

		countDownLatch.await();

		Assert.assertSame(
			elasticsearchConnection,
			_elasticsearchConnectionManager.getElasticsearchConnection("test"));

		Mockito.verify(
			elasticsearchConnection, Mockito.times(2)
		).connect();
	}

	@Test
	public void testGetElasticsearchConnectionWithChangedConnectionId()
		throws Exception {

		String connectionId1 = RandomTestUtil.randomString();
		String pid = RandomTestUtil.randomString();

		_updateConnectionConfiguration(
			pid,
			HashMapDictionaryBuilder.<String, Object>put(
				"active", true
			).put(
				"connectionId", connectionId1
			).build());

		ElasticsearchConnection elasticsearchConnection = _assertConnected(
			connectionId1);

		String connectionId2 = RandomTestUtil.randomString();

		_updateConnectionConfiguration(
			pid,
			HashMapDictionaryBuilder.<String, Object>put(
				"active", true
			).put(
				"connectionId", connectionId2
			).build());

		Assert.assertFalse(elasticsearchConnection.isConnected());

		_assertElasticsearchConnectionNotFound(connectionId1);

		_assertConnected(connectionId2);
	}

	@Test
	public void testGetElasticsearchConnectionWithConnectionConfiguration()
		throws Exception {

		boolean authenticationEnabled = RandomTestUtil.randomBoolean();
		boolean compressionEnabled = RandomTestUtil.randomBoolean();
		String connectionId = RandomTestUtil.randomString();
		boolean httpSSLEnabled = RandomTestUtil.randomBoolean();
		int maxConnections = RandomTestUtil.randomInt();
		int maxConnectionsPerRoute = RandomTestUtil.randomInt();
		String[] networkHostAddresses = RandomTestUtil.randomStrings(10);
		String password = RandomTestUtil.randomString();
		String proxyHost = RandomTestUtil.randomString();
		String proxyPassword = RandomTestUtil.randomString();
		int proxyPort = RandomTestUtil.randomInt();
		String proxyUserName = RandomTestUtil.randomString();
		String truststorePassword = RandomTestUtil.randomString();
		String truststorePath = RandomTestUtil.randomString();
		String truststoreType = RandomTestUtil.randomString();
		String userName = RandomTestUtil.randomString();

		_updateConnectionConfiguration(
			RandomTestUtil.randomString(),
			HashMapDictionaryBuilder.<String, Object>put(
				"active", false
			).put(
				"authenticationEnabled", authenticationEnabled
			).put(
				"compressionEnabled", compressionEnabled
			).put(
				"connectionId", connectionId
			).put(
				"httpSSLEnabled", httpSSLEnabled
			).put(
				"maxConnections", maxConnections
			).put(
				"maxConnectionsPerRoute", maxConnectionsPerRoute
			).put(
				"networkHostAddresses", networkHostAddresses
			).put(
				"password", password
			).put(
				"proxyHost", proxyHost
			).put(
				"proxyPassword", proxyPassword
			).put(
				"proxyPort", proxyPort
			).put(
				"proxyUserName", proxyUserName
			).put(
				"truststorePassword", truststorePassword
			).put(
				"truststorePath", truststorePath
			).put(
				"truststoreType", truststoreType
			).put(
				"username", userName
			).build());

		ElasticsearchConnection elasticsearchConnection =
			_elasticsearchConnectionManager.getElasticsearchConnection(
				connectionId);

		Assert.assertFalse(elasticsearchConnection.isActive());
		Assert.assertEquals(
			Boolean.valueOf(authenticationEnabled),
			ReflectionTestUtil.getFieldValue(
				elasticsearchConnection, "_authenticationEnabled"));
		Assert.assertEquals(
			Boolean.valueOf(compressionEnabled),
			ReflectionTestUtil.getFieldValue(
				elasticsearchConnection, "_compressionEnabled"));
		Assert.assertFalse(elasticsearchConnection.isConnected());
		Assert.assertEquals(
			connectionId, elasticsearchConnection.getConnectionId());
		Assert.assertEquals(
			Boolean.valueOf(httpSSLEnabled),
			ReflectionTestUtil.getFieldValue(
				elasticsearchConnection, "_httpSSLEnabled"));
		Assert.assertEquals(
			Integer.valueOf(maxConnections),
			ReflectionTestUtil.getFieldValue(
				elasticsearchConnection, "_maxConnections"));
		Assert.assertEquals(
			Integer.valueOf(maxConnectionsPerRoute),
			ReflectionTestUtil.getFieldValue(
				elasticsearchConnection, "_maxConnectionsPerRoute"));

		Supplier<String[]> networkHostAddressesSupplier =
			ReflectionTestUtil.getFieldValue(
				elasticsearchConnection, "_networkHostAddressesSupplier");

		Assert.assertArrayEquals(
			networkHostAddresses, networkHostAddressesSupplier.get());

		Assert.assertEquals(
			_resolve(password),
			ReflectionTestUtil.getFieldValue(
				elasticsearchConnection, "_password"));
		Assert.assertEquals(
			_resolve(truststorePassword),
			ReflectionTestUtil.getFieldValue(
				elasticsearchConnection, "_truststorePassword"));
		Assert.assertEquals(
			truststorePath,
			ReflectionTestUtil.getFieldValue(
				elasticsearchConnection, "_truststorePath"));
		Assert.assertEquals(
			truststoreType,
			ReflectionTestUtil.getFieldValue(
				elasticsearchConnection, "_truststoreType"));
		Assert.assertEquals(
			userName,
			ReflectionTestUtil.getFieldValue(
				elasticsearchConnection, "_userName"));

		ProxyConfig proxyConfig = ReflectionTestUtil.getFieldValue(
			elasticsearchConnection, "_proxyConfig");

		Assert.assertEquals(proxyHost, proxyConfig.getHost());
		Assert.assertEquals(_resolve(proxyPassword), proxyConfig.getPassword());
		Assert.assertEquals(proxyPort, proxyConfig.getPort());
		Assert.assertTrue(proxyConfig.shouldApplyCredentials());
		Assert.assertEquals(proxyUserName, proxyConfig.getUserName());
	}

	@Test
	public void testGetElasticsearchConnectionWithDeletedConnectionConfiguration()
		throws Exception {

		String connectionId = RandomTestUtil.randomString();
		String pid = RandomTestUtil.randomString();

		_updateConnectionConfiguration(
			pid,
			HashMapDictionaryBuilder.<String, Object>put(
				"active", true
			).put(
				"connectionId", connectionId
			).build());

		ElasticsearchConnection elasticsearchConnection = _assertConnected(
			connectionId);

		_deleteConnectionConfiguration(pid);

		Assert.assertFalse(elasticsearchConnection.isConnected());

		_assertElasticsearchConnectionNotFound(connectionId);
	}

	@Test
	public void testGetElasticsearchConnectionWithRemoteModeDisabled() {
		Assert.assertEquals(
			_sidecarElasticsearchConnection,
			_elasticsearchConnectionManager.getElasticsearchConnection());
	}

	@Test
	public void testGetElasticsearchConnectionWithRemoteModeEnabled() {
		_enableRemoteMode();

		Assert.assertEquals(
			_defaultRemoteElasticsearchConnection,
			_elasticsearchConnectionManager.getElasticsearchConnection());
	}

	@Test
	public void testGetElasticsearchConnectionWithRemoteModeEnabledAndConnectionId() {
		_enableRemoteMode();
		_setRemoteConnectionId(_REMOTE_1_CONNECTION_ID);

		Assert.assertEquals(
			_remoteElasticsearchConnection1,
			_elasticsearchConnectionManager.getElasticsearchConnection());

		_setRemoteConnectionId(_REMOTE_2_CONNECTION_ID);

		Assert.assertEquals(
			_remoteElasticsearchConnection2,
			_elasticsearchConnectionManager.getElasticsearchConnection());
	}

	@Test
	public void testGetElasticsearchConnectionWithUnchangedConnectionId()
		throws Exception {

		String connectionId = RandomTestUtil.randomString();
		String pid = RandomTestUtil.randomString();

		_updateConnectionConfiguration(
			pid,
			HashMapDictionaryBuilder.<String, Object>put(
				"active", true
			).put(
				"connectionId", connectionId
			).build());

		ElasticsearchConnection elasticsearchConnection = _assertConnected(
			connectionId);

		_updateConnectionConfiguration(
			pid,
			HashMapDictionaryBuilder.<String, Object>put(
				"active", true
			).put(
				"connectionId", connectionId
			).build());

		Assert.assertFalse(elasticsearchConnection.isConnected());
		Assert.assertNotSame(
			elasticsearchConnection, _assertConnected(connectionId));
	}

	@Test
	public void testGetElasticsearchConnectionWithUnknownConnectionId()
		throws Exception {

		_updateConnectionConfiguration(
			RandomTestUtil.randomString(),
			MapUtil.singletonDictionary(
				"connectionId", RandomTestUtil.randomString()));

		_assertElasticsearchConnectionNotFound(RandomTestUtil.randomString());
	}

	@Test
	public void testGetExplicitElasticsearchClientWhenRestClientNull() {
		try {
			_elasticsearchConnectionManager.getElasticsearchClient(
				_REMOTE_3_CONNECTION_ID);

			Assert.fail();
		}
		catch (ElasticsearchConnectionNotInitializedException
					elasticsearchConnectionNotInitializedException) {

			String message =
				elasticsearchConnectionNotInitializedException.getMessage();

			Assert.assertTrue(
				message.contains("Elasticsearch client not found"));
		}
	}

	@Test
	public void testGetExplicitElasticsearchClientWithRemoteModeDisabled() {
		Assert.assertEquals(
			_remoteElasticsearchConnection1.getElasticsearchClient(),
			_elasticsearchConnectionManager.getElasticsearchClient(
				_REMOTE_1_CONNECTION_ID));

		Assert.assertEquals(
			_remoteElasticsearchConnection2.getElasticsearchClient(),
			_elasticsearchConnectionManager.getElasticsearchClient(
				_REMOTE_2_CONNECTION_ID));
	}

	@Test
	public void testGetExplicitElasticsearchClientWithRemoteModeDisabledAndConnectionDoesNotExist() {
		try {
			_elasticsearchConnectionManager.getElasticsearchClient("none");

			Assert.fail();
		}
		catch (ElasticsearchConnectionNotInitializedException
					elasticsearchConnectionNotInitializedException) {

			String message =
				elasticsearchConnectionNotInitializedException.getMessage();

			Assert.assertTrue(
				message.contains("Elasticsearch connection not found"));
		}
	}

	@Test
	public void testGetExplicitElasticsearchClientWithRemoteModeDisabledAndDifferentConnectionId() {
		_setRemoteConnectionId(_REMOTE_1_CONNECTION_ID);

		Assert.assertEquals(
			_remoteElasticsearchConnection2.getElasticsearchClient(),
			_elasticsearchConnectionManager.getElasticsearchClient(
				_REMOTE_2_CONNECTION_ID));
	}

	@Test
	public void testGetExplicitElasticsearchClientWithRemoteModeDisabledAndIdNull() {
		Assert.assertEquals(
			_sidecarElasticsearchConnection.getElasticsearchClient(),
			_elasticsearchConnectionManager.getElasticsearchClient(null));
	}

	@Test
	public void testGetExplicitElasticsearchClientWithRemoteModeEnabled() {
		_enableRemoteMode();

		Assert.assertEquals(
			_remoteElasticsearchConnection1.getElasticsearchClient(),
			_elasticsearchConnectionManager.getElasticsearchClient(
				_REMOTE_1_CONNECTION_ID));

		Assert.assertEquals(
			_remoteElasticsearchConnection2.getElasticsearchClient(),
			_elasticsearchConnectionManager.getElasticsearchClient(
				_REMOTE_2_CONNECTION_ID));
	}

	@Test
	public void testGetExplicitElasticsearchClientWithRemoteModeEnabledAndConnectionDoesNotExist() {
		_enableRemoteMode();

		try {
			_elasticsearchConnectionManager.getElasticsearchClient("none");

			Assert.fail();
		}
		catch (ElasticsearchConnectionNotInitializedException
					elasticsearchConnectionNotInitializedException) {

			String message =
				elasticsearchConnectionNotInitializedException.getMessage();

			Assert.assertTrue(
				message.contains("Elasticsearch connection not found"));
		}
	}

	@Test
	public void testGetExplicitElasticsearchClientWithRemoteModeEnabledAndDifferentConnectionId() {
		_enableRemoteMode();
		_setRemoteConnectionId(_REMOTE_1_CONNECTION_ID);

		Assert.assertEquals(
			_remoteElasticsearchConnection2.getElasticsearchClient(),
			_elasticsearchConnectionManager.getElasticsearchClient(
				_REMOTE_2_CONNECTION_ID));
	}

	@Test
	public void testGetExplicitElasticsearchClientWithRemoteModeEnabledAndIdNull() {
		_enableRemoteMode();

		Assert.assertEquals(
			_defaultRemoteElasticsearchConnection.getElasticsearchClient(),
			_elasticsearchConnectionManager.getElasticsearchClient(null));
	}

	@Test
	public void testGetExplicitElasticsearchConnectionWhenConnectionDoesNotExist() {
		Assert.assertEquals(
			null,
			_elasticsearchConnectionManager.getElasticsearchConnection("none"));
	}

	@Test
	public void testGetExplicitElasticsearchConnectionWhenConnectionIdNull() {
		try {
			_elasticsearchConnectionManager.getElasticsearchConnection(null);

			Assert.fail();
		}
		catch (NullPointerException nullPointerException) {
		}
	}

	@Test
	public void testGetExplicitElasticsearchConnectionWithDifferentConnectionId() {
		_setRemoteConnectionId(_REMOTE_1_CONNECTION_ID);

		Assert.assertEquals(
			_remoteElasticsearchConnection2,
			_elasticsearchConnectionManager.getElasticsearchConnection(
				_REMOTE_2_CONNECTION_ID));
	}

	@Test
	public void testGetExplicitElasticsearchConnectionWithRemoteModeDisabled() {
		Assert.assertEquals(
			_remoteElasticsearchConnection1,
			_elasticsearchConnectionManager.getElasticsearchConnection(
				_REMOTE_1_CONNECTION_ID));

		Assert.assertEquals(
			_remoteElasticsearchConnection2,
			_elasticsearchConnectionManager.getElasticsearchConnection(
				_REMOTE_2_CONNECTION_ID));
	}

	@Test
	public void testGetExplicitElasticsearchConnectionWithRemoteModeEnabled() {
		_enableRemoteMode();

		Assert.assertEquals(
			_remoteElasticsearchConnection1,
			_elasticsearchConnectionManager.getElasticsearchConnection(
				_REMOTE_1_CONNECTION_ID));

		Assert.assertEquals(
			_remoteElasticsearchConnection2,
			_elasticsearchConnectionManager.getElasticsearchConnection(
				_REMOTE_2_CONNECTION_ID));
	}

	@Test
	public void testGetExplicitElasticsearchConnectionWithRemoteModeEnabledAndDifferentConnectionId() {
		_enableRemoteMode();
		_setRemoteConnectionId(_REMOTE_1_CONNECTION_ID);

		Assert.assertEquals(
			_remoteElasticsearchConnection2,
			_elasticsearchConnectionManager.getElasticsearchConnection(
				_REMOTE_2_CONNECTION_ID));
	}

	@Test
	public void testRemoveConnectionThatDoesNotExistWithConnectionId() {
		ElasticsearchConnection elasticsearchConnection = Mockito.mock(
			ElasticsearchConnection.class);

		Mockito.when(
			elasticsearchConnection.getConnectionId()
		).thenReturn(
			"test"
		);

		_elasticsearchConnectionManager.removeElasticsearchConnection(
			elasticsearchConnection.getConnectionId());

		Mockito.verify(
			elasticsearchConnection, Mockito.never()
		).close();
	}

	@Test
	public void testRemoveConnectionThatExistsWithConnectionId() {
		_elasticsearchConnectionManager.removeElasticsearchConnection(
			_remoteElasticsearchConnection1.getConnectionId());

		Mockito.verify(
			_remoteElasticsearchConnection1
		).close();
	}

	@Test
	public void testRemoveConnectionWithNullConnectionId() {
		_elasticsearchConnectionManager.removeElasticsearchConnection(null);
	}

	@Test
	public void testRemoveElasticsearchConnectionWithConnectionConfiguration()
		throws Exception {

		String connectionId = RandomTestUtil.randomString();
		String pid = RandomTestUtil.randomString();

		_updateConnectionConfiguration(
			pid,
			HashMapDictionaryBuilder.<String, Object>put(
				"active", true
			).put(
				"connectionId", connectionId
			).build());

		ElasticsearchConnection elasticsearchConnection = _assertConnected(
			connectionId);

		_elasticsearchConnectionManager.removeElasticsearchConnection(
			connectionId);

		Assert.assertFalse(elasticsearchConnection.isConnected());

		_assertElasticsearchConnectionNotFound(connectionId);

		_deleteConnectionConfiguration(pid);

		_assertElasticsearchConnectionNotFound(connectionId);
	}

	private ElasticsearchConnection _assertConnected(String connectionId) {
		ElasticsearchConnection elasticsearchConnection =
			_getConnectionConfigurationElasticsearchConnection(connectionId);

		Assert.assertSame(
			elasticsearchConnection,
			_elasticsearchConnectionManager.getElasticsearchConnection(
				connectionId));
		Assert.assertTrue(elasticsearchConnection.isConnected());

		ElasticsearchClient elasticsearchClient =
			elasticsearchConnection.getElasticsearchClient();

		Assert.assertSame(
			elasticsearchConnection,
			_elasticsearchConnectionManager.getElasticsearchConnection(
				connectionId));
		Assert.assertSame(
			elasticsearchClient,
			elasticsearchConnection.getElasticsearchClient());

		return elasticsearchConnection;
	}

	private void _assertElasticsearchConnectionNotFound(String connectionId) {
		Assert.assertNull(
			_elasticsearchConnectionManager.getElasticsearchConnection(
				connectionId));
	}

	private ElasticsearchConnectionManager
		_createElasticsearchConnectionManager(
			ElasticsearchConnection remoteElasticsearchConnection1,
			ElasticsearchConnection remoteElasticsearchConnection2,
			ElasticsearchConnection remoteElasticsearchConnection3,
			ElasticsearchConnection sidecarElasticsearchConnection) {

		ElasticsearchConnectionManager elasticsearchConnectionManager =
			new ElasticsearchConnectionManager() {
				{
					elasticsearchConfigurationWrapper =
						_elasticsearchConfigurationWrapper;
					http = _http;
				}
			};

		ReflectionTestUtil.setFieldValue(
			elasticsearchConnectionManager, "_secretResolver", _secretResolver);

		elasticsearchConnectionManager.addElasticsearchConnection(
			remoteElasticsearchConnection1);
		elasticsearchConnectionManager.addElasticsearchConnection(
			remoteElasticsearchConnection2);
		elasticsearchConnectionManager.addElasticsearchConnection(
			remoteElasticsearchConnection3);
		elasticsearchConnectionManager.addElasticsearchConnection(
			sidecarElasticsearchConnection);

		elasticsearchConnectionManager.activate(
			(BundleContext)ProxyUtil.newProxyInstance(
				BundleContext.class.getClassLoader(),
				new Class<?>[] {BundleContext.class},
				(proxy, method, args) -> {
					if (Objects.equals(method.getName(), "registerService")) {
						if (args[1] instanceof
								ManagedServiceFactory managedServiceFactory) {

							_managedServiceFactory = managedServiceFactory;
						}

						return ProxyFactory.newDummyInstance(
							ServiceRegistration.class);
					}

					return null;
				}));

		return elasticsearchConnectionManager;
	}

	private void _deleteConnectionConfiguration(String pid) {
		_managedServiceFactory.deleted(pid);
	}

	private void _enableRemoteMode() {
		Mockito.when(
			_elasticsearchConfigurationWrapper.productionModeEnabled()
		).thenReturn(
			true
		);

		_elasticsearchConnectionManager.addElasticsearchConnection(
			_defaultRemoteElasticsearchConnection);
	}

	private ElasticsearchConnection
		_getConnectionConfigurationElasticsearchConnection(
			String connectionId) {

		Map<String, ?> elasticsearchConnectionHolders =
			ReflectionTestUtil.getFieldValue(
				_elasticsearchConnectionManager,
				"_elasticsearchConnectionHolders");

		return ReflectionTestUtil.getFieldValue(
			elasticsearchConnectionHolders.get(connectionId),
			"_elasticsearchConnection");
	}

	private ElasticsearchConnection _mockElasticsearchConnection(
		String connectionId) {

		ElasticsearchConnection elasticsearchConnection = Mockito.mock(
			ElasticsearchConnection.class);

		Mockito.when(
			elasticsearchConnection.getConnectionId()
		).thenReturn(
			connectionId
		);

		return elasticsearchConnection;
	}

	private void _resetAndSetUpMocks() {
		Mockito.reset(
			_defaultRemoteElasticsearchConnection,
			_elasticsearchConfigurationWrapper, _remoteElasticsearchConnection1,
			_remoteElasticsearchConnection2, _remoteElasticsearchConnection3,
			_sidecarElasticsearchConnection);

		_setUpDefaultConnection();
		_setUpOperationModeResolver();
		_setUpRemoteConnection1();
		_setUpRemoteConnection2();
		_setUpRemoteConnection3();
		_setUpSidecarConnection();
	}

	private String _resolve(String value) {
		return "resolved:" + value;
	}

	private void _setRemoteConnectionId(String connectionId) {
		Mockito.when(
			_elasticsearchConfigurationWrapper.remoteClusterConnectionId()
		).thenReturn(
			connectionId
		);
	}

	private void _setUpDefaultConnection() {
		Mockito.when(
			_defaultRemoteElasticsearchConnection.getConnectionId()
		).thenReturn(
			ConnectionConstants.REMOTE_CONNECTION_ID
		);

		Mockito.when(
			_defaultRemoteElasticsearchConnection.getElasticsearchClient()
		).thenReturn(
			Mockito.mock(ElasticsearchClient.class)
		);

		Mockito.when(
			_defaultRemoteElasticsearchConnection.isActive()
		).thenReturn(
			true
		);
	}

	private void _setUpOperationModeResolver() {
		Mockito.when(
			_elasticsearchConfigurationWrapper.productionModeEnabled()
		).thenReturn(
			false
		);
	}

	private void _setUpRemoteConnection1() {
		Mockito.when(
			_remoteElasticsearchConnection1.getConnectionId()
		).thenReturn(
			_REMOTE_1_CONNECTION_ID
		);

		Mockito.when(
			_remoteElasticsearchConnection1.getElasticsearchClient()
		).thenReturn(
			Mockito.mock(ElasticsearchClient.class)
		);

		Mockito.when(
			_remoteElasticsearchConnection1.isActive()
		).thenReturn(
			true
		);
	}

	private void _setUpRemoteConnection2() {
		Mockito.when(
			_remoteElasticsearchConnection2.getConnectionId()
		).thenReturn(
			_REMOTE_2_CONNECTION_ID
		);

		Mockito.when(
			_remoteElasticsearchConnection2.getElasticsearchClient()
		).thenReturn(
			Mockito.mock(ElasticsearchClient.class)
		);

		Mockito.when(
			_remoteElasticsearchConnection2.isActive()
		).thenReturn(
			true
		);
	}

	private void _setUpRemoteConnection3() {
		Mockito.when(
			_remoteElasticsearchConnection3.getConnectionId()
		).thenReturn(
			_REMOTE_3_CONNECTION_ID
		);

		Mockito.when(
			_remoteElasticsearchConnection3.getElasticsearchClient()
		).thenReturn(
			null
		);

		Mockito.when(
			_remoteElasticsearchConnection3.isActive()
		).thenReturn(
			false
		);
	}

	private void _setUpSidecarConnection() {
		Mockito.when(
			_sidecarElasticsearchConnection.getConnectionId()
		).thenReturn(
			ConnectionConstants.SIDECAR_CONNECTION_ID
		);

		Mockito.when(
			_sidecarElasticsearchConnection.getElasticsearchClient()
		).thenReturn(
			Mockito.mock(ElasticsearchClient.class)
		);

		Mockito.when(
			_sidecarElasticsearchConnection.isActive()
		).thenReturn(
			true
		);
	}

	private void _updateConnectionConfiguration(
			String pid, Dictionary<String, ?> properties)
		throws Exception {

		_managedServiceFactory.updated(pid, properties);
	}

	private static final String _REMOTE_1_CONNECTION_ID = "remote 1";

	private static final String _REMOTE_2_CONNECTION_ID = "remote 2";

	private static final String _REMOTE_3_CONNECTION_ID = "remote 3";

	private static final MockedStatic<FrameworkUtil>
		_frameworkUtilMockedStatic = Mockito.mockStatic(FrameworkUtil.class);

	private final ElasticsearchConnection
		_defaultRemoteElasticsearchConnection = Mockito.mock(
			ElasticsearchConnection.class);
	private final ElasticsearchConfigurationWrapper
		_elasticsearchConfigurationWrapper = Mockito.mock(
			ElasticsearchConfigurationWrapper.class);
	private ElasticsearchConnectionManager _elasticsearchConnectionManager;
	private final Http _http = Mockito.mock(Http.class);
	private ManagedServiceFactory _managedServiceFactory;
	private final ElasticsearchConnection _remoteElasticsearchConnection1 =
		Mockito.mock(ElasticsearchConnection.class);
	private final ElasticsearchConnection _remoteElasticsearchConnection2 =
		Mockito.mock(ElasticsearchConnection.class);
	private final ElasticsearchConnection _remoteElasticsearchConnection3 =
		Mockito.mock(ElasticsearchConnection.class);

	private final SecretResolver _secretResolver = new SecretResolver() {

		@Override
		public String resolve(
			long companyId, SecretContext secretContext, String value) {

			return _resolve(value);
		}

		@Override
		public String resolve(long companyId, String value) {
			return _resolve(value);
		}

		@Override
		public String resolve(long companyId, String identifier, String value) {
			return _resolve(value);
		}

		@Override
		public String store(
			long companyId, SecretContext secretContext, String value) {

			return value;
		}

		@Override
		public String store(long companyId, String identifier, String value) {
			return value;
		}

	};

	private final ElasticsearchConnection _sidecarElasticsearchConnection =
		Mockito.mock(ElasticsearchConnection.class);

}