/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osb.faro.web.internal.controller.contacts;

import com.liferay.osb.faro.engine.client.ContactsEngineClient;
import com.liferay.osb.faro.engine.client.model.AccountLifecycle;
import com.liferay.osb.faro.engine.client.model.AccountLifecycleMetricDefinition;
import com.liferay.osb.faro.engine.client.model.Results;
import com.liferay.osb.faro.model.FaroProject;
import com.liferay.osb.faro.service.FaroProjectLocalService;
import com.liferay.osb.faro.web.internal.model.display.FaroFDSResultsDisplay;
import com.liferay.osb.faro.web.internal.param.FaroParam;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.test.util.RandomTestUtil;

import java.util.Collections;
import java.util.List;

import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import org.mockito.MockedStatic;
import org.mockito.Mockito;

import org.springframework.test.util.ReflectionTestUtils;

/**
 * @author Caio Pinheiro
 */
public class AccountLifecycleFaroControllerTest {

	@Before
	public void setUp() throws Exception {
		Mockito.when(
			_faroProjectLocalService.getFaroProjectByGroupId(Mockito.anyLong())
		).thenReturn(
			_faroProject
		);

		ReflectionTestUtils.setField(
			_accountLifecycleFaroController, "contactsEngineClient",
			_contactsEngineClient);
		ReflectionTestUtils.setField(
			_accountLifecycleFaroController, "faroProjectLocalService",
			_faroProjectLocalService);
	}

	@Test
	public void testDeleteAccountLifecycle() throws Exception {
		long groupId = RandomTestUtil.randomLong();
		String id = RandomTestUtil.randomString();

		_accountLifecycleFaroController.deleteAccountLifecycle(groupId, id);

		Mockito.verify(
			_contactsEngineClient
		).deleteAccountLifecycle(
			_faroProject, id
		);

		Mockito.verify(
			_faroProjectLocalService
		).getFaroProjectByGroupId(
			groupId
		);
	}

	@Test
	public void testGetAccountLifecyclesFaroFDSResultsDisplay()
		throws Exception {

		long channelId = RandomTestUtil.randomLong();
		Boolean defaultAccountLifecycle = RandomTestUtil.randomBoolean();
		int page = RandomTestUtil.randomInt();
		int pageSize = RandomTestUtil.randomInt();
		String search = RandomTestUtil.randomString();
		String sortString = RandomTestUtil.randomString();
		int total = RandomTestUtil.randomInt();

		Mockito.when(
			_contactsEngineClient.getAccountLifecycles(
				_faroProject, channelId, defaultAccountLifecycle, null, search,
				page, pageSize, sortString)
		).thenReturn(
			new Results<>(Collections.emptyList(), total)
		);

		long groupId = RandomTestUtil.randomLong();

		FaroFDSResultsDisplay<AccountLifecycle> faroFDSResultsDisplay =
			_accountLifecycleFaroController.
				getAccountLifecyclesFaroFDSResultsDisplay(
					groupId, channelId, defaultAccountLifecycle, page, pageSize,
					search, sortString);

		Assert.assertEquals(total, faroFDSResultsDisplay.getTotalCount());

		Mockito.verify(
			_faroProjectLocalService
		).getFaroProjectByGroupId(
			groupId
		);
	}

	@Test
	public void testPatchAccountLifecycle() throws Exception {
		try (MockedStatic<PermissionThreadLocal>
				permissionThreadLocalMockedStatic = Mockito.mockStatic(
					PermissionThreadLocal.class)) {

			long userId = RandomTestUtil.randomLong();

			Mockito.when(
				_permissionChecker.getUserId()
			).thenReturn(
				userId
			);

			permissionThreadLocalMockedStatic.when(
				PermissionThreadLocal::getPermissionChecker
			).thenReturn(
				_permissionChecker
			);

			AccountLifecycle accountLifecycle = new AccountLifecycle();
			List<AccountLifecycleMetricDefinition>
				accountLifecycleMetricDefinitions = Collections.singletonList(
					new AccountLifecycleMetricDefinition());
			Boolean defaultAccountLifecycle = RandomTestUtil.randomBoolean();
			String id = RandomTestUtil.randomString();

			Mockito.when(
				_contactsEngineClient.patchAccountLifecycle(
					_faroProject, id, accountLifecycleMetricDefinitions,
					defaultAccountLifecycle, userId)
			).thenReturn(
				accountLifecycle
			);

			Assert.assertSame(
				accountLifecycle,
				_accountLifecycleFaroController.patchAccountLifecycle(
					RandomTestUtil.randomLong(), id,
					new FaroParam<>(accountLifecycleMetricDefinitions),
					defaultAccountLifecycle));
		}
	}

	@Test
	public void testUpdateAccountLifecycleStageRule() throws Exception {
		AccountLifecycle accountLifecycle = new AccountLifecycle();
		String filterMetadata = RandomTestUtil.randomString();
		String filterString = RandomTestUtil.randomString();
		String id = RandomTestUtil.randomString();
		String name = RandomTestUtil.randomString();
		String stageId = RandomTestUtil.randomString();

		Mockito.when(
			_contactsEngineClient.updateAccountLifecycleStageRule(
				_faroProject, filterMetadata, filterString, id, name, stageId)
		).thenReturn(
			accountLifecycle
		);

		Assert.assertSame(
			accountLifecycle,
			_accountLifecycleFaroController.updateAccountLifecycleStageRule(
				RandomTestUtil.randomLong(), id, stageId, filterString,
				filterMetadata, name));
	}

	private final AccountLifecycleFaroController
		_accountLifecycleFaroController = new AccountLifecycleFaroController();
	private final ContactsEngineClient _contactsEngineClient = Mockito.mock(
		ContactsEngineClient.class);
	private final FaroProject _faroProject = Mockito.mock(FaroProject.class);
	private final FaroProjectLocalService _faroProjectLocalService =
		Mockito.mock(FaroProjectLocalService.class);
	private final PermissionChecker _permissionChecker = Mockito.mock(
		PermissionChecker.class);

}