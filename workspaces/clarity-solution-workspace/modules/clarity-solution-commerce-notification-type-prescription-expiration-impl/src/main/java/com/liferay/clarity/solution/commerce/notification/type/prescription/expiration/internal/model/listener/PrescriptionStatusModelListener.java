/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.clarity.solution.commerce.notification.type.prescription.expiration.internal.model.listener;

import com.liferay.account.model.AccountEntry;
import com.liferay.account.model.AccountEntryUserRel;
import com.liferay.account.service.AccountEntryLocalService;
import com.liferay.account.service.AccountEntryUserRelLocalService;
import com.liferay.clarity.solution.commerce.notification.type.prescription.expiration.internal.type.PrescriptionExpirationNotificationType;
import com.liferay.expando.kernel.model.ExpandoColumn;
import com.liferay.expando.kernel.model.ExpandoValue;
import com.liferay.expando.kernel.service.ExpandoColumnLocalService;
import com.liferay.notification.context.NotificationContext;
import com.liferay.notification.context.NotificationContextBuilder;
import com.liferay.notification.model.NotificationTemplate;
import com.liferay.notification.service.NotificationTemplateLocalService;
import com.liferay.portal.kernel.exception.ModelListenerException;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.BaseModelListener;
import com.liferay.portal.kernel.model.ModelListener;
import com.liferay.portal.kernel.transaction.TransactionCommitCallbackUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;

import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Stephane Miranda
 */
@Component(service = ModelListener.class)
public class PrescriptionStatusModelListener
	extends BaseModelListener<ExpandoValue> {

	@Override
	public void onAfterCreate(ExpandoValue expandoValue)
		throws ModelListenerException {

		_onPrescriptionStatusWritten(null, expandoValue);
	}

	@Override
	public void onAfterUpdate(
			ExpandoValue originalExpandoValue, ExpandoValue expandoValue)
		throws ModelListenerException {

		_onPrescriptionStatusWritten(
			originalExpandoValue.getData(), expandoValue);
	}

	private NotificationTemplate _findNotificationTemplate(long companyId) {
		return _notificationTemplateLocalService.
			fetchNotificationTemplateByExternalReferenceCode(
				"prescription-expiration-alert", companyId);
	}

	private void _onPrescriptionStatusWritten(
		String oldData, ExpandoValue expandoValue) {

		try {
			ExpandoColumn column =
				_expandoColumnLocalService.fetchExpandoColumn(
					expandoValue.getColumnId());

			if ((column == null) ||
				!Objects.equals(column.getName(), "prescriptionStatus")) {

				return;
			}

			String newData = expandoValue.getData();

			if (_log.isInfoEnabled()) {
				_log.info(
					"PrescriptionStatusModelListener: prescriptionStatus " +
						"update detected -> old=[" + oldData + "] new=[" +
							newData + "]");
			}

			boolean wasExpiringSoon = Objects.equals(oldData, "Expiring Soon");
			boolean expiringSoon = Objects.equals(newData, "Expiring Soon");

			if (!expiringSoon || wasExpiringSoon) {
				return;
			}

			long accountEntryId = expandoValue.getClassPK();

			TransactionCommitCallbackUtil.registerCallback(
				() -> {
					_sendNotification(accountEntryId, newData);

					return null;
				});
		}
		catch (Exception exception) {
			_log.error(
				"PrescriptionStatusModelListener: failed to process " +
					"prescriptionStatus transition for columnId=" +
						expandoValue.getColumnId() + " classPK=" +
							expandoValue.getClassPK() +
								" \u2014 Expando value will still be committed",
				exception);
		}
	}

	private void _sendNotification(
			AccountEntry accountEntry, String prescriptionStatus)
		throws Exception {

		long companyId = accountEntry.getCompanyId();

		NotificationTemplate notificationTemplate = _findNotificationTemplate(
			companyId);

		if (notificationTemplate == null) {
			if (_log.isWarnEnabled()) {
				_log.warn(
					"PrescriptionStatusModelListener: no notification " +
						"template found with ERC \"prescription-expiration-" +
							"alert\" in companyId=" + companyId +
								" -> skipping notification");
			}

			return;
		}

		long accountEntryId = accountEntry.getAccountEntryId();

		long userId = accountEntry.getUserId();

		List<AccountEntryUserRel> rels =
			_accountEntryUserRelLocalService.
				getAccountEntryUserRelsByAccountEntryId(accountEntryId);

		if (!rels.isEmpty()) {
			userId = rels.get(
				0
			).getAccountUserId();
		}

		Map<String, Object> termValues = HashMapBuilder.<String, Object>put(
			"companyId", String.valueOf(companyId)
		).put(
			"id", String.valueOf(accountEntryId)
		).put(
			"prescriptionStatus", prescriptionStatus
		).build();

		NotificationContext notificationContext =
			new NotificationContextBuilder(
			).className(
				AccountEntry.class.getName()
			).classPK(
				accountEntryId
			).companyId(
				companyId
			).groupId(
				0
			).notificationTemplate(
				notificationTemplate
			).termValues(
				termValues
			).userId(
				userId
			).build();

		_prescriptionExpirationNotificationType.sendNotification(
			notificationContext);
	}

	private void _sendNotification(
		long accountEntryId, String prescriptionStatus) {

		try {
			AccountEntry accountEntry =
				_accountEntryLocalService.fetchAccountEntry(accountEntryId);

			if (accountEntry == null) {
				if (_log.isWarnEnabled()) {
					_log.warn(
						"PrescriptionStatusModelListener: accountEntry not " +
							"found for classPK=" + accountEntryId +
								" \u2014 skipping notification");
				}

				return;
			}

			if (_log.isInfoEnabled()) {
				_log.info(
					"PrescriptionStatusModelListener: prescriptionStatus " +
						"transitioned to \"Expiring Soon\" for " +
							"accountEntryId=" + accountEntryId +
								" - dispatching notification");
			}

			_sendNotification(accountEntry, prescriptionStatus);
		}
		catch (Exception exception) {
			_log.error(
				"PrescriptionStatusModelListener: failed to send the " +
					"notification for accountEntryId=" + accountEntryId,
				exception);
		}
	}

	private static final Log _log = LogFactoryUtil.getLog(
		PrescriptionStatusModelListener.class);

	@Reference
	private AccountEntryLocalService _accountEntryLocalService;

	@Reference
	private AccountEntryUserRelLocalService _accountEntryUserRelLocalService;

	@Reference
	private ExpandoColumnLocalService _expandoColumnLocalService;

	@Reference
	private NotificationTemplateLocalService _notificationTemplateLocalService;

	@Reference
	private PrescriptionExpirationNotificationType
		_prescriptionExpirationNotificationType;

}