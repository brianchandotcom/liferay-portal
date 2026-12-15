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

import java.util.Collections;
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
			List<AccountEntryUserRel> rels =
				_accountEntryUserRelLocalService.
					getAccountEntryUserRelsByAccountEntryId(accountEntryId);

			if (!rels.isEmpty()) {
				User user = _userLocalService.fetchUser(
					rels.get(
						0
					).getAccountUserId());

				if (user != null) {
					return user.getFullName();
				}
			}

			return "";
		}

		long companyId = GetterUtil.getLong(termValues.get("companyId"));

		if (Objects.equals(termName, "[%PRESCRIPTION_NUMBER%]")) {
			Map<Locale, String> localizedData =
				(Map<Locale, String>)_expandoValueLocalService.getData(
					companyId, AccountEntry.class.getName(),
					ExpandoTableConstants.DEFAULT_TABLE_NAME,
					"prescriptionNumber", accountEntryId,
					Collections.<Locale, String>emptyMap());

			if ((localizedData != null) && !localizedData.isEmpty()) {
				String value = localizedData.get(LocaleUtil.getDefault());

				if (value != null) {
					return value;
				}

				return localizedData.values(
				).iterator(
				).next();
			}

			return "";
		}

		if (Objects.equals(termName, "[%PRESCRIBING_DOCTOR%]")) {
			Map<Locale, String> localizedData =
				(Map<Locale, String>)_expandoValueLocalService.getData(
					companyId, AccountEntry.class.getName(),
					ExpandoTableConstants.DEFAULT_TABLE_NAME,
					"prescribingDoctor", accountEntryId,
					Collections.<Locale, String>emptyMap());

			if ((localizedData != null) && !localizedData.isEmpty()) {
				String value = localizedData.get(LocaleUtil.getDefault());

				if (value != null) {
					return value;
				}

				return localizedData.values(
				).iterator(
				).next();
			}

			return "";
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
			Map<Locale, String> localizedData =
				(Map<Locale, String>)_expandoValueLocalService.getData(
					companyId, AccountEntry.class.getName(),
					ExpandoTableConstants.DEFAULT_TABLE_NAME, "expirationDate",
					accountEntryId, Collections.<Locale, String>emptyMap());

			if ((localizedData != null) && !localizedData.isEmpty()) {
				String value = localizedData.get(LocaleUtil.getDefault());

				if (value != null) {
					return value;
				}

				return localizedData.values(
				).iterator(
				).next();
			}

			return "";
		}

		if (Objects.equals(termName, "[%ACCOUNT_EMAIL%]")) {
			List<AccountEntryUserRel> rels =
				_accountEntryUserRelLocalService.
					getAccountEntryUserRelsByAccountEntryId(accountEntryId);

			if (!rels.isEmpty()) {
				User user = _userLocalService.fetchUser(
					rels.get(
						0
					).getAccountUserId());

				if (user != null) {
					return user.getEmailAddress();
				}
			}

			return "";
		}

		return "";
	}

	@Reference
	private AccountEntryUserRelLocalService _accountEntryUserRelLocalService;

	@Reference
	private ExpandoValueLocalService _expandoValueLocalService;

	@Reference
	private UserLocalService _userLocalService;

}