/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.account.admin.web.internal.portlet.action.test;

import com.liferay.account.exception.RequiredAccountEntryException;
import com.liferay.account.model.AccountEntry;
import com.liferay.account.service.AccountEntryLocalService;
import com.liferay.account.service.test.util.AccountEntryTestUtil;
import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.portal.kernel.exception.ModelListenerException;
import com.liferay.portal.kernel.model.BaseModelListener;
import com.liferay.portal.kernel.model.ModelListener;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCActionCommand;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionResponse;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import jakarta.portlet.PortletException;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.osgi.framework.Bundle;
import org.osgi.framework.BundleContext;
import org.osgi.framework.FrameworkUtil;
import org.osgi.framework.ServiceRegistration;

/**
 * @author Shuyang Zhou
 */
@RunWith(Arquillian.class)
public class DeleteAccountEntryMVCActionCommandTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Test
	public void testProcessAction() throws Exception {
		AccountEntry accountEntry = AccountEntryTestUtil.addAccountEntry();

		_testProcessActionWithModelListenerException(
			accountEntry, ModelListenerException.class,
			new ModelListenerException());
		_testProcessActionWithModelListenerException(
			accountEntry, RequiredAccountEntryException.class,
			new ModelListenerException(new RequiredAccountEntryException()));

		_processAction(accountEntry);

		Assert.assertNull(
			_accountEntryLocalService.fetchAccountEntry(
				accountEntry.getAccountEntryId()));
	}

	private void _processAction(AccountEntry accountEntry) throws Exception {
		MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
			new MockLiferayPortletActionRequest();

		mockLiferayPortletActionRequest.setParameter(
			"accountEntryIds",
			String.valueOf(accountEntry.getAccountEntryId()));

		_mvcActionCommand.processAction(
			mockLiferayPortletActionRequest,
			new MockLiferayPortletActionResponse());
	}

	private void _testProcessActionWithModelListenerException(
			AccountEntry accountEntry, Class<?> expectedClass,
			ModelListenerException modelListenerException)
		throws Exception {

		Bundle bundle = FrameworkUtil.getBundle(
			DeleteAccountEntryMVCActionCommandTest.class);

		BundleContext bundleContext = bundle.getBundleContext();

		ServiceRegistration<?> serviceRegistration =
			bundleContext.registerService(
				ModelListener.class,
				new BaseModelListener<AccountEntry>() {

					@Override
					public void onBeforeRemove(AccountEntry accountEntry)
						throws ModelListenerException {

						throw modelListenerException;
					}

				},
				null);

		try {
			_processAction(accountEntry);

			Assert.fail();
		}
		catch (PortletException portletException) {
			Throwable throwable = portletException.getCause();

			Assert.assertEquals(expectedClass, throwable.getClass());
		}
		finally {
			serviceRegistration.unregister();
		}

		Assert.assertNotNull(
			_accountEntryLocalService.fetchAccountEntry(
				accountEntry.getAccountEntryId()));
	}

	@Inject
	private AccountEntryLocalService _accountEntryLocalService;

	@Inject(filter = "mvc.command.name=/account_admin/delete_account_entry")
	private MVCActionCommand _mvcActionCommand;

}