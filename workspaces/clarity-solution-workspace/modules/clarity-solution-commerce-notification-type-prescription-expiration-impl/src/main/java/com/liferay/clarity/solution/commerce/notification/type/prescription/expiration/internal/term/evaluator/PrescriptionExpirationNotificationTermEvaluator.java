/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.clarity.solution.commerce.notification.type.prescription.expiration.internal.term.evaluator;

import com.liferay.account.model.AccountEntry;
import com.liferay.account.model.AccountEntryUserRel;
import com.liferay.account.service.AccountEntryUserRelLocalService;
import com.liferay.expando.kernel.model.ExpandoTableConstants;
import com.liferay.expando.kernel.service.ExpandoValueLocalService;
import com.liferay.notification.term.evaluator.NotificationTermEvaluator;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.LocaleUtil;

import java.util.Collection;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Stephane Miranda
 */
@Component(
	property = "class.name=com.liferay.account.model.AccountEntry",
	service = NotificationTermEvaluator.class
)
public class PrescriptionExpirationNotificationTermEvaluator
	implements NotificationTermEvaluator {

	@Override
	@SuppressWarnings("unchecked")
	public String evaluate(
			NotificationTermEvaluator.Context context, Object object,
			String termName)
		throws PortalException {

		Map<String, Object> termValues = (Map<String, Object>)object;

		long accountEntryId = GetterUtil.getLong(termValues.get("id"));

		if (Objects.equals(termName, "[%CUSTOMER_NAME%]")) {
			User user = _getFirstUser(accountEntryId);

			if (user != null) {
				return user.getFullName();
			}

			return "";
		}

		long companyId = GetterUtil.getLong(termValues.get("companyId"));

		if (Objects.equals(termName, "[%PRESCRIPTION_NUMBER%]")) {
			return _getLocalizedValue(
				accountEntryId, "prescriptionNumber", companyId);
		}

		if (Objects.equals(termName, "[%PRESCRIBING_DOCTOR%]")) {
			return _getLocalizedValue(
				accountEntryId, "prescribingDoctor", companyId);
		}

		if (Objects.equals(termName, "[%PRESCRIPTION_STATUS%]")) {
			String prescriptionStatus = GetterUtil.getString(
				termValues.get("prescriptionStatus"));

			if (!prescriptionStatus.isEmpty()) {
				return prescriptionStatus;
			}

			String[] statusArray = _expandoValueLocalService.getData(
				companyId, AccountEntry.class.getName(),
				ExpandoTableConstants.DEFAULT_TABLE_NAME, "prescriptionStatus",
				accountEntryId, new String[0]);

			return ((statusArray != null) && (statusArray.length > 0)) ?
				statusArray[0] : "";
		}

		if (Objects.equals(termName, "[%EXPIRATION_DATE%]")) {
			return _getLocalizedValue(
				accountEntryId, "expirationDate", companyId);
		}

		if (Objects.equals(termName, "[%ACCOUNT_EMAIL%]")) {
			User user = _getFirstUser(accountEntryId);

			if (user != null) {
				return user.getEmailAddress();
			}

			return "";
		}

		return "";
	}

	private User _getFirstUser(long accountEntryId) {
		List<AccountEntryUserRel> accountEntryUserRels =
			_accountEntryUserRelLocalService.
				getAccountEntryUserRelsByAccountEntryId(accountEntryId);

		if (accountEntryUserRels.isEmpty()) {
			return null;
		}

		AccountEntryUserRel accountEntryUserRel = accountEntryUserRels.get(0);

		return _userLocalService.fetchUser(
			accountEntryUserRel.getAccountUserId());
	}

	@SuppressWarnings("unchecked")
	private String _getLocalizedValue(
			long accountEntryId, String columnName, long companyId)
		throws PortalException {

		Map<Locale, String> localizedValues =
			(Map<Locale, String>)_expandoValueLocalService.getData(
				companyId, AccountEntry.class.getName(),
				ExpandoTableConstants.DEFAULT_TABLE_NAME, columnName,
				accountEntryId, Collections.<Locale, String>emptyMap());

		if ((localizedValues == null) || localizedValues.isEmpty()) {
			return "";
		}

		String value = localizedValues.get(LocaleUtil.getDefault());

		if (value != null) {
			return value;
		}

		Collection<String> values = localizedValues.values();

		Iterator<String> iterator = values.iterator();

		return iterator.next();
	}

	@Reference
	private AccountEntryUserRelLocalService _accountEntryUserRelLocalService;

	@Reference
	private ExpandoValueLocalService _expandoValueLocalService;

	@Reference
	private UserLocalService _userLocalService;

}