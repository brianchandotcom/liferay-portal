/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.account.admin.web.internal.security.permission.resource;

import com.liferay.account.admin.web.internal.util.AccountEntryEmailAddressValidatorFactoryUtil;
import com.liferay.account.constants.AccountActionKeys;
import com.liferay.account.constants.AccountPortletKeys;
import com.liferay.account.model.AccountEntry;
import com.liferay.account.service.AccountEntryUserRelLocalServiceUtil;
import com.liferay.account.validator.AccountEntryEmailAddressValidator;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.service.permission.UserPermissionUtil;

import java.util.Objects;

/**
 * @author Drew Brokke
 */
public class AccountUserPermission {

	public static void checkAssignAccountsPermission(
			PermissionChecker permissionChecker, User accountUser)
		throws PrincipalException {

		if (!hasAssignAccountsPermission(permissionChecker, accountUser)) {
			throw new PrincipalException.MustHavePermission(
				permissionChecker, AccountPortletKeys.ACCOUNT_USERS_ADMIN, 0,
				AccountActionKeys.ASSIGN_ACCOUNTS);
		}
	}

	public static void checkEditUserPermission(
			PermissionChecker permissionChecker, String portletId,
			AccountEntry accountEntry, User accountUser)
		throws PrincipalException {

		if (!hasEditUserPermission(
				permissionChecker, portletId, accountEntry, accountUser)) {

			throw new PrincipalException();
		}
	}

	public static boolean hasAssignAccountsPermission(
		PermissionChecker permissionChecker, User accountUser) {

		if (AccountPermission.contains(
				permissionChecker, AccountPortletKeys.ACCOUNT_USERS_ADMIN,
				AccountActionKeys.ASSIGN_ACCOUNTS) ||
			UserPermissionUtil.contains(
				permissionChecker, accountUser.getUserId(),
				ActionKeys.UPDATE)) {

			return true;
		}

		return false;
	}

	public static boolean hasEditUserPermission(
		PermissionChecker permissionChecker, String portletId,
		AccountEntry accountEntry, User accountUser) {

		if ((accountEntry == null) || (accountUser == null) ||
			!Objects.equals(
				portletId, AccountPortletKeys.ACCOUNT_ENTRIES_MANAGEMENT)) {

			return false;
		}

		if (UserPermissionUtil.contains(
				permissionChecker, accountUser.getUserId(),
				ActionKeys.UPDATE)) {

			return true;
		}

		AccountEntryEmailAddressValidator accountEntryEmailAddressValidator =
			AccountEntryEmailAddressValidatorFactoryUtil.create(
				accountEntry.getCompanyId(), accountEntry.getDomainsArray());

		if (AccountEntryUserRelLocalServiceUtil.hasAccountEntryUserRel(
				accountEntry.getAccountEntryId(), accountUser.getUserId()) &&
			accountEntryEmailAddressValidator.isValidDomain(
				accountUser.getEmailAddress()) &&
			AccountEntryPermission.contains(
				permissionChecker, accountEntry.getAccountEntryId(),
				AccountActionKeys.UPDATE_USERS)) {

			return true;
		}

		return false;
	}

}