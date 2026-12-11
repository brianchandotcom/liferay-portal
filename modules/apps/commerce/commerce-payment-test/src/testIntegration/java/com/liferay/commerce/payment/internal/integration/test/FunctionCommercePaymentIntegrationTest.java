/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.commerce.payment.internal.integration.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.commerce.currency.model.CommerceCurrency;
import com.liferay.commerce.currency.test.util.CommerceCurrencyTestUtil;
import com.liferay.commerce.payment.constants.CommercePaymentIntegrationConstants;
import com.liferay.commerce.payment.integration.CommercePaymentIntegration;
import com.liferay.commerce.payment.model.CommercePaymentMethodGroupRel;
import com.liferay.commerce.payment.service.CommercePaymentMethodGroupRelLocalService;
import com.liferay.commerce.product.model.CommerceChannel;
import com.liferay.commerce.test.util.CommerceTestUtil;
import com.liferay.portal.configuration.test.util.ConfigurationTestUtil;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.module.util.SystemBundleUtil;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.BundleContextTestUtil;
import com.liferay.portal.kernel.test.util.CompanyTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import java.util.Dictionary;

import org.junit.After;
import org.junit.AfterClass;
import org.junit.Assert;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceReference;

/**
 * @author Stefano Motta
 */
@RunWith(Arquillian.class)
public class FunctionCommercePaymentIntegrationTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@BeforeClass
	public static void setUpClass() throws Exception {
		_company = CompanyTestUtil.addCompany();
	}

	@AfterClass
	public static void tearDownClass() throws Exception {
		_companyLocalService.deleteCompany(_company);
	}

	@Before
	public void setUp() throws Exception {
		String companyKey = RandomTestUtil.randomString();

		_companyPid = ConfigurationTestUtil.createFactoryConfiguration(
			_FACTORY_PID, companyKey,
			_getProperties(companyKey, _company.getWebId()));

		_companyCommercePaymentIntegration = _getCommercePaymentIntegration(
			_companyPid);

		String systemKey = RandomTestUtil.randomString();

		_systemPid = ConfigurationTestUtil.createFactoryConfiguration(
			_FACTORY_PID, systemKey, _getProperties(systemKey, null));

		_systemCommercePaymentIntegration = _getCommercePaymentIntegration(
			_systemPid);
	}

	@After
	public void tearDown() throws Exception {
		ConfigurationTestUtil.deleteFactoryConfiguration(
			_companyPid, _FACTORY_PID);
		ConfigurationTestUtil.deleteFactoryConfiguration(
			_systemPid, _FACTORY_PID);
	}

	@Test
	public void testDeactivate() throws Exception {
		String companyKey = _companyCommercePaymentIntegration.getKey();

		CommercePaymentMethodGroupRel commercePaymentMethodGroupRel1 =
			_addCommercePaymentMethodGroupRel(_company, companyKey);

		Company company = _companyLocalService.getCompany(
			TestPropsValues.getCompanyId());

		CommercePaymentMethodGroupRel commercePaymentMethodGroupRel2 =
			_addCommercePaymentMethodGroupRel(company, companyKey);

		ConfigurationTestUtil.deleteFactoryConfiguration(
			_companyPid, _FACTORY_PID);

		Assert.assertNull(
			_commercePaymentMethodGroupRelLocalService.
				fetchCommercePaymentMethodGroupRel(
					commercePaymentMethodGroupRel1.
						getCommercePaymentMethodGroupRelId()));
		Assert.assertNotNull(
			_commercePaymentMethodGroupRelLocalService.
				fetchCommercePaymentMethodGroupRel(
					commercePaymentMethodGroupRel2.
						getCommercePaymentMethodGroupRelId()));

		String systemKey = _systemCommercePaymentIntegration.getKey();

		CommercePaymentMethodGroupRel commercePaymentMethodGroupRel3 =
			_addCommercePaymentMethodGroupRel(_company, systemKey);
		CommercePaymentMethodGroupRel commercePaymentMethodGroupRel4 =
			_addCommercePaymentMethodGroupRel(company, systemKey);

		ConfigurationTestUtil.deleteFactoryConfiguration(
			_systemPid, _FACTORY_PID);

		Assert.assertNull(
			_commercePaymentMethodGroupRelLocalService.
				fetchCommercePaymentMethodGroupRel(
					commercePaymentMethodGroupRel3.
						getCommercePaymentMethodGroupRelId()));
		Assert.assertNull(
			_commercePaymentMethodGroupRelLocalService.
				fetchCommercePaymentMethodGroupRel(
					commercePaymentMethodGroupRel4.
						getCommercePaymentMethodGroupRelId()));
	}

	@Test
	public void testModified() throws Exception {
		String companyKey = _companyCommercePaymentIntegration.getKey();

		CommercePaymentMethodGroupRel commercePaymentMethodGroupRel1 =
			_addCommercePaymentMethodGroupRel(_company, companyKey);

		Company company = _companyLocalService.getCompany(
			TestPropsValues.getCompanyId());

		CommercePaymentMethodGroupRel commercePaymentMethodGroupRel2 =
			_addCommercePaymentMethodGroupRel(company, companyKey);

		ConfigurationTestUtil.saveConfiguration(
			_companyPid, _getProperties(companyKey, _company.getWebId()));

		Assert.assertNull(
			_commercePaymentMethodGroupRelLocalService.
				fetchCommercePaymentMethodGroupRel(
					commercePaymentMethodGroupRel1.
						getCommercePaymentMethodGroupRelId()));
		Assert.assertNotNull(
			_commercePaymentMethodGroupRelLocalService.
				fetchCommercePaymentMethodGroupRel(
					commercePaymentMethodGroupRel2.
						getCommercePaymentMethodGroupRelId()));

		String systemKey = _systemCommercePaymentIntegration.getKey();

		CommercePaymentMethodGroupRel commercePaymentMethodGroupRel3 =
			_addCommercePaymentMethodGroupRel(_company, systemKey);
		CommercePaymentMethodGroupRel commercePaymentMethodGroupRel4 =
			_addCommercePaymentMethodGroupRel(company, systemKey);

		ConfigurationTestUtil.saveConfiguration(
			_systemPid, _getProperties(systemKey, null));

		Assert.assertNull(
			_commercePaymentMethodGroupRelLocalService.
				fetchCommercePaymentMethodGroupRel(
					commercePaymentMethodGroupRel3.
						getCommercePaymentMethodGroupRelId()));
		Assert.assertNull(
			_commercePaymentMethodGroupRelLocalService.
				fetchCommercePaymentMethodGroupRel(
					commercePaymentMethodGroupRel4.
						getCommercePaymentMethodGroupRelId()));
	}

	private CommercePaymentMethodGroupRel _addCommercePaymentMethodGroupRel(
			Company company, String key)
		throws Exception {

		CommerceCurrency commerceCurrency =
			CommerceCurrencyTestUtil.addCommerceCurrency(
				company.getCompanyId());

		CommerceChannel commerceChannel = CommerceTestUtil.addCommerceChannel(
			company.getGroupId(), commerceCurrency.getCode());

		User user = UserTestUtil.getAdminUser(company.getCompanyId());

		return _commercePaymentMethodGroupRelLocalService.
			addCommercePaymentMethodGroupRel(
				user.getUserId(), commerceChannel.getGroupId(),
				RandomTestUtil.randomLocaleStringMap(),
				RandomTestUtil.randomLocaleStringMap(), true, null, key,
				RandomTestUtil.randomDouble(), null);
	}

	private CommercePaymentIntegration _getCommercePaymentIntegration(
			String pid)
		throws Exception {

		BundleContext bundleContext = BundleContextTestUtil.getBundleContext(
			FunctionCommercePaymentIntegrationTest.class);

		ServiceReference<?>[] serviceReferences =
			bundleContext.getServiceReferences(
				CommercePaymentIntegration.class.getName(),
				"(service.pid=" + SystemBundleUtil.escapeFilterValue(pid) +
					")");

		return (CommercePaymentIntegration)bundleContext.getService(
			serviceReferences[0]);
	}

	private Dictionary<String, Object> _getProperties(
		String key, String virtualInstanceId) {

		return HashMapDictionaryBuilder.<String, Object>put(
			"dxp.lxc.liferay.com.virtualInstanceId", () -> virtualInstanceId
		).put(
			"key", key
		).put(
			"name", RandomTestUtil.randomString()
		).put(
			"paymentIntegrationType",
			CommercePaymentIntegrationConstants.TYPE_FUNCTION_OFFLINE
		).build();
	}

	private static final String _FACTORY_PID =
		"com.liferay.commerce.payment.internal.configuration." +
			"FunctionCommercePaymentIntegrationConfiguration";

	private static Company _company;

	@Inject
	private static CompanyLocalService _companyLocalService;

	@Inject
	private CommercePaymentMethodGroupRelLocalService
		_commercePaymentMethodGroupRelLocalService;

	private CommercePaymentIntegration _companyCommercePaymentIntegration;
	private String _companyPid;
	private CommercePaymentIntegration _systemCommercePaymentIntegration;
	private String _systemPid;

}