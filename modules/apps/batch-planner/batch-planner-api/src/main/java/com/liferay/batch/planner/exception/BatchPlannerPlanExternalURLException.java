/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.batch.planner.exception;

import com.liferay.portal.kernel.exception.PortalException;

/**
 * @author Igor Beslic
 */
public class BatchPlannerPlanExternalURLException extends PortalException {

	public BatchPlannerPlanExternalURLException() {
	}

	public BatchPlannerPlanExternalURLException(String msg) {
		super(msg);
	}

	public BatchPlannerPlanExternalURLException(
		String msg, Throwable throwable) {

		super(msg, throwable);
	}

	public BatchPlannerPlanExternalURLException(Throwable throwable) {
		super(throwable);
	}

}