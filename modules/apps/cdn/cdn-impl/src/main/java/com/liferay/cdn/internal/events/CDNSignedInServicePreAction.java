/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.events;

import com.liferay.cdn.internal.events.util.CDNSignedInCookieUtil;
import com.liferay.cdn.provider.CDNProviderRegistry;
import com.liferay.portal.kernel.events.LifecycleAction;
import com.liferay.portal.kernel.events.LifecycleEvent;
import com.liferay.portal.kernel.util.PortalUtil;

import jakarta.servlet.http.HttpServletRequest;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Gianmarco Brunialti Masera
 */
@Component(
	property = "key=servlet.service.events.pre", service = LifecycleAction.class
)
public class CDNSignedInServicePreAction implements LifecycleAction {

	@Override
	public void processLifecycleEvent(LifecycleEvent lifecycleEvent) {
		HttpServletRequest httpServletRequest = lifecycleEvent.getRequest();

		CDNSignedInCookieUtil.updateSignedInCookie(
			_cdnProviderRegistry, httpServletRequest,
			lifecycleEvent.getResponse(),
			PortalUtil.getUserId(httpServletRequest) > 0);
	}

	@Reference
	private CDNProviderRegistry _cdnProviderRegistry;

}