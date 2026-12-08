/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.sharepoint.rest.repository.internal.document.library.repository.external;

import com.liferay.document.library.repository.authorization.oauth2.Token;
import com.liferay.document.library.repository.authorization.oauth2.TokenStore;
import com.liferay.document.library.repository.external.ExtRepositoryFileVersion;
import com.liferay.document.library.repository.external.ExtRepositoryFileVersionDescriptor;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.auth.PrincipalThreadLocal;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;
import com.liferay.sharepoint.rest.repository.internal.configuration.SharepointRepositoryConfiguration;
import com.liferay.sharepoint.rest.repository.internal.document.library.repository.authorization.oauth2.SharepointRepositoryToken;
import com.liferay.sharepoint.rest.repository.internal.document.library.repository.authorization.oauth2.SharepointRepositoryTokenBroker;
import com.liferay.sharepoint.rest.repository.internal.document.library.repository.authorization.oauth2.util.SharepointRepositoryTokenBrokerFactoryUtil;
import com.liferay.sharepoint.rest.repository.internal.document.library.repository.external.model.SharepointFileEntry;
import com.liferay.sharepoint.rest.repository.internal.document.library.repository.external.model.SharepointFileVersion;

import com.microsoft.aad.msal4j.MsalClientException;
import com.microsoft.aad.msal4j.MsalInteractionRequiredException;

import java.lang.reflect.Constructor;

import java.util.Arrays;
import java.util.Collections;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.concurrent.ExecutionException;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.MockedStatic;
import org.mockito.Mockito;

/**
 * @author Akhash Ramprakash
 */
public class SharepointExtRepositoryTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	public void testGetAccessToken() throws Exception {
		_testGetAccessToken(
			true,
			new ExecutionException(_createMsalInteractionRequiredException()));
		_testGetAccessToken(
			false,
			new ExecutionException(
				new MsalClientException(
					RandomTestUtil.randomString(),
					RandomTestUtil.randomString())));
		_testGetAccessToken(true, new NoSuchElementException());
		_testGetAccessToken(true, null);
	}

	@Test
	public void testGetExtRepositoryFileVersion() throws Exception {
		SharepointExtRepository sharepointExtRepository = Mockito.spy(
			new SharepointExtRepository(
				Collections.emptyMap(),
				Mockito.mock(SharepointRepositoryConfiguration.class),
				Mockito.mock(TokenStore.class)));

		String extRepositoryModelKey = "/" + RandomTestUtil.randomString();
		String version = RandomTestUtil.randomString();

		SharepointFileEntry sharepointFileEntry = new SharepointFileEntry(
			extRepositoryModelKey, RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), RandomTestUtil.nextDate(),
			RandomTestUtil.nextDate(), RandomTestUtil.randomLong(),
			extRepositoryModelKey + ":" + RandomTestUtil.randomInt(), version,
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			RandomTestUtil.randomLong(), null);

		ExtRepositoryFileVersion latestExtRepositoryFileVersion =
			sharepointFileEntry.asFileVersion();

		ExtRepositoryFileVersionDescriptor extRepositoryFileVersionDescriptor =
			sharepointExtRepository.getExtRepositoryFileVersionDescriptor(
				latestExtRepositoryFileVersion.getExtRepositoryModelKey());

		Assert.assertSame(
			latestExtRepositoryFileVersion,
			sharepointExtRepository.getExtRepositoryFileVersion(
				sharepointFileEntry,
				extRepositoryFileVersionDescriptor.getVersion()));

		Assert.assertSame(
			latestExtRepositoryFileVersion,
			sharepointExtRepository.getExtRepositoryFileVersion(
				sharepointFileEntry, version));

		Mockito.verify(
			sharepointExtRepository, Mockito.never()
		).getExtRepositoryFileVersions(
			sharepointFileEntry
		);

		String olderVersion = RandomTestUtil.randomString();

		ExtRepositoryFileVersion olderExtRepositoryFileVersion =
			new SharepointFileVersion(
				extRepositoryModelKey + ":" + olderVersion, olderVersion,
				RandomTestUtil.randomString(), RandomTestUtil.nextDate(),
				RandomTestUtil.randomString(), RandomTestUtil.randomString(),
				RandomTestUtil.randomLong(), sharepointFileEntry);

		Mockito.doReturn(
			Arrays.asList(
				latestExtRepositoryFileVersion, olderExtRepositoryFileVersion)
		).when(
			sharepointExtRepository
		).getExtRepositoryFileVersions(
			sharepointFileEntry
		);

		Assert.assertSame(
			olderExtRepositoryFileVersion,
			sharepointExtRepository.getExtRepositoryFileVersion(
				sharepointFileEntry, olderVersion));
	}

	private MsalInteractionRequiredException
			_createMsalInteractionRequiredException()
		throws Exception {

		Class<?> errorResponseClass = Class.forName(
			"com.microsoft.aad.msal4j.ErrorResponse");

		Constructor<?> errorResponseConstructor =
			errorResponseClass.getDeclaredConstructor();

		errorResponseConstructor.setAccessible(true);

		Constructor<MsalInteractionRequiredException>
			msalInteractionRequiredExceptionConstructor =
				MsalInteractionRequiredException.class.getConstructor(
					errorResponseClass, Map.class);

		return msalInteractionRequiredExceptionConstructor.newInstance(
			errorResponseConstructor.newInstance(), Collections.emptyMap());
	}

	private void _testGetAccessToken(boolean deleted, Throwable throwable)
		throws Exception {

		SharepointRepositoryConfiguration sharepointRepositoryConfiguration =
			Mockito.mock(SharepointRepositoryConfiguration.class);
		SharepointRepositoryTokenBroker sharepointRepositoryTokenBroker =
			Mockito.mock(SharepointRepositoryTokenBroker.class);
		TokenStore tokenStore = Mockito.mock(TokenStore.class);

		String name = RandomTestUtil.randomString();

		Mockito.when(
			sharepointRepositoryConfiguration.name()
		).thenReturn(
			name
		);

		Token token = SharepointRepositoryToken.newInstance(
			RandomTestUtil.randomString());
		long userId = RandomTestUtil.randomLong();

		Mockito.when(
			tokenStore.get(name, userId)
		).thenReturn(
			token
		);

		if (throwable == null) {
			Mockito.when(
				sharepointRepositoryTokenBroker.requestAccessTokenSilently(
					token)
			).thenReturn(
				null
			);
		}
		else {
			Mockito.when(
				sharepointRepositoryTokenBroker.requestAccessTokenSilently(
					token)
			).thenThrow(
				throwable
			);
		}

		String originalName = PrincipalThreadLocal.getName();

		PrincipalThreadLocal.setName(userId);

		try (MockedStatic<SharepointRepositoryTokenBrokerFactoryUtil>
				sharepointRepositoryTokenBrokerFactoryUtilMockedStatic =
					Mockito.mockStatic(
						SharepointRepositoryTokenBrokerFactoryUtil.class)) {

			sharepointRepositoryTokenBrokerFactoryUtilMockedStatic.when(
				() -> SharepointRepositoryTokenBrokerFactoryUtil.create(
					Mockito.anyMap(),
					Mockito.eq(sharepointRepositoryConfiguration))
			).thenReturn(
				sharepointRepositoryTokenBroker
			);

			try {
				ReflectionTestUtil.invoke(
					new SharepointExtRepository(
						Collections.emptyMap(),
						sharepointRepositoryConfiguration, tokenStore),
					"_getAccessToken", new Class<?>[0]);

				Assert.fail();
			}
			catch (Exception exception) {
				Assert.assertEquals(
					deleted, exception instanceof PrincipalException);
				Assert.assertSame(throwable, exception.getCause());
			}
		}
		finally {
			PrincipalThreadLocal.setName(originalName);
		}

		if (deleted) {
			Mockito.verify(
				tokenStore
			).delete(
				name, userId
			);
		}
		else {
			Mockito.verify(
				tokenStore, Mockito.never()
			).delete(
				Mockito.anyString(), Mockito.anyLong()
			);
		}
	}

}