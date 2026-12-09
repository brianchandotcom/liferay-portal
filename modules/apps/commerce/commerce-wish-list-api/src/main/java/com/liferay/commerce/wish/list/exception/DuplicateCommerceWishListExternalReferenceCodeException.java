/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.commerce.wish.list.exception;

import com.liferay.portal.kernel.exception.DuplicateExternalReferenceCodeException;

/**
 * @author Andrea Di Giorgi
 */
public class DuplicateCommerceWishListExternalReferenceCodeException
	extends DuplicateExternalReferenceCodeException {

	public DuplicateCommerceWishListExternalReferenceCodeException() {
	}

	public DuplicateCommerceWishListExternalReferenceCodeException(String msg) {
		super(msg);
	}

	public DuplicateCommerceWishListExternalReferenceCodeException(
		String msg, Throwable throwable) {

		super(msg, throwable);
	}

	public DuplicateCommerceWishListExternalReferenceCodeException(
		Throwable throwable) {

		super(throwable);
	}

}