/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.push.notifications.service.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.CompanyTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.push.notifications.model.PushNotificationsDevice;
import com.liferay.push.notifications.service.PushNotificationsDeviceLocalService;
import com.liferay.push.notifications.service.PushNotificationsDeviceService;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Shuyang Zhou
 */
@RunWith(Arquillian.class)
public class PushNotificationsDeviceServiceTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Test
	@TestInfo("LPD-124680")
	public void testDeletePushNotificationsDevice() throws Exception {
		_company = CompanyTestUtil.addCompany();

		PushNotificationsDevice pushNotificationsDevice =
			_pushNotificationsDeviceLocalService.addPushNotificationsDevice(
				TestPropsValues.getUserId(), RandomTestUtil.randomString(),
				RandomTestUtil.randomString());

		long pushNotificationsDeviceId =
			pushNotificationsDevice.getPushNotificationsDeviceId();

		User user = UserTestUtil.addCompanyAdminUser(_company);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user)) {

			_pushNotificationsDeviceService.deletePushNotificationsDevice(
				pushNotificationsDeviceId);

			Assert.fail();
		}
		catch (PrincipalException.MustHavePermission principalException) {
			Assert.assertEquals(user.getUserId(), principalException.userId);
		}

		Assert.assertEquals(
			pushNotificationsDevice,
			_pushNotificationsDeviceService.deletePushNotificationsDevice(
				pushNotificationsDeviceId));
		Assert.assertNull(
			_pushNotificationsDeviceLocalService.fetchPushNotificationsDevice(
				pushNotificationsDeviceId));
	}

	@DeleteAfterTestRun
	private Company _company;

	@Inject
	private PushNotificationsDeviceLocalService
		_pushNotificationsDeviceLocalService;

	@Inject
	private PushNotificationsDeviceService _pushNotificationsDeviceService;

}