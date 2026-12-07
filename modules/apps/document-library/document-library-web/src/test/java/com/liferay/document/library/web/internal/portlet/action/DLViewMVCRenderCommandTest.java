/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.document.library.web.internal.portlet.action;

import com.liferay.document.library.kernel.model.DLFolder;
import com.liferay.document.library.kernel.service.DLFolderLocalService;
import com.liferay.document.library.repository.authorization.capability.AuthorizationCapability;
import com.liferay.portal.kernel.repository.Repository;
import com.liferay.portal.kernel.repository.RepositoryProviderUtil;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.portlet.MockRenderRequest;
import com.liferay.portal.kernel.test.portlet.MockRenderResponse;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import jakarta.portlet.RenderRequest;
import jakarta.portlet.RenderResponse;

import jakarta.servlet.http.HttpServletRequest;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.MockedStatic;
import org.mockito.Mockito;

import org.springframework.mock.web.MockHttpServletRequest;

/**
 * @author Akhash Ramprakash
 */
public class DLViewMVCRenderCommandTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() throws Exception {
		Mockito.when(
			_dlFolder.getRepositoryId()
		).thenReturn(
			_REPOSITORY_ID
		);

		Mockito.when(
			_dlFolder.isMountPoint()
		).thenReturn(
			true
		);

		Mockito.when(
			_dlFolderLocalService.fetchDLFolder(_FOLDER_ID)
		).thenReturn(
			_dlFolder
		);

		Mockito.when(
			_portal.getHttpServletRequest(_renderRequest)
		).thenReturn(
			_httpServletRequest
		);

		Mockito.when(
			_repository.getCapability(AuthorizationCapability.class)
		).thenReturn(
			_authorizationCapability
		);

		Mockito.when(
			_repository.isCapabilityProvided(AuthorizationCapability.class)
		).thenReturn(
			true
		);

		ThemeDisplay themeDisplay = new ThemeDisplay();

		themeDisplay.setSignedIn(true);

		_renderRequest.setAttribute(WebKeys.THEME_DISPLAY, themeDisplay);

		ReflectionTestUtil.setFieldValue(
			_dlViewMVCRenderCommand, "_dlFolderLocalService",
			_dlFolderLocalService);
		ReflectionTestUtil.setFieldValue(
			_dlViewMVCRenderCommand, "_portal", _portal);
	}

	@Test
	public void testPingFolderRepositoryWhenRootFolderIsAuthorizedAgain()
		throws Exception {

		Mockito.when(
			_authorizationCapability.hasCustomRedirectFlow(
				_renderRequest, _renderResponse)
		).thenReturn(
			true, false, true
		);

		try (MockedStatic<ActionUtil> actionUtilMockedStatic =
				Mockito.mockStatic(ActionUtil.class);
			MockedStatic<RepositoryProviderUtil>
				repositoryProviderUtilMockedStatic = Mockito.mockStatic(
					RepositoryProviderUtil.class)) {

			actionUtilMockedStatic.when(
				() -> ActionUtil.getRootFolderId(_httpServletRequest)
			).thenReturn(
				_FOLDER_ID
			);

			repositoryProviderUtilMockedStatic.when(
				() -> RepositoryProviderUtil.getRepository(_REPOSITORY_ID)
			).thenReturn(
				_repository
			);

			Assert.assertTrue(
				ReflectionTestUtil.invoke(
					_dlViewMVCRenderCommand, "_pingFolderRepository",
					new Class<?>[] {RenderRequest.class, RenderResponse.class},
					_renderRequest, _renderResponse));

			Assert.assertFalse(
				ReflectionTestUtil.invoke(
					_dlViewMVCRenderCommand, "_pingFolderRepository",
					new Class<?>[] {RenderRequest.class, RenderResponse.class},
					_renderRequest, _renderResponse));

			Assert.assertTrue(
				ReflectionTestUtil.invoke(
					_dlViewMVCRenderCommand, "_pingFolderRepository",
					new Class<?>[] {RenderRequest.class, RenderResponse.class},
					_renderRequest, _renderResponse));
		}

		Mockito.verify(
			_authorizationCapability, Mockito.times(2)
		).authorize(
			_renderRequest, _renderResponse
		);
	}

	private static final long _FOLDER_ID = RandomTestUtil.randomLong();

	private static final long _REPOSITORY_ID = RandomTestUtil.randomLong();

	private final AuthorizationCapability _authorizationCapability =
		Mockito.mock(AuthorizationCapability.class);
	private final DLFolder _dlFolder = Mockito.mock(DLFolder.class);
	private final DLFolderLocalService _dlFolderLocalService = Mockito.mock(
		DLFolderLocalService.class);
	private final DLViewMVCRenderCommand _dlViewMVCRenderCommand =
		new DLViewMVCRenderCommand();
	private final HttpServletRequest _httpServletRequest =
		new MockHttpServletRequest();
	private final Portal _portal = Mockito.mock(Portal.class);
	private final MockRenderRequest _renderRequest = new MockRenderRequest();
	private final RenderResponse _renderResponse = new MockRenderResponse();
	private final Repository _repository = Mockito.mock(Repository.class);

}