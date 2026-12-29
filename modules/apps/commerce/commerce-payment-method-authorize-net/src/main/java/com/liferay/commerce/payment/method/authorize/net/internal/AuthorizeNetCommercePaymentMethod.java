/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.commerce.payment.method.authorize.net.internal;

import com.liferay.account.model.AccountEntry;
import com.liferay.commerce.constants.CommerceOrderPaymentConstants;
import com.liferay.commerce.constants.CommercePaymentMethodConstants;
import com.liferay.commerce.currency.model.CommerceCurrency;
import com.liferay.commerce.model.CommerceAddress;
import com.liferay.commerce.model.CommerceOrder;
import com.liferay.commerce.payment.method.CommercePaymentMethod;
import com.liferay.commerce.payment.method.authorize.net.internal.configuration.AuthorizeNetGroupServiceConfiguration;
import com.liferay.commerce.payment.method.authorize.net.internal.constants.AuthorizeNetCommercePaymentMethodConstants;
import com.liferay.commerce.payment.request.CommercePaymentRequest;
import com.liferay.commerce.payment.result.CommercePaymentResult;
import com.liferay.commerce.product.model.CommerceChannel;
import com.liferay.commerce.product.service.CommerceChannelLocalService;
import com.liferay.commerce.service.CommerceOrderService;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.configuration.module.configuration.ConfigurationProvider;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.model.Country;
import com.liferay.portal.kernel.model.EmailAddress;
import com.liferay.portal.kernel.model.Region;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.security.auth.FullNameGenerator;
import com.liferay.portal.kernel.security.auth.FullNameGeneratorFactory;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.settings.GroupServiceSettingsLocator;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.ResourceBundleUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.URLCodec;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.security.key.secret.SecretContextFactory;
import com.liferay.portal.security.key.secret.SecretResolver;

import java.math.BigDecimal;
import java.math.RoundingMode;

import java.net.URLEncoder;

import java.nio.charset.StandardCharsets;

import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;

import net.authorize.Environment;
import net.authorize.api.contract.v1.ArrayOfSetting;
import net.authorize.api.contract.v1.CustomerAddressType;
import net.authorize.api.contract.v1.CustomerDataType;
import net.authorize.api.contract.v1.GetHostedPaymentPageRequest;
import net.authorize.api.contract.v1.GetHostedPaymentPageResponse;
import net.authorize.api.contract.v1.MerchantAuthenticationType;
import net.authorize.api.contract.v1.MessagesType;
import net.authorize.api.contract.v1.NameAndAddressType;
import net.authorize.api.contract.v1.OrderType;
import net.authorize.api.contract.v1.SettingType;
import net.authorize.api.contract.v1.TransactionRequestType;
import net.authorize.api.contract.v1.TransactionTypeEnum;
import net.authorize.api.controller.GetHostedPaymentPageController;
import net.authorize.api.controller.base.ApiOperationBase;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Luca Pellizzon
 */
@Component(
	property = "commerce.payment.engine.method.key=" + AuthorizeNetCommercePaymentMethod.KEY,
	service = CommercePaymentMethod.class
)
public class AuthorizeNetCommercePaymentMethod
	implements CommercePaymentMethod {

	public static final String KEY = "authorize-net";

	@Override
	public CommercePaymentResult cancelPayment(
			CommercePaymentRequest commercePaymentRequest)
		throws Exception {

		return new CommercePaymentResult(
			commercePaymentRequest.getTransactionId(),
			commercePaymentRequest.getCommerceOrderId(),
			CommerceOrderPaymentConstants.STATUS_CANCELLED, false, null, null,
			Collections.emptyList(), true);
	}

	@Override
	public CommercePaymentResult completePayment(
			CommercePaymentRequest commercePaymentRequest)
		throws Exception {

		AuthorizeNetCommercePaymentRequest authorizeNetCommercePaymentRequest =
			(AuthorizeNetCommercePaymentRequest)commercePaymentRequest;

		return new CommercePaymentResult(
			commercePaymentRequest.getTransactionId(),
			authorizeNetCommercePaymentRequest.getCommerceOrderId(),
			CommerceOrderPaymentConstants.STATUS_COMPLETED, false, null, null,
			Collections.emptyList(), true);
	}

	@Override
	public String getDescription(Locale locale) {
		return _language.get(
			_getResourceBundle(locale), "authorize-net-description");
	}

	@Override
	public String getKey() {
		return KEY;
	}

	@Override
	public String getName(Locale locale) {
		return _language.get(_getResourceBundle(locale), KEY);
	}

	@Override
	public int getPaymentType() {
		return CommercePaymentMethodConstants.TYPE_ONLINE_REDIRECT;
	}

	@Override
	public String getServletPath() {
		return AuthorizeNetCommercePaymentMethodConstants.
			COMPLETE_PAYMENT_SERVLET_PATH;
	}

	@Override
	public boolean isCancelEnabled() {
		return true;
	}

	@Override
	public boolean isCompleteEnabled() {
		return true;
	}

	@Override
	public boolean isProcessPaymentEnabled() {
		return true;
	}

	@Override
	public CommercePaymentResult processPayment(
			CommercePaymentRequest commercePaymentRequest)
		throws Exception {

		AuthorizeNetCommercePaymentRequest authorizeNetCommercePaymentRequest =
			(AuthorizeNetCommercePaymentRequest)commercePaymentRequest;

		CommerceOrder commerceOrder = _commerceOrderService.getCommerceOrder(
			authorizeNetCommercePaymentRequest.getCommerceOrderId());

		AuthorizeNetGroupServiceConfiguration
			authorizeNetGroupServiceConfiguration =
				_getAuthorizeNetGroupServiceConfiguration(
					commerceOrder.getGroupId());

		Environment environment = Environment.valueOf(
			StringUtil.toUpperCase(
				authorizeNetGroupServiceConfiguration.environment()));

		ApiOperationBase.setEnvironment(environment);

		MerchantAuthenticationType merchantAuthenticationType =
			new MerchantAuthenticationType();

		merchantAuthenticationType.setName(
			authorizeNetGroupServiceConfiguration.apiLoginId());
		merchantAuthenticationType.setTransactionKey(
			_secretResolver.resolve(
				commerceOrder.getCompanyId(),
				SecretContextFactory.fromSettings(
					"transactionKey",
					new GroupServiceSettingsLocator(
						commerceOrder.getGroupId(),
						AuthorizeNetCommercePaymentMethodConstants.
							SERVICE_NAME)),
				authorizeNetGroupServiceConfiguration.transactionKey()));

		ApiOperationBase.setMerchantAuthentication(merchantAuthenticationType);

		GetHostedPaymentPageRequest getHostedPaymentPageRequest =
			new GetHostedPaymentPageRequest();

		getHostedPaymentPageRequest.setHostedPaymentSettings(
			_getArrayOfSetting(
				commerceOrder.getGroupId(),
				authorizeNetCommercePaymentRequest.getCancelUrl(),
				authorizeNetCommercePaymentRequest.getReturnUrl()));
		getHostedPaymentPageRequest.setTransactionRequest(
			_getTransactionRequestType(commerceOrder));

		GetHostedPaymentPageController getHostedPaymentPageController =
			new GetHostedPaymentPageController(getHostedPaymentPageRequest);

		getHostedPaymentPageController.execute();

		GetHostedPaymentPageResponse getHostedPaymentPageResponse =
			getHostedPaymentPageController.getApiResponse();

		if ((getHostedPaymentPageResponse != null) &&
			(getHostedPaymentPageResponse.getToken() != null)) {

			String token = getHostedPaymentPageResponse.getToken();

			String redirectURL =
				AuthorizeNetCommercePaymentMethodConstants.SANDBOX_REDIRECT_URL;

			String environmentName = environment.name();

			if (environmentName.equals(Environment.PRODUCTION.name())) {
				redirectURL =
					AuthorizeNetCommercePaymentMethodConstants.
						PRODUCTION_REDIRECT_URL;
			}

			String url = StringBundler.concat(
				_getServletUrl(authorizeNetCommercePaymentRequest),
				"?redirectURL=", URLCodec.encodeURL(redirectURL), "&token=",
				URLEncoder.encode(token, StandardCharsets.UTF_8));

			MessagesType messagesType =
				getHostedPaymentPageResponse.getMessages();

			List<String> resultMessages = TransformUtil.transform(
				messagesType.getMessage(), message -> message.getText());

			return new CommercePaymentResult(
				token, authorizeNetCommercePaymentRequest.getCommerceOrderId(),
				CommerceOrderPaymentConstants.STATUS_PENDING, true, url, null,
				resultMessages, true);
		}

		return new CommercePaymentResult(
			commercePaymentRequest.getTransactionId(),
			commerceOrder.getCommerceOrderId(), -1, false, null, null,
			Collections.emptyList(), false);
	}

	private void _addSettingType(
		List<SettingType> settingTypes, String name, String value) {

		SettingType settingType = new SettingType();

		settingType.setSettingName(name);
		settingType.setSettingValue(value);

		settingTypes.add(settingType);
	}

	private String _fixURL(String url) {

		// See https://community.developer.authorize.net/t5/
		// Integration-and-Testing/Unanticipated-Error-Occured-Hosted-Payment
		// /m-p/57815#M32503

		return StringUtil.replace(
			url, new String[] {StringPool.PERCENT, StringPool.AMPERSAND},
			new String[] {"%25", "%26"});
	}

	private ArrayOfSetting _getArrayOfSetting(
			long groupId, String cancelURL, String returnURL)
		throws Exception {

		ArrayOfSetting arrayOfSetting = new ArrayOfSetting();

		List<SettingType> settingTypes = arrayOfSetting.getSetting();

		_addSettingType(
			settingTypes, "hostedPaymentReturnOptions",
			JSONUtil.put(
				"cancelUrl", _fixURL(cancelURL)
			).put(
				"cancelUrlText", "Cancel"
			).put(
				"showReceipt", true
			).put(
				"url", _fixURL(returnURL)
			).put(
				"urlText", "Continue"
			).toString());

		AuthorizeNetGroupServiceConfiguration
			authorizeNetGroupServiceConfiguration =
				_getAuthorizeNetGroupServiceConfiguration(groupId);

		_addSettingType(
			settingTypes, "hostedPaymentPaymentOptions",
			JSONUtil.put(
				"cardCodeRequired",
				authorizeNetGroupServiceConfiguration.
					requireCardCodeVerification()
			).put(
				"showBankAccount",
				authorizeNetGroupServiceConfiguration.showBankAccount()
			).put(
				"showCreditCard",
				authorizeNetGroupServiceConfiguration.showCreditCard()
			).toString());

		_addSettingType(
			settingTypes, "hostedPaymentSecurityOptions",
			JSONUtil.put(
				"captcha",
				authorizeNetGroupServiceConfiguration.requireCaptcha()
			).toString());

		_addSettingType(
			settingTypes, "hostedPaymentShippingAddressOptions",
			JSONUtil.put(
				"required", false
			).put(
				"show", false
			).toString());

		_addSettingType(
			settingTypes, "hostedPaymentBillingAddressOptions",
			JSONUtil.put(
				"required", false
			).put(
				"show", false
			).toString());

		_addSettingType(
			settingTypes, "hostedPaymentCustomerOptions",
			JSONUtil.put(
				"addPaymentProfile", false
			).put(
				"requiredEmail", false
			).put(
				"showEmail", false
			).toString());

		CommerceChannel commerceChannel =
			_commerceChannelLocalService.getCommerceChannelByGroupId(groupId);

		_addSettingType(
			settingTypes, "hostedPaymentOrderOptions",
			JSONUtil.put(
				"merchantName", commerceChannel.getName()
			).put(
				"show", authorizeNetGroupServiceConfiguration.showStoreName()
			).toString());

		return arrayOfSetting;
	}

	private AuthorizeNetGroupServiceConfiguration
			_getAuthorizeNetGroupServiceConfiguration(long groupId)
		throws Exception {

		return _configurationProvider.getConfiguration(
			AuthorizeNetGroupServiceConfiguration.class,
			new GroupServiceSettingsLocator(
				groupId,
				AuthorizeNetCommercePaymentMethodConstants.SERVICE_NAME));
	}

	private String _getEmailAddress(CommerceOrder commerceOrder)
		throws Exception {

		AccountEntry accountEntry = commerceOrder.getAccountEntry();

		List<EmailAddress> emailAddresses = accountEntry.getEmailAddresses();

		for (EmailAddress emailAddress : emailAddresses) {
			if (emailAddress.isPrimary()) {
				return emailAddress.getAddress();
			}
		}

		if (!emailAddresses.isEmpty()) {
			EmailAddress emailAddress = emailAddresses.get(0);

			return emailAddress.getAddress();
		}

		String emailAddress = accountEntry.getEmailAddress();

		if (Validator.isNull(emailAddress)) {
			User user = _userLocalService.getUser(commerceOrder.getUserId());

			emailAddress = user.getEmailAddress();
		}

		return emailAddress;
	}

	private ResourceBundle _getResourceBundle(Locale locale) {
		return ResourceBundleUtil.getBundle(
			"content.Language", locale, getClass());
	}

	private String _getServletUrl(
		AuthorizeNetCommercePaymentRequest authorizeNetCommercePaymentRequest) {

		return StringBundler.concat(
			_portal.getPortalURL(
				authorizeNetCommercePaymentRequest.getHttpServletRequest()),
			_portal.getPathModule(), StringPool.SLASH,
			AuthorizeNetCommercePaymentMethodConstants.
				START_PAYMENT_SERVLET_PATH);
	}

	private TransactionRequestType _getTransactionRequestType(
			CommerceOrder commerceOrder)
		throws Exception {

		TransactionRequestType transactionRequestType =
			new TransactionRequestType();

		BigDecimal amount = commerceOrder.getTotal();

		CommerceCurrency commerceCurrency = commerceOrder.getCommerceCurrency();

		transactionRequestType.setAmount(
			amount.setScale(
				commerceCurrency.getMaxFractionDigits(),
				RoundingMode.valueOf(commerceCurrency.getRoundingMode())));

		CustomerDataType customerDataType = new CustomerDataType();

		String emailAddress = _getEmailAddress(commerceOrder);

		customerDataType.setEmail(emailAddress);

		transactionRequestType.setCustomer(customerDataType);

		OrderType orderType = new OrderType();

		orderType.setInvoiceNumber(
			String.valueOf(commerceOrder.getCommerceOrderId()));

		transactionRequestType.setOrder(orderType);

		transactionRequestType.setTransactionType(
			TransactionTypeEnum.AUTH_CAPTURE_TRANSACTION.value());

		CommerceAddress billingCommerceAddress =
			commerceOrder.getBillingAddress();

		if (billingCommerceAddress != null) {
			CustomerAddressType customerAddressType = new CustomerAddressType();

			_setNameAndAddressType(billingCommerceAddress, customerAddressType);

			customerAddressType.setEmail(emailAddress);

			String phoneNumber = billingCommerceAddress.getPhoneNumber();

			if (Validator.isNotNull(phoneNumber)) {
				customerAddressType.setPhoneNumber(phoneNumber);
			}

			transactionRequestType.setBillTo(customerAddressType);
		}

		CommerceAddress shippingCommerceAddress =
			commerceOrder.getShippingAddress();

		if (shippingCommerceAddress != null) {
			NameAndAddressType nameAndAddressType = new NameAndAddressType();

			_setNameAndAddressType(shippingCommerceAddress, nameAndAddressType);

			transactionRequestType.setShipTo(nameAndAddressType);
		}

		return transactionRequestType;
	}

	private void _setNameAndAddressType(
			CommerceAddress commerceAddress,
			NameAndAddressType nameAndAddressType)
		throws Exception {

		nameAndAddressType.setAddress(commerceAddress.getStreet1());
		nameAndAddressType.setCity(commerceAddress.getCity());

		Country country = commerceAddress.fetchCountry();

		if (country != null) {
			nameAndAddressType.setCountry(country.getA2());
		}

		String name = commerceAddress.getName();

		if (Validator.isNotNull(name)) {
			FullNameGenerator fullNameGenerator =
				FullNameGeneratorFactory.getInstance();

			String[] names = fullNameGenerator.splitFullName(name);

			nameAndAddressType.setFirstName(names[0]);

			String[] nameParts = StringUtil.split(name, StringPool.SPACE);

			if (nameParts.length > 1) {
				nameAndAddressType.setLastName(names[2]);
			}
		}

		Region region = commerceAddress.getRegion();

		if (region != null) {
			nameAndAddressType.setState(region.getRegionCode());
		}

		nameAndAddressType.setZip(commerceAddress.getZip());
	}

	@Reference
	private CommerceChannelLocalService _commerceChannelLocalService;

	@Reference
	private CommerceOrderService _commerceOrderService;

	@Reference
	private ConfigurationProvider _configurationProvider;

	@Reference
	private Language _language;

	@Reference
	private Portal _portal;

	@Reference
	private SecretResolver _secretResolver;

	@Reference
	private UserLocalService _userLocalService;

}