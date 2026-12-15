/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.clarity.solution.commerce.notification.type.prescription.expiration.internal.handler;

import com.liferay.clarity.solution.commerce.notification.type.prescription.expiration.internal.type.PrescriptionExpirationNotificationType;
import com.liferay.portal.kernel.json.JSONFactory;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.model.UserNotificationEvent;
import com.liferay.portal.kernel.notifications.BaseUserNotificationHandler;
import com.liferay.portal.kernel.notifications.UserNotificationHandler;
import com.liferay.portal.kernel.service.ServiceContext;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Stephane Miranda
 */
@Component(
	immediate = true,
	property = "jakarta.portlet.name=" + PrescriptionExpirationNotificationType.TYPE_KEY,
	service = UserNotificationHandler.class
)
public class PrescriptionExpirationNotificationHandler
	extends BaseUserNotificationHandler {

	public PrescriptionExpirationNotificationHandler() {
		setPortletId(PrescriptionExpirationNotificationType.TYPE_KEY);
	}

	@Override
	protected String getBody(
			UserNotificationEvent userNotificationEvent,
			ServiceContext serviceContext)
		throws Exception {

		JSONObject payloadJSONObject = _jsonFactory.createJSONObject(
			userNotificationEvent.getPayload());

		return payloadJSONObject.getString("subject");
	}

	@Override
	protected String getLink(
			UserNotificationEvent userNotificationEvent,
			ServiceContext serviceContext)
		throws Exception {

		return serviceContext.getPortalURL();
	}

	@Override
	protected String getTitle(
			UserNotificationEvent userNotificationEvent,
			ServiceContext serviceContext)
		throws Exception {

		return getBody(userNotificationEvent, serviceContext);
	}

	@Reference
	private JSONFactory _jsonFactory;

}