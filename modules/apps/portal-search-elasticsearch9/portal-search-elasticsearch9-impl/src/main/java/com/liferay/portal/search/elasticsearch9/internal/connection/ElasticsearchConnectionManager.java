/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.elasticsearch9.internal.connection;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.json.JsonpMapper;
import co.elastic.clients.json.jackson.JacksonJsonpMapper;

import com.liferay.osgi.service.tracker.collections.ActivationScope;
import com.liferay.petra.concurrent.DCLSingleton;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.configuration.metatype.bnd.util.ConfigurableUtil;
import com.liferay.portal.kernel.concurrent.SystemExecutorServiceUtil;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.CompanyConstants;
import com.liferay.portal.kernel.module.service.Snapshot;
import com.liferay.portal.kernel.util.Http;
import com.liferay.portal.kernel.util.MapUtil;
import com.liferay.portal.kernel.util.PortalInetSocketAddressEventListener;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.search.ccr.CrossClusterReplicationConfigurationHelper;
import com.liferay.portal.search.elasticsearch9.configuration.ElasticsearchConnectionConfiguration;
import com.liferay.portal.search.elasticsearch9.internal.configuration.ElasticsearchConfigurationObserver;
import com.liferay.portal.search.elasticsearch9.internal.configuration.ElasticsearchConfigurationWrapper;
import com.liferay.portal.search.elasticsearch9.internal.connection.constants.ConnectionConstants;
import com.liferay.portal.security.key.secret.SecretContext;
import com.liferay.portal.security.key.secret.SecretResolver;

import java.net.InetSocketAddress;

import java.util.Dictionary;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;

import org.osgi.framework.BundleContext;
import org.osgi.framework.Constants;
import org.osgi.service.cm.ManagedServiceFactory;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Michael C. Han
 */
@Component(
	service = {
		ElasticsearchClientResolver.class, ElasticsearchConnectionManager.class
	}
)
public class ElasticsearchConnectionManager
	implements ElasticsearchClientResolver, ElasticsearchConfigurationObserver {

	public void addElasticsearchConnection(
		ElasticsearchConnection elasticsearchConnection) {

		String connectionId = elasticsearchConnection.getConnectionId();

		if (connectionId == null) {
			if (_log.isWarnEnabled()) {
				_log.warn("Skipping connection because connection ID is null");
			}

			return;
		}

		ElasticsearchConnectionHolder elasticsearchConnectionHolder =
			new ElasticsearchConnectionHolder(elasticsearchConnection);

		ElasticsearchConnectionHolder previousElasticsearchConnectionHolder =
			_elasticsearchConnectionHolders.put(
				connectionId, elasticsearchConnectionHolder);

		if (previousElasticsearchConnectionHolder != null) {
			previousElasticsearchConnectionHolder.close();
		}

		ExecutorService executorService =
			SystemExecutorServiceUtil.getExecutorService();

		executorService.submit(elasticsearchConnectionHolder::get);
	}

	@Override
	public int compareTo(
		ElasticsearchConfigurationObserver elasticsearchConfigurationObserver) {

		return elasticsearchConfigurationWrapper.compare(
			this, elasticsearchConfigurationObserver);
	}

	public List<String> getActiveConnectionIds() {
		return TransformUtil.transform(
			_elasticsearchConnectionHolders.entrySet(),
			entry -> {
				ElasticsearchConnectionHolder elasticsearchConnectionHolder =
					entry.getValue();

				if (elasticsearchConnectionHolder.isActive()) {
					return entry.getKey();
				}

				return null;
			});
	}

	@Override
	public ElasticsearchClient getElasticsearchClient() {
		return getElasticsearchClient(null);
	}

	@Override
	public ElasticsearchClient getElasticsearchClient(String connectionId) {
		return getElasticsearchClient(connectionId, false);
	}

	@Override
	public ElasticsearchClient getElasticsearchClient(
		String connectionId, boolean preferLocalCluster) {

		ElasticsearchConnection elasticsearchConnection =
			getElasticsearchConnection(connectionId, preferLocalCluster);

		if (elasticsearchConnection == null) {
			throw new ElasticsearchConnectionNotInitializedException(
				_getExceptionMessage(
					"Elasticsearch connection not found.", connectionId,
					preferLocalCluster));
		}

		ElasticsearchClient elasticsearchClient =
			elasticsearchConnection.getElasticsearchClient();

		if (elasticsearchClient == null) {
			throw new ElasticsearchConnectionNotInitializedException(
				_getExceptionMessage(
					"Elasticsearch client not found.",
					elasticsearchConnection.getConnectionId(),
					preferLocalCluster));
		}

		return elasticsearchClient;
	}

	public ElasticsearchConnection getElasticsearchConnection() {
		return getElasticsearchConnection(null, false);
	}

	public ElasticsearchConnection getElasticsearchConnection(
		boolean preferLocalCluster) {

		return getElasticsearchConnection(null, preferLocalCluster);
	}

	public ElasticsearchConnection getElasticsearchConnection(
		String connectionId) {

		ElasticsearchConnectionHolder elasticsearchConnectionHolder =
			_elasticsearchConnectionHolders.get(connectionId);

		if (_log.isDebugEnabled()) {
			if (elasticsearchConnectionHolder != null) {
				_log.debug("Returning connection with ID: " + connectionId);
			}
			else {
				_log.debug(
					"Connection not found. Returning null for ID: " +
						connectionId);
			}
		}

		if (elasticsearchConnectionHolder == null) {
			return null;
		}

		return elasticsearchConnectionHolder.get();
	}

	@Override
	public JsonpMapper getJsonpMapper(String connectionId) {
		ElasticsearchConnection elasticsearchConnection;

		if (connectionId == null) {
			elasticsearchConnection = getElasticsearchConnection();
		}
		else {
			elasticsearchConnection = getElasticsearchConnection(connectionId);
		}

		if (elasticsearchConnection != null) {
			return elasticsearchConnection.getJsonpMapper();
		}

		return new JacksonJsonpMapper();
	}

	public String getLocalClusterConnectionId() {
		InetSocketAddress portalInetSocketAddress = _portalInetSocketAddress;

		CrossClusterReplicationConfigurationHelper
			currentCrossClusterReplicationConfigurationHelper =
				_crossClusterReplicationConfigurationHelperSnapshot.get();

		if (portalInetSocketAddress == null) {
			if (currentCrossClusterReplicationConfigurationHelper == null) {
				return null;
			}

			List<String> localClusterConnectionIds =
				currentCrossClusterReplicationConfigurationHelper.
					getLocalClusterConnectionIds();

			if (localClusterConnectionIds.isEmpty()) {
				return null;
			}

			return localClusterConnectionIds.get(0);
		}

		Map<String, String> localClusterConnectionConfigurations =
			currentCrossClusterReplicationConfigurationHelper.
				getLocalClusterConnectionIdsMap();

		String localClusterNodeHostName =
			portalInetSocketAddress.getHostName() + StringPool.COLON +
				portalInetSocketAddress.getPort();

		return localClusterConnectionConfigurations.get(
			localClusterNodeHostName);
	}

	@Override
	public int getPriority() {
		return 2;
	}

	public boolean isCrossClusterReplicationEnabled() {
		CrossClusterReplicationConfigurationHelper
			currentCrossClusterReplicationConfigurationHelper =
				_crossClusterReplicationConfigurationHelperSnapshot.get();

		if (currentCrossClusterReplicationConfigurationHelper == null) {
			return false;
		}

		return currentCrossClusterReplicationConfigurationHelper.
			isCrossClusterReplicationEnabled();
	}

	@Override
	public void onElasticsearchConfigurationUpdate() {
		applyConfigurations();
	}

	public void removeElasticsearchConnection(String connectionId) {
		if (connectionId == null) {
			return;
		}

		ElasticsearchConnectionHolder elasticsearchConnectionHolder =
			_elasticsearchConnectionHolders.remove(connectionId);

		if (elasticsearchConnectionHolder != null) {
			elasticsearchConnectionHolder.close();
		}
	}

	@Activate
	protected void activate(BundleContext bundleContext) {
		_activationScope.add(
			bundleContext.registerService(
				PortalInetSocketAddressEventListener.class,
				new ElasticsearchPortalInetSocketAddressEventListener(), null));
		_activationScope.add(
			bundleContext.registerService(
				ManagedServiceFactory.class,
				new ElasticsearchConnectionManagedServiceFactory(),
				MapUtil.singletonDictionary(
					Constants.SERVICE_PID,
					ElasticsearchConnectionConfiguration.class.getName())));

		elasticsearchConfigurationWrapper.register(this);

		applyConfigurations();
	}

	protected void applyConfigurations() {
		if (elasticsearchConfigurationWrapper.productionModeEnabled()) {
			if (Validator.isBlank(
					elasticsearchConfigurationWrapper.
						remoteClusterConnectionId())) {

				addElasticsearchConnection(
					_createRemoteElasticsearchConnection());
			}
		}
		else {
			removeElasticsearchConnection(
				ConnectionConstants.REMOTE_CONNECTION_ID);
		}
	}

	protected ProxyConfig createProxyConfig() {
		ProxyConfig.Builder proxyConfigBuilder = ProxyConfig.builder(http);

		return proxyConfigBuilder.networkAddresses(
			elasticsearchConfigurationWrapper.networkHostAddresses()
		).host(
			elasticsearchConfigurationWrapper.proxyHost()
		).password(
			elasticsearchConfigurationWrapper.proxyPassword()
		).port(
			elasticsearchConfigurationWrapper.proxyPort()
		).userName(
			elasticsearchConfigurationWrapper.proxyUserName()
		).build();
	}

	@Deactivate
	protected void deactivate() {
		elasticsearchConfigurationWrapper.unregister(this);

		_activationScope.close();

		for (ElasticsearchConnectionHolder elasticsearchConnectionHolder :
				_elasticsearchConnectionHolders.values()) {

			elasticsearchConnectionHolder.close();
		}
	}

	protected ElasticsearchConnection getElasticsearchConnection(
		String connectionId, boolean preferLocalCluster) {

		if (_log.isDebugEnabled()) {
			_log.debug("Connection requested for ID: " + connectionId);
		}

		if (!Validator.isBlank(connectionId)) {
			if (_log.isDebugEnabled()) {
				_log.debug("Getting connection with ID: " + connectionId);
			}

			return getElasticsearchConnection(connectionId);
		}

		if (!elasticsearchConfigurationWrapper.productionModeEnabled()) {
			if (_log.isDebugEnabled()) {
				_log.debug(
					"Getting " + ConnectionConstants.SIDECAR_CONNECTION_ID +
						" connection");
			}

			return getElasticsearchConnection(
				ConnectionConstants.SIDECAR_CONNECTION_ID);
		}

		if (preferLocalCluster && isCrossClusterReplicationEnabled()) {
			String localClusterConnectionId = getLocalClusterConnectionId();

			if (localClusterConnectionId != null) {
				if (_log.isDebugEnabled()) {
					_log.debug(
						"Getting local cluster connection with ID: " +
							localClusterConnectionId);
				}

				return getElasticsearchConnection(localClusterConnectionId);
			}
		}

		String remoteClusterConnectionId =
			elasticsearchConfigurationWrapper.remoteClusterConnectionId();

		if (Validator.isBlank(remoteClusterConnectionId)) {
			remoteClusterConnectionId =
				ConnectionConstants.REMOTE_CONNECTION_ID;
		}

		if (_log.isDebugEnabled()) {
			_log.debug(
				"Getting remote cluster connection with ID: " +
					remoteClusterConnectionId);
		}

		return getElasticsearchConnection(remoteClusterConnectionId);
	}

	@Reference
	protected ElasticsearchConfigurationWrapper
		elasticsearchConfigurationWrapper;

	@Reference
	protected Http http;

	private ElasticsearchConnection _createElasticsearchConnection(
		Dictionary<String, ?> properties) {

		ElasticsearchConnectionConfiguration
			elasticsearchConnectionConfiguration =
				ConfigurableUtil.createConfigurable(
					ElasticsearchConnectionConfiguration.class, properties);

		ElasticsearchConnection.Builder builder =
			new ElasticsearchConnection.Builder(
				elasticsearchConnectionConfiguration::networkHostAddresses);

		builder.active(
			elasticsearchConnectionConfiguration.active()
		).authenticationEnabled(
			elasticsearchConnectionConfiguration.authenticationEnabled()
		).compressionEnabled(
			elasticsearchConnectionConfiguration.compressionEnabled()
		).connectionId(
			elasticsearchConnectionConfiguration.connectionId()
		).httpSSLEnabled(
			elasticsearchConnectionConfiguration.httpSSLEnabled()
		).maxConnections(
			elasticsearchConnectionConfiguration.maxConnections()
		).maxConnectionsPerRoute(
			elasticsearchConnectionConfiguration.maxConnectionsPerRoute()
		).password(
			_secretResolver.resolve(
				CompanyConstants.SYSTEM,
				SecretContext.fromConfiguration("password", properties),
				elasticsearchConnectionConfiguration.password())
		).proxyConfig(
			_createProxyConfig(elasticsearchConnectionConfiguration, properties)
		).truststorePassword(
			_secretResolver.resolve(
				CompanyConstants.SYSTEM,
				SecretContext.fromConfiguration(
					"truststorePassword", properties),
				elasticsearchConnectionConfiguration.truststorePassword())
		).truststorePath(
			elasticsearchConnectionConfiguration.truststorePath()
		).truststoreType(
			elasticsearchConnectionConfiguration.truststoreType()
		).userName(
			elasticsearchConnectionConfiguration.username()
		);

		return builder.build();
	}

	private ProxyConfig _createProxyConfig(
		ElasticsearchConnectionConfiguration
			elasticsearchConnectionConfiguration,
		Dictionary<String, ?> properties) {

		ProxyConfig.Builder proxyConfigBuilder = ProxyConfig.builder(http);

		return proxyConfigBuilder.networkAddresses(
			elasticsearchConnectionConfiguration.networkHostAddresses()
		).host(
			elasticsearchConnectionConfiguration.proxyHost()
		).password(
			_secretResolver.resolve(
				CompanyConstants.SYSTEM,
				SecretContext.fromConfiguration("proxyPassword", properties),
				elasticsearchConnectionConfiguration.proxyPassword())
		).port(
			elasticsearchConnectionConfiguration.proxyPort()
		).userName(
			elasticsearchConnectionConfiguration.proxyUserName()
		).build();
	}

	private ElasticsearchConnection _createRemoteElasticsearchConnection() {
		ElasticsearchConnection.Builder builder =
			new ElasticsearchConnection.Builder(
				elasticsearchConfigurationWrapper::networkHostAddresses);

		builder.active(
			true
		).authenticationEnabled(
			elasticsearchConfigurationWrapper.authenticationEnabled()
		).connectionId(
			ConnectionConstants.REMOTE_CONNECTION_ID
		).compressionEnabled(
			elasticsearchConfigurationWrapper.compressionEnabled()
		).httpSSLEnabled(
			elasticsearchConfigurationWrapper.httpSSLEnabled()
		).maxConnections(
			elasticsearchConfigurationWrapper.maxConnections()
		).maxConnectionsPerRoute(
			elasticsearchConfigurationWrapper.maxConnectionsPerRoute()
		).password(
			elasticsearchConfigurationWrapper.password()
		).proxyConfig(
			createProxyConfig()
		).truststorePassword(
			elasticsearchConfigurationWrapper.truststorePassword()
		).truststorePath(
			elasticsearchConfigurationWrapper.truststorePath()
		).truststoreType(
			elasticsearchConfigurationWrapper.truststoreType()
		).userName(
			elasticsearchConfigurationWrapper.userName()
		);

		return builder.build();
	}

	private String _getExceptionMessage(
		String message, String connectionId, boolean preferLocalCluster) {

		return StringBundler.concat(
			message, " Production Mode Enabled: ",
			elasticsearchConfigurationWrapper.productionModeEnabled(),
			", Connection ID: ", connectionId, ", Prefer Local Cluster: ",
			preferLocalCluster, ", Cross-Cluster Replication Enabled: ",
			isCrossClusterReplicationEnabled(), ". Enable INFO logs on ",
			ElasticsearchConnectionManager.class, " for more information");
	}

	private static final Log _log = LogFactoryUtil.getLog(
		ElasticsearchConnectionManager.class);

	private static final Snapshot<CrossClusterReplicationConfigurationHelper>
		_crossClusterReplicationConfigurationHelperSnapshot = new Snapshot<>(
			ElasticsearchConnectionManager.class,
			CrossClusterReplicationConfigurationHelper.class, null, true);

	private final ActivationScope _activationScope = new ActivationScope();
	private final Map<String, ElasticsearchConnectionHolder>
		_elasticsearchConnectionHolders = new ConcurrentHashMap<>();
	private volatile InetSocketAddress _portalInetSocketAddress;

	@Reference
	private SecretResolver _secretResolver;

	private static class ElasticsearchConnectionHolder {

		public void close() {
			_closed = true;

			_dclSingleton.destroy(null);

			_elasticsearchConnection.close();
		}

		public ElasticsearchConnection get() {
			return _dclSingleton.getSingleton(this::_connect);
		}

		public boolean isActive() {
			return _elasticsearchConnection.isActive();
		}

		private ElasticsearchConnectionHolder(
			ElasticsearchConnection elasticsearchConnection) {

			_elasticsearchConnection = elasticsearchConnection;
		}

		private ElasticsearchConnection _connect() {
			if (_closed) {
				return null;
			}

			if (!_elasticsearchConnection.isActive()) {
				return _elasticsearchConnection;
			}

			_elasticsearchConnection.connect();

			return _elasticsearchConnection;
		}

		private volatile boolean _closed;
		private final DCLSingleton<ElasticsearchConnection> _dclSingleton =
			new DCLSingleton<>();
		private final ElasticsearchConnection _elasticsearchConnection;

	}

	private class ElasticsearchConnectionManagedServiceFactory
		implements ManagedServiceFactory {

		@Override
		public void deleted(String pid) {
			removeElasticsearchConnection(_connectionIds.remove(pid));
		}

		@Override
		public String getName() {
			return ElasticsearchConnectionConfiguration.class.getName();
		}

		@Override
		public void updated(String pid, Dictionary<String, ?> properties) {
			ElasticsearchConnection elasticsearchConnection =
				_createElasticsearchConnection(properties);

			String connectionId = elasticsearchConnection.getConnectionId();

			String previousConnectionId = null;

			if (connectionId == null) {
				previousConnectionId = _connectionIds.remove(pid);
			}
			else {
				previousConnectionId = _connectionIds.put(pid, connectionId);
			}

			if ((previousConnectionId != null) &&
				!previousConnectionId.equals(connectionId)) {

				removeElasticsearchConnection(previousConnectionId);
			}

			addElasticsearchConnection(elasticsearchConnection);
		}

		private final Map<String, String> _connectionIds =
			new ConcurrentHashMap<>();

	}

	private class ElasticsearchPortalInetSocketAddressEventListener
		implements PortalInetSocketAddressEventListener {

		@Override
		public void portalLocalInetSocketAddressConfigured(
			InetSocketAddress inetSocketAddress, boolean secure) {

			_portalInetSocketAddress = inetSocketAddress;
		}

		@Override
		public void portalServerInetSocketAddressConfigured(
			InetSocketAddress inetSocketAddress, boolean secure) {
		}

	}

}