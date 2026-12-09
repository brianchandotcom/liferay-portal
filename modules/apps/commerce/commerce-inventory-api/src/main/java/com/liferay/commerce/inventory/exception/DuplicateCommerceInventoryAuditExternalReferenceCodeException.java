/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.commerce.inventory.exception;

import com.liferay.portal.kernel.exception.DuplicateExternalReferenceCodeException;

/**
 * @author Luca Pellizzon
 */
public class DuplicateCommerceInventoryAuditExternalReferenceCodeException
	extends DuplicateExternalReferenceCodeException {

	public DuplicateCommerceInventoryAuditExternalReferenceCodeException() {
	}

	public DuplicateCommerceInventoryAuditExternalReferenceCodeException(
		String msg) {

		super(msg);
	}

	public DuplicateCommerceInventoryAuditExternalReferenceCodeException(
		String msg, Throwable throwable) {

		super(msg, throwable);
	}

	public DuplicateCommerceInventoryAuditExternalReferenceCodeException(
		Throwable throwable) {

		super(throwable);
	}

}