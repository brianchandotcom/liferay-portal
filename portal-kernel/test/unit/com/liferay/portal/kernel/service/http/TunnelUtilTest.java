/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.kernel.service.http;

import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.security.auth.HttpPrincipal;
import com.liferay.portal.kernel.security.auth.tunnel.TunnelAuthenticationManager;
import com.liferay.portal.kernel.security.auth.tunnel.TunnelAuthenticationManagerUtil;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.util.FIPSModeTestUtil;
import com.liferay.portal.kernel.test.util.PropsValuesTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.MethodHandler;
import com.liferay.portal.kernel.util.MethodKey;
import com.liferay.portal.kernel.util.ObjectValuePair;

import com.sun.net.httpserver.HttpServer;

import java.io.ObjectInputStream;

import java.net.InetAddress;
import java.net.InetSocketAddress;

import java.util.concurrent.atomic.AtomicReference;

import org.junit.Assert;
import org.junit.Test;

import org.mockito.Mockito;

/**
 * @author Caio Farias
 */
public class TunnelUtilTest {

	@Test
	public void testGetConnection() throws Exception {
		String hostName = RandomTestUtil.randomString();
		int hostPort = RandomTestUtil.randomInt(1, 65535);

		HttpPrincipal httpPrincipal = new HttpPrincipal(
			StringBundler.concat("https://", hostName, ":", hostPort));

		try (AutoCloseable autoCloseable =
				ReflectionTestUtil.setFieldValueWithAutoCloseable(
					TunnelUtil.class, "_VERIFY_SSL_HOSTNAME", false);
			SafeCloseable safeCloseable =
				PropsValuesTestUtil.swapWithSafeCloseable(
					"FIPS_ENABLED", true)) {

			FIPSModeTestUtil.assertSecurityException(
				"SSL hostname verification must be enabled in FIPS mode",
				() -> ReflectionTestUtil.invoke(
					TunnelUtil.class, "_getConnection",
					new Class<?>[] {HttpPrincipal.class}, httpPrincipal));
		}
	}

	@Test
	public void testInvoke() throws Exception {
		HttpServer httpServer = HttpServer.create(
			new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
		AtomicReference<Object> atomicReference = new AtomicReference<>();

		httpServer.createContext(
			"/api/liferay/do",
			httpExchange -> {
				try (ObjectInputStream objectInputStream =
						new ObjectInputStream(httpExchange.getRequestBody())) {

					atomicReference.set(objectInputStream.readObject());
				}
				catch (ClassNotFoundException classNotFoundException) {
					throw new RuntimeException(classNotFoundException);
				}

				httpExchange.sendResponseHeaders(200, -1);

				httpExchange.close();
			});

		httpServer.start();

		InetSocketAddress inetSocketAddress = httpServer.getAddress();

		HttpPrincipal httpPrincipal = new HttpPrincipal(
			StringBundler.concat(
				"http://", inetSocketAddress.getHostString(), ":",
				inetSocketAddress.getPort()),
			RandomTestUtil.randomString(), RandomTestUtil.randomString(), true);

		MethodHandler methodHandler = new MethodHandler(
			new MethodKey(String.class, "valueOf", Object.class),
			RandomTestUtil.randomString());

		try (AutoCloseable autoCloseable =
				ReflectionTestUtil.setFieldValueWithAutoCloseable(
					TunnelAuthenticationManagerUtil.class,
					"_tunnelAuthenticationManager",
					Mockito.mock(TunnelAuthenticationManager.class))) {

			TunnelUtil.invoke(httpPrincipal, methodHandler);
		}
		finally {
			httpServer.stop(0);
		}

		ObjectValuePair<HttpPrincipal, MethodHandler> objectValuePair =
			(ObjectValuePair<HttpPrincipal, MethodHandler>)
				atomicReference.get();

		HttpPrincipal serializedHttpPrincipal = objectValuePair.getKey();

		Assert.assertEquals(
			httpPrincipal.getLogin(), serializedHttpPrincipal.getLogin());
		Assert.assertNull(serializedHttpPrincipal.getPassword());
		Assert.assertEquals(
			httpPrincipal.getUrl(), serializedHttpPrincipal.getUrl());

		MethodHandler serializedMethodHandler = objectValuePair.getValue();

		Assert.assertArrayEquals(
			methodHandler.getArguments(),
			serializedMethodHandler.getArguments());
		Assert.assertEquals(
			methodHandler.getMethodKey(),
			serializedMethodHandler.getMethodKey());
	}

}