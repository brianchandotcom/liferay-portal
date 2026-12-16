/**
 * SPDX-FileCopyrightText: (c) 2023 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.opensearch2.internal.connection;

import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.configuration.metatype.bnd.util.ConfigurableUtil;
import com.liferay.portal.kernel.cluster.ClusterExecutor;
import com.liferay.portal.kernel.cluster.ClusterNode;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.CompanyConstants;
import com.liferay.portal.kernel.module.service.Snapshot;
import com.liferay.portal.kernel.util.Http;
import com.liferay.portal.kernel.util.MapUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.search.ccr.CrossClusterReplicationConfigurationHelper;
import com.liferay.portal.search.opensearch2.configuration.OpenSearchConnectionConfiguration;
import com.liferay.portal.search.opensearch2.internal.configuration.OpenSearchConfigurationWrapper;
import com.liferay.portal.security.key.secret.SecretContext;
import com.liferay.portal.security.key.secret.SecretResolver;

import java.net.InetAddress;

import java.util.Collection;
import java.util.Dictionary;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.opensearch.client.json.JsonpMapper;
import org.opensearch.client.json.jackson.JacksonJsonpMapper;
import org.opensearch.client.opensearch.OpenSearchClient;

import org.osgi.framework.BundleContext;
import org.osgi.framework.Constants;
import org.osgi.framework.ServiceRegistration;
import org.osgi.service.cm.ManagedServiceFactory;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Michael C. Han
 * @author Petteri Karttunen
 */
@Component(service = OpenSearchConnectionManager.class)
public class OpenSearchConnectionManagerImpl
	implements OpenSearchConnectionManager {

	@Override
	public void addOpenSearchConnection(
		OpenSearchConnection openSearchConnection) {

		String connectionId = openSearchConnection.getConnectionId();

		if (connectionId == null) {
			if (_log.isWarnEnabled()) {
				_log.warn("Skipping connection because connection ID is null");
			}

			return;
		}

		if (openSearchConnection.isActive()) {
			try {
				openSearchConnection.connect();
			}
			catch (RuntimeException runtimeException) {
				_log.error(
					"OpenSearch connection could not be established. Search " +
						"will be unavailable.",
					runtimeException);

				throw runtimeException;
			}
		}

		OpenSearchConnection previousOpenSearchConnection =
			_openSearchConnections.put(connectionId, openSearchConnection);

		if (previousOpenSearchConnection != null) {
			previousOpenSearchConnection.close();
		}
	}

	@Override
	public JsonpMapper getJsonpMapper(String connectionId) {
		OpenSearchConnection openSearchConnection;

		if (connectionId == null) {
			openSearchConnection = getOpenSearchConnection();
		}
		else {
			openSearchConnection = getOpenSearchConnection(connectionId);
		}

		if (openSearchConnection != null) {
			return openSearchConnection.getJsonpMapper();
		}

		return new JacksonJsonpMapper();
	}

	@Override
	public String getLocalClusterConnectionId() {
		ClusterNode localClusterNode = _clusterExecutor.getLocalClusterNode();

		CrossClusterReplicationConfigurationHelper
			currentCrossClusterReplicationConfigurationHelper =
				_crossClusterReplicationConfigurationHelperSnapshot.get();

		if (localClusterNode == null) {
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

		InetAddress portalInetAddress = localClusterNode.getPortalInetAddress();

		if ((portalInetAddress == null) ||
			(currentCrossClusterReplicationConfigurationHelper == null)) {

			return null;
		}

		Map<String, String> localClusterConnectionConfigurations =
			currentCrossClusterReplicationConfigurationHelper.
				getLocalClusterConnectionIdsMap();

		String localClusterNodeHostName =
			portalInetAddress.getHostName() + StringPool.COLON +
				localClusterNode.getPortalPort();

		return localClusterConnectionConfigurations.get(
			localClusterNodeHostName);
	}

	@Override
	public OpenSearchClient getOpenSearchClient() {
		return getOpenSearchClient(null);
	}

	@Override
	public OpenSearchClient getOpenSearchClient(String connectionId) {
		return getOpenSearchClient(connectionId, false);
	}

	@Override
	public OpenSearchClient getOpenSearchClient(
		String connectionId, boolean preferLocalCluster) {

		OpenSearchConnection openSearchConnection = getOpenSearchConnection(
			connectionId, preferLocalCluster);

		if (openSearchConnection == null) {
			throw new OpenSearchConnectionNotInitializedException(
				_getExceptionMessage(
					"OpenSearch connection not found.", connectionId,
					preferLocalCluster));
		}

		OpenSearchClient openSearchClient =
			openSearchConnection.getOpenSearchClient();

		if (openSearchClient == null) {
			throw new OpenSearchConnectionNotInitializedException(
				_getExceptionMessage(
					"OpenSearch client not found.",
					openSearchConnection.getConnectionId(),
					preferLocalCluster));
		}

		return openSearchClient;
	}

	@Override
	public OpenSearchConnection getOpenSearchConnection() {
		return getOpenSearchConnection(null, false);
	}

	@Override
	public OpenSearchConnection getOpenSearchConnection(
		boolean preferLocalCluster) {

		return getOpenSearchConnection(null, preferLocalCluster);
	}

	@Override
	public OpenSearchConnection getOpenSearchConnection(String connectionId) {
		if (Validator.isBlank(connectionId)) {
			throw new RuntimeException("OpenSearch connection not configured");
		}

		OpenSearchConnection openSearchConnection = _openSearchConnections.get(
			connectionId);

		if (openSearchConnection != null) {
			if (_log.isDebugEnabled()) {
				_log.debug("Returning connection with ID: " + connectionId);
			}

			return openSearchConnection;
		}

		throw new OpenSearchConnectionNotInitializedException(
			_getExceptionMessage(
				"OpenSearch connection not found.", connectionId, null));
	}

	@Override
	public Collection<OpenSearchConnection> getOpenSearchConnections() {
		return _openSearchConnections.values();
	}

	@Override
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
	public void removeOpenSearchConnection(String connectionId) {
		if (connectionId == null) {
			return;
		}

		OpenSearchConnection openSearchConnection = _openSearchConnections.get(
			connectionId);

		if (openSearchConnection == null) {
			return;
		}

		openSearchConnection.close();

		_openSearchConnections.remove(connectionId);
	}

	@Activate
	protected void activate(BundleContext bundleContext) {
		_serviceRegistration = bundleContext.registerService(
			ManagedServiceFactory.class,
			new OpenSearchConnectionManagedServiceFactory(),
			MapUtil.singletonDictionary(
				Constants.SERVICE_PID,
				OpenSearchConnectionConfiguration.class.getName()));
	}

	@Deactivate
	protected void deactivate() {
		_serviceRegistration.unregister();

		for (OpenSearchConnection openSearchConnection :
				_openSearchConnections.values()) {

			openSearchConnection.close();
		}
	}

	protected OpenSearchConnection getOpenSearchConnection(
		String connectionId, boolean preferLocalCluster) {

		if (_log.isDebugEnabled()) {
			_log.debug("Connection requested for ID: " + connectionId);
		}

		if (!Validator.isBlank(connectionId)) {
			if (_log.isDebugEnabled()) {
				_log.debug("Getting connection with ID: " + connectionId);
			}

			return getOpenSearchConnection(connectionId);
		}

		if (preferLocalCluster && isCrossClusterReplicationEnabled()) {
			String localClusterConnectionId = getLocalClusterConnectionId();

			if (localClusterConnectionId != null) {
				if (_log.isDebugEnabled()) {
					_log.debug(
						"Getting local cluster connection with ID: " +
							localClusterConnectionId);
				}

				return getOpenSearchConnection(localClusterConnectionId);
			}
		}

		String remoteClusterConnectionId =
			openSearchConfigurationWrapper.remoteClusterConnectionId();

		if (_log.isDebugEnabled()) {
			_log.debug(
				"Getting remote cluster connection with ID: " +
					remoteClusterConnectionId);
		}

		return getOpenSearchConnection(remoteClusterConnectionId);
	}

	@Reference
	protected OpenSearchConfigurationWrapper openSearchConfigurationWrapper;

	private OpenSearchConnection _createOpenSearchConnection(
		Dictionary<String, ?> properties) {

		OpenSearchConnectionConfiguration openSearchConnectionConfiguration =
			ConfigurableUtil.createConfigurable(
				OpenSearchConnectionConfiguration.class, properties);

		OpenSearchConnection.Builder openSearchConnectionBuilder =
			new OpenSearchConnection.Builder();

		return openSearchConnectionBuilder.active(
			openSearchConnectionConfiguration.active()
		).authenticationEnabled(
			openSearchConnectionConfiguration.authenticationEnabled()
		).compressionEnabled(
			openSearchConnectionConfiguration.compressionEnabled()
		).connectionId(
			openSearchConnectionConfiguration.connectionId()
		).httpSSLEnabled(
			openSearchConnectionConfiguration.httpSSLEnabled()
		).maxConnections(
			openSearchConnectionConfiguration.maxConnections()
		).maxConnectionsPerRoute(
			openSearchConnectionConfiguration.maxConnectionsPerRoute()
		).networkHostAddresses(
			openSearchConnectionConfiguration.networkHostAddresses()
		).password(
			_secretResolver.resolve(
				CompanyConstants.SYSTEM,
				SecretContext.fromConfiguration("password", properties),
				openSearchConnectionConfiguration.password())
		).proxyConfig(
			_createProxyConfig(openSearchConnectionConfiguration, properties)
		).truststorePassword(
			_secretResolver.resolve(
				CompanyConstants.SYSTEM,
				SecretContext.fromConfiguration(
					"truststorePassword", properties),
				openSearchConnectionConfiguration.truststorePassword())
		).truststorePath(
			openSearchConnectionConfiguration.truststorePath()
		).truststoreType(
			openSearchConnectionConfiguration.truststoreType()
		).userName(
			openSearchConnectionConfiguration.username()
		).build();
	}

	private ProxyConfig _createProxyConfig(
		OpenSearchConnectionConfiguration openSearchConnectionConfiguration,
		Dictionary<String, ?> properties) {

		ProxyConfig.Builder proxyConfigBuilder = ProxyConfig.builder(_http);

		return proxyConfigBuilder.host(
			openSearchConnectionConfiguration.proxyHost()
		).networkAddresses(
			openSearchConnectionConfiguration.networkHostAddresses()
		).password(
			_secretResolver.resolve(
				CompanyConstants.SYSTEM,
				SecretContext.fromConfiguration("proxyPassword", properties),
				openSearchConnectionConfiguration.proxyPassword())
		).port(
			openSearchConnectionConfiguration.proxyPort()
		).userName(
			openSearchConnectionConfiguration.proxyUserName()
		).build();
	}

	private String _getExceptionMessage(
		String message, String connectionId, Boolean preferLocalCluster) {

		return StringBundler.concat(
			message, " Connection ID: ", connectionId,
			", Prefer Local Cluster: ", preferLocalCluster,
			", Cross-Cluster Replication Enabled: ",
			isCrossClusterReplicationEnabled(), ". Enable INFO logs on ",
			OpenSearchConnectionManager.class, " for more information");
	}

	private static final Log _log = LogFactoryUtil.getLog(
		OpenSearchConnectionManagerImpl.class);

	private static final Snapshot<CrossClusterReplicationConfigurationHelper>
		_crossClusterReplicationConfigurationHelperSnapshot = new Snapshot<>(
			OpenSearchConnectionManagerImpl.class,
			CrossClusterReplicationConfigurationHelper.class, null, true);

	@Reference
	private ClusterExecutor _clusterExecutor;

	@Reference
	private Http _http;

	private final Map<String, OpenSearchConnection> _openSearchConnections =
		new ConcurrentHashMap<>();

	@Reference
	private SecretResolver _secretResolver;

	private ServiceRegistration<ManagedServiceFactory> _serviceRegistration;

	private class OpenSearchConnectionManagedServiceFactory
		implements ManagedServiceFactory {

		@Override
		public void deleted(String pid) {
			removeOpenSearchConnection(_connectionIds.remove(pid));
		}

		@Override
		public String getName() {
			return OpenSearchConnectionConfiguration.class.getName();
		}

		@Override
		public void updated(String pid, Dictionary<String, ?> properties) {
			OpenSearchConnection openSearchConnection =
				_createOpenSearchConnection(properties);

			String connectionId = openSearchConnection.getConnectionId();

			String previousConnectionId = null;

			if (connectionId == null) {
				previousConnectionId = _connectionIds.remove(pid);
			}
			else {
				previousConnectionId = _connectionIds.put(pid, connectionId);
			}

			if ((previousConnectionId != null) &&
				!previousConnectionId.equals(connectionId)) {

				removeOpenSearchConnection(previousConnectionId);
			}

			addOpenSearchConnection(openSearchConnection);
		}

		private final Map<String, String> _connectionIds =
			new ConcurrentHashMap<>();

	}

}