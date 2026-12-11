/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.commerce.product.service.test;

import com.liferay.account.constants.AccountConstants;
import com.liferay.account.model.AccountEntry;
import com.liferay.account.service.AccountEntryLocalService;
import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.commerce.constants.CommerceAccountActionKeys;
import com.liferay.commerce.currency.model.CommerceCurrency;
import com.liferay.commerce.currency.test.util.CommerceCurrencyTestUtil;
import com.liferay.commerce.price.list.constants.CommercePriceListConstants;
import com.liferay.commerce.price.list.model.CommercePriceList;
import com.liferay.commerce.product.constants.CommerceChannelAccountEntryRelConstants;
import com.liferay.commerce.product.model.CommerceCatalog;
import com.liferay.commerce.product.model.CommerceChannel;
import com.liferay.commerce.product.model.CommerceChannelAccountEntryRel;
import com.liferay.commerce.product.service.CommerceCatalogLocalService;
import com.liferay.commerce.product.service.CommerceChannelAccountEntryRelLocalService;
import com.liferay.commerce.product.service.CommerceChannelAccountEntryRelService;
import com.liferay.commerce.test.util.CommerceTestUtil;
import com.liferay.commerce.test.util.price.list.CommercePriceListTestUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import java.util.List;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Andrea Sbarra
 */
@RunWith(Arquillian.class)
public class CommerceChannelAccountEntryRelServiceTest {

	@ClassRule
	@Rule
	public static final LiferayIntegrationTestRule liferayIntegrationTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		_accountEntry = _accountEntryLocalService.addAccountEntry(
			null, TestPropsValues.getUserId(),
			AccountConstants.PARENT_ACCOUNT_ENTRY_ID_DEFAULT,
			RandomTestUtil.randomString(), null, null,
			RandomTestUtil.randomString() + "@liferay.com", null, null,
			AccountConstants.ACCOUNT_ENTRY_TYPE_BUSINESS,
			WorkflowConstants.STATUS_APPROVED,
			ServiceContextTestUtil.getServiceContext());

		CommerceCurrency commerceCurrency =
			CommerceCurrencyTestUtil.addCommerceCurrency(
				TestPropsValues.getCompanyId());

		_commerceChannel = CommerceTestUtil.addCommerceChannel(
			commerceCurrency.getCode());

		List<CommerceCatalog> commerceCatalogs =
			_commerceCatalogLocalService.getCommerceCatalogs(
				TestPropsValues.getCompanyId(), true);

		CommerceCatalog commerceCatalog = commerceCatalogs.get(0);

		_commercePriceList = CommercePriceListTestUtil.addCommercePriceList(
			commerceCatalog.getGroupId(), false,
			CommercePriceListConstants.TYPE_PRICE_LIST,
			RandomTestUtil.randomDouble());

		_role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);

		_addResourcePermission(
			AccountEntry.class.getName(),
			CommerceAccountActionKeys.MANAGE_CHANNEL_DEFAULTS);

		_user = UserTestUtil.addUser();

		_userLocalService.addRoleUser(_role.getRoleId(), _user);
	}

	@Test
	public void testAddCommerceChannelAccountEntryRel() throws Exception {
		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user)) {

			CommerceChannelAccountEntryRel commerceChannelAccountEntryRel =
				_addCommerceChannelAccountEntryRel(false);

			Assert.assertFalse(
				commerceChannelAccountEntryRel.isOverrideEligibility());

			_commerceChannelAccountEntryRelLocalService.
				deleteCommerceChannelAccountEntryRel(
					commerceChannelAccountEntryRel);
		}

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user)) {

			_addCommerceChannelAccountEntryRel(true);

			Assert.fail();
		}
		catch (PrincipalException.MustHavePermission principalException) {
			_assertMessage(principalException.getMessage());
		}

		Assert.assertNull(
			_commerceChannelAccountEntryRelLocalService.
				fetchCommerceChannelAccountEntryRel(
					_accountEntry.getAccountEntryId(),
					_commerceChannel.getCommerceChannelId(),
					CommerceChannelAccountEntryRelConstants.TYPE_PRICE_LIST));

		_addResourcePermission(
			CommercePriceList.class.getName(), ActionKeys.UPDATE);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user)) {

			CommerceChannelAccountEntryRel commerceChannelAccountEntryRel =
				_addCommerceChannelAccountEntryRel(true);

			Assert.assertTrue(
				commerceChannelAccountEntryRel.isOverrideEligibility());
		}
	}

	@Test
	public void testUpdateCommerceChannelAccountEntryRel() throws Exception {
		CommerceChannelAccountEntryRel commerceChannelAccountEntryRel =
			_commerceChannelAccountEntryRelLocalService.
				addCommerceChannelAccountEntryRel(
					TestPropsValues.getUserId(),
					_accountEntry.getAccountEntryId(),
					CommercePriceList.class.getName(),
					_commercePriceList.getCommercePriceListId(),
					_commerceChannel.getCommerceChannelId(), false,
					RandomTestUtil.randomDouble(),
					CommerceChannelAccountEntryRelConstants.TYPE_PRICE_LIST);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user)) {

			double priority = RandomTestUtil.randomDouble();

			commerceChannelAccountEntryRel =
				_updateCommerceChannelAccountEntryRel(
					commerceChannelAccountEntryRel, false, priority);

			Assert.assertEquals(
				priority, commerceChannelAccountEntryRel.getPriority(), 0.0001);
		}

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user)) {

			_updateCommerceChannelAccountEntryRel(
				commerceChannelAccountEntryRel, true,
				RandomTestUtil.randomDouble());

			Assert.fail();
		}
		catch (PrincipalException.MustHavePermission principalException) {
			_assertMessage(principalException.getMessage());
		}

		commerceChannelAccountEntryRel =
			_commerceChannelAccountEntryRelLocalService.
				getCommerceChannelAccountEntryRel(
					commerceChannelAccountEntryRel.
						getCommerceChannelAccountEntryRelId());

		Assert.assertFalse(
			commerceChannelAccountEntryRel.isOverrideEligibility());

		_addResourcePermission(
			CommercePriceList.class.getName(), ActionKeys.UPDATE);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user)) {

			commerceChannelAccountEntryRel =
				_updateCommerceChannelAccountEntryRel(
					commerceChannelAccountEntryRel, true,
					RandomTestUtil.randomDouble());

			Assert.assertTrue(
				commerceChannelAccountEntryRel.isOverrideEligibility());
		}
	}

	private CommerceChannelAccountEntryRel _addCommerceChannelAccountEntryRel(
			boolean overrideEligibility)
		throws Exception {

		return _commerceChannelAccountEntryRelService.
			addCommerceChannelAccountEntryRel(
				_accountEntry.getAccountEntryId(),
				CommercePriceList.class.getName(),
				_commercePriceList.getCommercePriceListId(),
				_commerceChannel.getCommerceChannelId(), overrideEligibility,
				RandomTestUtil.randomDouble(),
				CommerceChannelAccountEntryRelConstants.TYPE_PRICE_LIST);
	}

	private void _addResourcePermission(String name, String actionId)
		throws Exception {

		_resourcePermissionLocalService.addResourcePermission(
			TestPropsValues.getCompanyId(), name,
			ResourceConstants.SCOPE_COMPANY,
			String.valueOf(TestPropsValues.getCompanyId()), _role.getRoleId(),
			actionId);
	}

	private void _assertMessage(String message) throws Exception {
		Assert.assertTrue(
			message.contains(
				StringBundler.concat(
					"User ", _user.getUserId(), " must have ",
					ActionKeys.UPDATE, " permission for ",
					CommercePriceList.class.getName())));
	}

	private CommerceChannelAccountEntryRel
			_updateCommerceChannelAccountEntryRel(
				CommerceChannelAccountEntryRel commerceChannelAccountEntryRel,
				boolean overrideEligibility, double priority)
		throws Exception {

		return _commerceChannelAccountEntryRelService.
			updateCommerceChannelAccountEntryRel(
				commerceChannelAccountEntryRel.
					getCommerceChannelAccountEntryRelId(),
				_commerceChannel.getCommerceChannelId(),
				_commercePriceList.getCommercePriceListId(),
				overrideEligibility, priority);
	}

	private AccountEntry _accountEntry;

	@Inject
	private AccountEntryLocalService _accountEntryLocalService;

	@Inject
	private CommerceCatalogLocalService _commerceCatalogLocalService;

	private CommerceChannel _commerceChannel;

	@Inject
	private CommerceChannelAccountEntryRelLocalService
		_commerceChannelAccountEntryRelLocalService;

	@Inject
	private CommerceChannelAccountEntryRelService
		_commerceChannelAccountEntryRelService;

	private CommercePriceList _commercePriceList;

	@Inject
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	private Role _role;
	private User _user;

	@Inject
	private UserLocalService _userLocalService;

}