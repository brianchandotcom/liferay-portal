/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.commerce.order.web.internal.portlet.action.test;

import com.liferay.account.constants.AccountConstants;
import com.liferay.account.model.AccountEntry;
import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.commerce.account.test.util.CommerceAccountTestUtil;
import com.liferay.commerce.currency.model.CommerceCurrency;
import com.liferay.commerce.currency.test.util.CommerceCurrencyTestUtil;
import com.liferay.commerce.model.CommerceOrder;
import com.liferay.commerce.notification.model.CommerceNotificationQueueEntry;
import com.liferay.commerce.notification.service.CommerceNotificationQueueEntryLocalService;
import com.liferay.commerce.product.constants.CommerceChannelConstants;
import com.liferay.commerce.product.service.CommerceChannelLocalServiceUtil;
import com.liferay.commerce.test.util.CommerceTestUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCRenderCommand;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.servlet.SessionErrors;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletRenderRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletRenderResponse;
import com.liferay.portal.kernel.test.portlet.MockPortletSession;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.Sync;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.springframework.mock.web.MockHttpServletRequest;

/**
 * @author Tancredi Covioli
 */
@RunWith(Arquillian.class)
@Sync
public class ViewCommerceNotificationQueueEntryMVCRenderCommandTest {

	@ClassRule
	@Rule
	public static AggregateTestRule aggregateTestRule = new AggregateTestRule(
		new LiferayIntegrationTestRule(),
		PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();

		_serviceContext = ServiceContextTestUtil.getServiceContext(
			_group.getGroupId());

		_user = UserTestUtil.addUser();

		_accountEntry = CommerceAccountTestUtil.addBusinessAccountEntry(
			_user.getUserId(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString() + "@liferay.com",
			RandomTestUtil.randomString(), new long[] {_user.getUserId()}, null,
			_serviceContext);

		_commerceCurrency = CommerceCurrencyTestUtil.addCommerceCurrency(
			_group.getCompanyId());

		CommerceChannelLocalServiceUtil.addCommerceChannel(
			null, AccountConstants.ACCOUNT_ENTRY_ID_DEFAULT,
			_group.getGroupId(), RandomTestUtil.randomString(),
			CommerceChannelConstants.CHANNEL_TYPE_SITE, null,
			_commerceCurrency.getCode(), _serviceContext);
	}

	@Test
	@TestInfo("LPD-120792")
	public void testRender() throws Exception {
		CommerceOrder commerceOrder = _addCommerceOrder();

		CommerceNotificationQueueEntry commerceNotificationQueueEntry1 =
			_addCommerceNotificationQueueEntry(
				commerceOrder.getGroupId(), CommerceOrder.class.getName(),
				commerceOrder.getCommerceOrderId());

		Assert.assertEquals(
			"/email/detail.jsp",
			_mvcRenderCommand.render(
				_getMockLiferayPortletRenderRequest(
					commerceNotificationQueueEntry1.
						getCommerceNotificationQueueEntryId(),
					commerceOrder.getCommerceOrderId()),
				new MockLiferayPortletRenderResponse()));

		_assertRenderError(
			commerceNotificationQueueEntry1.
				getCommerceNotificationQueueEntryId(),
			0);

		CommerceNotificationQueueEntry commerceNotificationQueueEntry2 =
			_addCommerceNotificationQueueEntry(
				commerceOrder.getGroupId(), RandomTestUtil.randomString(),
				commerceOrder.getCommerceOrderId());

		_assertRenderError(
			commerceNotificationQueueEntry2.
				getCommerceNotificationQueueEntryId(),
			commerceOrder.getCommerceOrderId());

		commerceNotificationQueueEntry2 = _addCommerceNotificationQueueEntry(
			_group.getGroupId(), CommerceOrder.class.getName(),
			commerceOrder.getCommerceOrderId());

		_assertRenderError(
			commerceNotificationQueueEntry2.
				getCommerceNotificationQueueEntryId(),
			commerceOrder.getCommerceOrderId());

		_assertRenderError(
			RandomTestUtil.randomLong(), commerceOrder.getCommerceOrderId());

		commerceOrder = _addCommerceOrder();

		_assertRenderError(
			commerceNotificationQueueEntry1.
				getCommerceNotificationQueueEntryId(),
			commerceOrder.getCommerceOrderId());
	}

	private CommerceNotificationQueueEntry _addCommerceNotificationQueueEntry(
			long groupId, String className, long classPK)
		throws Exception {

		return _commerceNotificationQueueEntryLocalService.
			addCommerceNotificationQueueEntry(
				TestPropsValues.getUserId(), groupId, className, classPK, 0,
				RandomTestUtil.randomString() + "@liferay.com",
				RandomTestUtil.randomString(),
				RandomTestUtil.randomString() + "@liferay.com",
				RandomTestUtil.randomString(), null, null,
				RandomTestUtil.randomString(), RandomTestUtil.randomString(),
				0);
	}

	private CommerceOrder _addCommerceOrder() throws Exception {
		return CommerceTestUtil.addB2BCommerceOrder(
			_group.getGroupId(), _user.getUserId(),
			_accountEntry.getAccountEntryId(),
			_commerceCurrency.getCommerceCurrencyId());
	}

	private void _assertRenderError(
			long commerceNotificationQueueEntryId, long commerceOrderId)
		throws Exception {

		MockLiferayPortletRenderRequest mockLiferayPortletRenderRequest =
			_getMockLiferayPortletRenderRequest(
				commerceNotificationQueueEntryId, commerceOrderId);

		Assert.assertEquals(
			"/error.jsp",
			_mvcRenderCommand.render(
				mockLiferayPortletRenderRequest,
				new MockLiferayPortletRenderResponse()));
		Assert.assertTrue(
			SessionErrors.contains(
				mockLiferayPortletRenderRequest, PrincipalException.class));
	}

	private MockLiferayPortletRenderRequest _getMockLiferayPortletRenderRequest(
			long commerceNotificationQueueEntryId, long commerceOrderId)
		throws Exception {

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		ThemeDisplay themeDisplay = new ThemeDisplay();

		themeDisplay.setCompany(
			_companyLocalService.getCompany(_group.getCompanyId()));
		themeDisplay.setPermissionChecker(
			PermissionCheckerFactoryUtil.create(TestPropsValues.getUser()));
		themeDisplay.setScopeGroupId(_group.getGroupId());
		themeDisplay.setSiteGroupId(_group.getGroupId());
		themeDisplay.setUser(TestPropsValues.getUser());

		mockHttpServletRequest.setAttribute(
			WebKeys.THEME_DISPLAY, themeDisplay);

		mockHttpServletRequest.setParameter(
			"commerceNotificationQueueEntryId",
			String.valueOf(commerceNotificationQueueEntryId));
		mockHttpServletRequest.setParameter(
			"commerceOrderId", String.valueOf(commerceOrderId));

		MockLiferayPortletRenderRequest mockLiferayPortletRenderRequest =
			new MockLiferayPortletRenderRequest(mockHttpServletRequest);

		mockLiferayPortletRenderRequest.setPortletSession(
			new MockPortletSession());

		return mockLiferayPortletRenderRequest;
	}

	private AccountEntry _accountEntry;
	private CommerceCurrency _commerceCurrency;

	@Inject
	private CommerceNotificationQueueEntryLocalService
		_commerceNotificationQueueEntryLocalService;

	@Inject
	private CompanyLocalService _companyLocalService;

	private Group _group;

	@Inject(
		filter = "mvc.command.name=/commerce_order/view_commerce_notification_queue_entry",
		type = MVCRenderCommand.class
	)
	private MVCRenderCommand _mvcRenderCommand;

	private ServiceContext _serviceContext;
	private User _user;

}