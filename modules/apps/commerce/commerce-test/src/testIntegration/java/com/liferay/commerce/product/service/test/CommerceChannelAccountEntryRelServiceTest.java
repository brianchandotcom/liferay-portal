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
import com.liferay.commerce.discount.constants.CommerceDiscountConstants;
import com.liferay.commerce.discount.test.util.CommerceDiscountTestUtil;
import com.liferay.commerce.price.list.constants.CommercePriceListConstants;
import com.liferay.commerce.product.constants.CommerceChannelAccountEntryRelConstants;
import com.liferay.commerce.product.model.CommerceCatalog;
import com.liferay.commerce.product.model.CommerceChannel;
import com.liferay.commerce.product.model.CommerceChannelAccountEntryRel;
import com.liferay.commerce.product.service.CommerceCatalogLocalService;
import com.liferay.commerce.product.service.CommerceChannelAccountEntryRelLocalService;
import com.liferay.commerce.product.service.CommerceChannelAccountEntryRelService;
import com.liferay.commerce.term.constants.CommerceTermEntryConstants;
import com.liferay.commerce.term.model.CommerceTermEntry;
import com.liferay.commerce.term.service.CommerceTermEntryLocalService;
import com.liferay.commerce.test.util.CommerceTestUtil;
import com.liferay.commerce.test.util.price.list.CommercePriceListTestUtil;
import com.liferay.portal.kernel.model.ClassedModel;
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
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import java.util.Collections;
import java.util.List;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.function.ThrowingRunnable;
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

		List<CommerceCatalog> commerceCatalogs =
			_commerceCatalogLocalService.getCommerceCatalogs(
				TestPropsValues.getCompanyId(), true);

		_commerceCatalog = commerceCatalogs.get(0);

		CommerceCurrency commerceCurrency =
			CommerceCurrencyTestUtil.addCommerceCurrency(
				TestPropsValues.getCompanyId());

		_commerceChannel = CommerceTestUtil.addCommerceChannel(
			commerceCurrency.getCode());

		_role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);

		_resourcePermissionLocalService.addResourcePermission(
			TestPropsValues.getCompanyId(), AccountEntry.class.getName(),
			ResourceConstants.SCOPE_COMPANY,
			String.valueOf(TestPropsValues.getCompanyId()), _role.getRoleId(),
			CommerceAccountActionKeys.MANAGE_CHANNEL_DEFAULTS);

		_user = UserTestUtil.addUser();

		_userLocalService.addRoleUser(_role.getRoleId(), _user);
	}

	@Test
	public void testAddCommerceChannelAccountEntryRel() throws Exception {
		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user)) {

			_testAddCommerceChannelAccountEntryRel(
				CommerceChannelAccountEntryRelConstants.TYPE_DELIVERY_TERM);
			_testAddCommerceChannelAccountEntryRel(
				CommerceChannelAccountEntryRelConstants.TYPE_DISCOUNT);
			_testAddCommerceChannelAccountEntryRel(
				CommerceChannelAccountEntryRelConstants.TYPE_PAYMENT_TERM);
			_testAddCommerceChannelAccountEntryRel(
				CommerceChannelAccountEntryRelConstants.TYPE_PRICE_LIST);
			_testAddCommerceChannelAccountEntryRelWithCurrency();
			_testAddCommerceChannelAccountEntryRelWithEligibility();
		}
	}

	@Test
	public void testDeleteCommerceChannelAccountEntryRel() throws Exception {
		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user)) {

			_testDeleteCommerceChannelAccountEntryRel(
				CommerceChannelAccountEntryRelConstants.TYPE_DELIVERY_TERM);
			_testDeleteCommerceChannelAccountEntryRel(
				CommerceChannelAccountEntryRelConstants.TYPE_DISCOUNT);
			_testDeleteCommerceChannelAccountEntryRel(
				CommerceChannelAccountEntryRelConstants.TYPE_PAYMENT_TERM);
			_testDeleteCommerceChannelAccountEntryRel(
				CommerceChannelAccountEntryRelConstants.TYPE_PRICE_LIST);
			_testDeleteCommerceChannelAccountEntryRelWithCurrency();
			_testDeleteCommerceChannelAccountEntryRelWithEligibility();
		}
	}

	@Test
	public void testUpdateCommerceChannelAccountEntryRel() throws Exception {
		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				_user)) {

			_testUpdateCommerceChannelAccountEntryRel(
				CommerceChannelAccountEntryRelConstants.TYPE_DELIVERY_TERM);
			_testUpdateCommerceChannelAccountEntryRel(
				CommerceChannelAccountEntryRelConstants.TYPE_DISCOUNT);
			_testUpdateCommerceChannelAccountEntryRel(
				CommerceChannelAccountEntryRelConstants.TYPE_PAYMENT_TERM);
			_testUpdateCommerceChannelAccountEntryRel(
				CommerceChannelAccountEntryRelConstants.TYPE_PRICE_LIST);
			_testUpdateCommerceChannelAccountEntryRelWithCurrency();
			_testUpdateCommerceChannelAccountEntryRelWithEligibility();
		}
	}

	private ClassedModel _addClassedModel(int type) throws Exception {
		if (type == CommerceChannelAccountEntryRelConstants.TYPE_CURRENCY) {
			return CommerceCurrencyTestUtil.addCommerceCurrency(
				TestPropsValues.getCompanyId());
		}

		if (type ==
				CommerceChannelAccountEntryRelConstants.TYPE_DELIVERY_TERM) {

			return _addCommerceTermEntry(
				CommerceTermEntryConstants.TYPE_DELIVERY_TERMS);
		}

		if (type == CommerceChannelAccountEntryRelConstants.TYPE_DISCOUNT) {
			return CommerceDiscountTestUtil.addFixedCommerceDiscount(
				_commerceCatalog.getGroupId(), RandomTestUtil.randomDouble(),
				CommerceDiscountConstants.TARGET_SUBTOTAL, null);
		}

		if (type == CommerceChannelAccountEntryRelConstants.TYPE_PAYMENT_TERM) {
			return _addCommerceTermEntry(
				CommerceTermEntryConstants.TYPE_PAYMENT_TERMS);
		}

		return CommercePriceListTestUtil.addCommercePriceList(
			_commerceCatalog.getGroupId(), false,
			CommercePriceListConstants.TYPE_PRICE_LIST,
			RandomTestUtil.randomDouble());
	}

	private CommerceChannelAccountEntryRel _addCommerceChannelAccountEntryRel(
			String className, long classPK, int type)
		throws Exception {

		return _commerceChannelAccountEntryRelService.
			addCommerceChannelAccountEntryRel(
				_accountEntry.getAccountEntryId(), className, classPK,
				_commerceChannel.getCommerceChannelId(), false,
				RandomTestUtil.randomDouble(), type);
	}

	private CommerceTermEntry _addCommerceTermEntry(String type)
		throws Exception {

		return _commerceTermEntryLocalService.addCommerceTermEntry(
			RandomTestUtil.randomString(), TestPropsValues.getUserId(), true,
			Collections.singletonMap(
				LocaleUtil.getSiteDefault(), RandomTestUtil.randomString()),
			1, 1, 2022, 12, 0, 0, 0, 0, 0, 0, true,
			Collections.singletonMap(
				LocaleUtil.getSiteDefault(), RandomTestUtil.randomString()),
			RandomTestUtil.randomString(), RandomTestUtil.randomDouble(), type,
			null, ServiceContextTestUtil.getServiceContext());
	}

	private CommerceChannelAccountEntryRel
			_addLocalCommerceChannelAccountEntryRel(int type)
		throws Exception {

		String className = null;
		long classPK = 0;

		if (type != CommerceChannelAccountEntryRelConstants.TYPE_ELIGIBILITY) {
			ClassedModel classedModel = _addClassedModel(type);

			className = classedModel.getModelClassName();
			classPK = (Long)classedModel.getPrimaryKeyObj();
		}

		return _commerceChannelAccountEntryRelLocalService.
			addCommerceChannelAccountEntryRel(
				TestPropsValues.getUserId(), _accountEntry.getAccountEntryId(),
				className, classPK, _commerceChannel.getCommerceChannelId(),
				false, RandomTestUtil.randomDouble(), type);
	}

	private void _assertMustHavePermission(
		String className, long classPK, ThrowingRunnable throwingRunnable) {

		PrincipalException.MustHavePermission mustHavePermission =
			Assert.assertThrows(
				PrincipalException.MustHavePermission.class, throwingRunnable);

		Assert.assertArrayEquals(
			new String[] {ActionKeys.UPDATE}, mustHavePermission.actionId);
		Assert.assertEquals(classPK, mustHavePermission.resourceId);
		Assert.assertEquals(className, mustHavePermission.resourceName);
	}

	private void _deleteCommerceChannelAccountEntryRel(
			CommerceChannelAccountEntryRel commerceChannelAccountEntryRel)
		throws Exception {

		_commerceChannelAccountEntryRelService.
			deleteCommerceChannelAccountEntryRel(
				commerceChannelAccountEntryRel.
					getCommerceChannelAccountEntryRelId());

		Assert.assertNull(
			_commerceChannelAccountEntryRelLocalService.
				fetchCommerceChannelAccountEntryRel(
					commerceChannelAccountEntryRel.
						getCommerceChannelAccountEntryRelId()));
	}

	private void _setResourcePermissions(String name, long primKey)
		throws Exception {

		_resourcePermissionLocalService.setResourcePermissions(
			TestPropsValues.getCompanyId(), name,
			ResourceConstants.SCOPE_INDIVIDUAL, String.valueOf(primKey),
			_role.getRoleId(), new String[] {ActionKeys.UPDATE});
	}

	private void _testAddCommerceChannelAccountEntryRel(int type)
		throws Exception {

		ClassedModel classedModel = _addClassedModel(type);

		String className = classedModel.getModelClassName();
		long classPK = (Long)classedModel.getPrimaryKeyObj();

		_assertMustHavePermission(
			className, classPK,
			() -> _addCommerceChannelAccountEntryRel(className, classPK, type));

		Assert.assertNull(
			_commerceChannelAccountEntryRelLocalService.
				fetchCommerceChannelAccountEntryRel(
					_accountEntry.getAccountEntryId(),
					_commerceChannel.getCommerceChannelId(), type));

		_setResourcePermissions(className, classPK);

		CommerceChannelAccountEntryRel commerceChannelAccountEntryRel =
			_addCommerceChannelAccountEntryRel(className, classPK, type);

		Assert.assertEquals(
			classPK, commerceChannelAccountEntryRel.getClassPK());
	}

	private void _testAddCommerceChannelAccountEntryRelWithCurrency()
		throws Exception {

		ClassedModel classedModel = _addClassedModel(
			CommerceChannelAccountEntryRelConstants.TYPE_CURRENCY);

		long classPK = (Long)classedModel.getPrimaryKeyObj();

		CommerceChannelAccountEntryRel commerceChannelAccountEntryRel =
			_addCommerceChannelAccountEntryRel(
				classedModel.getModelClassName(), classPK,
				CommerceChannelAccountEntryRelConstants.TYPE_CURRENCY);

		Assert.assertEquals(
			classPK, commerceChannelAccountEntryRel.getClassPK());
	}

	private void _testAddCommerceChannelAccountEntryRelWithEligibility()
		throws Exception {

		_assertMustHavePermission(
			CommerceChannel.class.getName(),
			_commerceChannel.getCommerceChannelId(),
			() -> _addCommerceChannelAccountEntryRel(
				null, 0,
				CommerceChannelAccountEntryRelConstants.TYPE_ELIGIBILITY));

		_setResourcePermissions(
			CommerceChannel.class.getName(),
			_commerceChannel.getCommerceChannelId());

		CommerceChannelAccountEntryRel commerceChannelAccountEntryRel =
			_addCommerceChannelAccountEntryRel(
				null, 0,
				CommerceChannelAccountEntryRelConstants.TYPE_ELIGIBILITY);

		Assert.assertEquals(
			_commerceChannel.getCommerceChannelId(),
			commerceChannelAccountEntryRel.getCommerceChannelId());
	}

	private void _testDeleteCommerceChannelAccountEntryRel(int type)
		throws Exception {

		CommerceChannelAccountEntryRel commerceChannelAccountEntryRel =
			_addLocalCommerceChannelAccountEntryRel(type);

		_assertMustHavePermission(
			commerceChannelAccountEntryRel.getClassName(),
			commerceChannelAccountEntryRel.getClassPK(),
			() -> _deleteCommerceChannelAccountEntryRel(
				commerceChannelAccountEntryRel));

		_setResourcePermissions(
			commerceChannelAccountEntryRel.getClassName(),
			commerceChannelAccountEntryRel.getClassPK());

		_deleteCommerceChannelAccountEntryRel(commerceChannelAccountEntryRel);
	}

	private void _testDeleteCommerceChannelAccountEntryRelWithCurrency()
		throws Exception {

		_deleteCommerceChannelAccountEntryRel(
			_addLocalCommerceChannelAccountEntryRel(
				CommerceChannelAccountEntryRelConstants.TYPE_CURRENCY));
	}

	private void _testDeleteCommerceChannelAccountEntryRelWithEligibility()
		throws Exception {

		CommerceChannelAccountEntryRel commerceChannelAccountEntryRel =
			_addLocalCommerceChannelAccountEntryRel(
				CommerceChannelAccountEntryRelConstants.TYPE_ELIGIBILITY);

		_assertMustHavePermission(
			CommerceChannel.class.getName(),
			_commerceChannel.getCommerceChannelId(),
			() -> _deleteCommerceChannelAccountEntryRel(
				commerceChannelAccountEntryRel));

		_setResourcePermissions(
			CommerceChannel.class.getName(),
			_commerceChannel.getCommerceChannelId());

		_deleteCommerceChannelAccountEntryRel(commerceChannelAccountEntryRel);
	}

	private void _testUpdateCommerceChannelAccountEntryRel(int type)
		throws Exception {

		CommerceChannelAccountEntryRel commerceChannelAccountEntryRel =
			_addLocalCommerceChannelAccountEntryRel(type);

		ClassedModel classedModel = _addClassedModel(type);

		long classPK = (Long)classedModel.getPrimaryKeyObj();

		_assertMustHavePermission(
			commerceChannelAccountEntryRel.getClassName(),
			commerceChannelAccountEntryRel.getClassPK(),
			() -> _updateCommerceChannelAccountEntryRel(
				classPK, commerceChannelAccountEntryRel));

		_setResourcePermissions(
			commerceChannelAccountEntryRel.getClassName(),
			commerceChannelAccountEntryRel.getClassPK());

		_assertMustHavePermission(
			commerceChannelAccountEntryRel.getClassName(), classPK,
			() -> _updateCommerceChannelAccountEntryRel(
				classPK, commerceChannelAccountEntryRel));

		_setResourcePermissions(
			commerceChannelAccountEntryRel.getClassName(), classPK);

		CommerceChannelAccountEntryRel updatedCommerceChannelAccountEntryRel =
			_updateCommerceChannelAccountEntryRel(
				classPK, commerceChannelAccountEntryRel);

		Assert.assertEquals(
			classPK, updatedCommerceChannelAccountEntryRel.getClassPK());
		Assert.assertTrue(
			updatedCommerceChannelAccountEntryRel.isOverrideEligibility());
	}

	private void _testUpdateCommerceChannelAccountEntryRelWithCurrency()
		throws Exception {

		CommerceChannelAccountEntryRel commerceChannelAccountEntryRel =
			_addLocalCommerceChannelAccountEntryRel(
				CommerceChannelAccountEntryRelConstants.TYPE_CURRENCY);

		ClassedModel classedModel = _addClassedModel(
			CommerceChannelAccountEntryRelConstants.TYPE_CURRENCY);

		long classPK = (Long)classedModel.getPrimaryKeyObj();

		commerceChannelAccountEntryRel = _updateCommerceChannelAccountEntryRel(
			classPK, commerceChannelAccountEntryRel);

		Assert.assertEquals(
			classPK, commerceChannelAccountEntryRel.getClassPK());
	}

	private void _testUpdateCommerceChannelAccountEntryRelWithEligibility()
		throws Exception {

		CommerceChannelAccountEntryRel commerceChannelAccountEntryRel =
			_addLocalCommerceChannelAccountEntryRel(
				CommerceChannelAccountEntryRelConstants.TYPE_ELIGIBILITY);

		_assertMustHavePermission(
			CommerceChannel.class.getName(),
			_commerceChannel.getCommerceChannelId(),
			() -> _updateCommerceChannelAccountEntryRel(
				0, commerceChannelAccountEntryRel));

		_setResourcePermissions(
			CommerceChannel.class.getName(),
			_commerceChannel.getCommerceChannelId());

		CommerceChannelAccountEntryRel updatedCommerceChannelAccountEntryRel =
			_updateCommerceChannelAccountEntryRel(
				0, commerceChannelAccountEntryRel);

		Assert.assertTrue(
			updatedCommerceChannelAccountEntryRel.isOverrideEligibility());
	}

	private CommerceChannelAccountEntryRel
			_updateCommerceChannelAccountEntryRel(
				long classPK,
				CommerceChannelAccountEntryRel commerceChannelAccountEntryRel)
		throws Exception {

		return _commerceChannelAccountEntryRelService.
			updateCommerceChannelAccountEntryRel(
				commerceChannelAccountEntryRel.
					getCommerceChannelAccountEntryRelId(),
				_commerceChannel.getCommerceChannelId(), classPK, true,
				RandomTestUtil.randomDouble());
	}

	private AccountEntry _accountEntry;

	@Inject
	private AccountEntryLocalService _accountEntryLocalService;

	private CommerceCatalog _commerceCatalog;

	@Inject
	private CommerceCatalogLocalService _commerceCatalogLocalService;

	private CommerceChannel _commerceChannel;

	@Inject
	private CommerceChannelAccountEntryRelLocalService
		_commerceChannelAccountEntryRelLocalService;

	@Inject
	private CommerceChannelAccountEntryRelService
		_commerceChannelAccountEntryRelService;

	@Inject
	private CommerceTermEntryLocalService _commerceTermEntryLocalService;

	@Inject
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	private Role _role;
	private User _user;

	@Inject
	private UserLocalService _userLocalService;

}