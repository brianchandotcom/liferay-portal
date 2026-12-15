/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.clarity.solution.commerce.notification.type.prescription.expiration.internal.type;

import com.liferay.notification.context.NotificationContext;
import com.liferay.notification.model.NotificationRecipientSetting;
import com.liferay.notification.model.NotificationTemplate;
import com.liferay.notification.type.BaseNotificationType;
import com.liferay.notification.type.NotificationType;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.UserNotificationDeliveryConstants;
import com.liferay.portal.kernel.service.UserNotificationEventLocalService;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.LocaleUtil;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Stephane Miranda
 */
@Component(
	property = "notification.type.key=" + PrescriptionExpirationNotificationType.TYPE_KEY,
	service = {
		NotificationType.class, PrescriptionExpirationNotificationType.class
	}
)
public class PrescriptionExpirationNotificationType
	extends BaseNotificationType {

	public static final String TYPE_KEY = "prescription-expiration";

	@Override
	public Map<String, String> evaluateNotificationRecipientSettings(
			long companyId, NotificationContext notificationContext,
			Map<String, Object> termValues)
		throws PortalException {

		return Collections.singletonMap("companyId", String.valueOf(companyId));
	}

	@Override
	public Set<String> getAllowedNotificationRecipientSettingsNames() {
		return Collections.singleton("companyId");
	}

	@Override
	public String getType() {
		return TYPE_KEY;
	}

	@Override
	public String getTypeLanguageKey() {
		return TYPE_KEY;
	}

	@Override
	public void sendNotification(NotificationContext notificationContext)
		throws PortalException {

		siteDefaultLocale = LocaleUtil.getDefault();

		notificationContext.setType(TYPE_KEY);

		NotificationTemplate notificationTemplate =
			notificationContext.getNotificationTemplate();

		Map<String, Object> termValues = notificationContext.getTermValues();

		String body = formatLocalizedContent(
			notificationTemplate.getBodyMap(), notificationContext);

		String subject = formatLocalizedContent(
			notificationTemplate.getSubjectMap(), notificationContext);

		Map<String, String> recipientSettingsMap =
			evaluateNotificationRecipientSettings(
				notificationContext.getCompanyId(), notificationContext,
				termValues);

		User user = userLocalService.fetchUser(notificationContext.getUserId());

		if (user == null) {
			if (_log.isWarnEnabled()) {
				_log.warn(
					"PrescriptionExpirationNotificationType: user not found " +
						"for userId=" + notificationContext.getUserId() +
							", skipping notification");
			}

			return;
		}

		prepareNotificationContext(
			user, body, notificationContext, recipientSettingsMap, subject);

		Object[] recipients = toRecipients(
			notificationContext.getNotificationRecipientSettings());

		for (Object recipient : recipients) {
			long recipientUserId = GetterUtil.getLong(recipient);

			if (recipientUserId == 0) {
				continue;
			}

			try {
				_userNotificationEventLocalService.sendUserNotificationEvents(
					recipientUserId, TYPE_KEY,
					UserNotificationDeliveryConstants.TYPE_WEBSITE,
					JSONUtil.put(
						"body", body
					).put(
						"classPK", notificationContext.getClassPK()
					).put(
						"subject", subject
					));

				if (_log.isInfoEnabled()) {
					_log.info(
						"PrescriptionExpirationNotificationType: user " +
							"notification sent to userId=" + recipientUserId);
				}
			}
			catch (Exception exception) {
				_log.error(
					"PrescriptionExpirationNotificationType: failed to send " +
						"user notification to userId=" + recipientUserId,
					exception);
			}
		}
	}

	@Override
	public Object[] toRecipients(
		List<NotificationRecipientSetting> notificationRecipientSettings) {

		for (NotificationRecipientSetting notificationRecipientSetting :
				notificationRecipientSettings) {

			if (!Objects.equals(
					notificationRecipientSetting.getName(), "companyId")) {

				continue;
			}

			long companyId = GetterUtil.getLong(
				notificationRecipientSetting.getValue());

			Role role = roleLocalService.fetchRole(
				companyId, "Operations Manager");

			if (role == null) {
				continue;
			}

			List<User> users = userLocalService.getRoleUsers(role.getRoleId());

			if (!users.isEmpty()) {
				User user = users.get(0);

				return new Object[] {user.getUserId()};
			}
		}

		return new Object[0];
	}

	private static final Log _log = LogFactoryUtil.getLog(
		PrescriptionExpirationNotificationType.class);

	@Reference
	private UserNotificationEventLocalService
		_userNotificationEventLocalService;

}