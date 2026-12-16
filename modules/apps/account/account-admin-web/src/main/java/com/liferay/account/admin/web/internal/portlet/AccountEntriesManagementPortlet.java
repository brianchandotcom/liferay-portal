/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.account.admin.web.internal.portlet;

import com.liferay.account.admin.web.internal.constants.AccountWebKeys;
import com.liferay.account.constants.AccountConstants;
import com.liferay.account.constants.AccountPortletKeys;
import com.liferay.account.settings.AccountEntryGroupSettings;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCPortlet;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.SetUtil;
import com.liferay.portal.kernel.util.Validator;

import jakarta.portlet.Portlet;
import jakarta.portlet.PortletException;
import jakarta.portlet.PortletRequest;
import jakarta.portlet.PortletResponse;
import jakarta.portlet.RenderRequest;
import jakarta.portlet.RenderResponse;

import java.io.IOException;

import java.util.Objects;
import java.util.Set;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Pei-Jung Lan
 */
@Component(
	property = {
		"com.liferay.portlet.display-category=category.accounts",
		"com.liferay.portlet.preferences-owned-by-group=true",
		"com.liferay.portlet.use-default-template=true",
		"jakarta.portlet.display-name=Account Management",
		"jakarta.portlet.expiration-cache=0",
		"jakarta.portlet.init-param.template-path=/META-INF/resources/",
		"jakarta.portlet.init-param.view-template=/account_entries_admin/view.jsp",
		"jakarta.portlet.name=" + AccountPortletKeys.ACCOUNT_ENTRIES_MANAGEMENT,
		"jakarta.portlet.resource-bundle=content.Language",
		"jakarta.portlet.security-role-ref=administrator,power-user,user",
		"jakarta.portlet.version=4.0"
	},
	service = Portlet.class
)
public class AccountEntriesManagementPortlet extends MVCPortlet {

	@Override
	protected void doDispatch(
			RenderRequest renderRequest, RenderResponse renderResponse)
		throws IOException, PortletException {

		try {
			renderRequest.setAttribute(
				AccountWebKeys.ACCOUNT_ENTRY_ALLOWED_TYPES,
				ArrayUtil.append(
					_accountEntryGroupSettings.getAllowedTypes(
						_portal.getScopeGroupId(renderRequest)),
					AccountConstants.ACCOUNT_ENTRY_TYPE_SUPPLIER));

			super.doDispatch(renderRequest, renderResponse);
		}
		catch (PortalException portalException) {
			throw new PortletException(portalException);
		}
	}

	@Override
	protected String getPath(
		PortletRequest portletRequest, PortletResponse portletResponse) {

		String path = super.getPath(portletRequest, portletResponse);

		if (Validator.isNull(path) || _validPaths.contains(path) ||
			Objects.equals(
				path,
				portletRequest.getAttribute(
					getMVCPathAttributeName(portletResponse.getNamespace())))) {

			return path;
		}

		return null;
	}

	private static final Set<String> _validPaths = SetUtil.fromArray(
		"/account_entries_admin/account_entry/account_contact/edit_address.jsp",
		"/account_entries_admin/account_entry/account_contact" +
			"/edit_email_address.jsp",
		"/account_entries_admin/account_entry/account_contact" +
			"/edit_phone_number.jsp",
		"/account_entries_admin/account_entry/account_contact/edit_website.jsp",
		"/account_entries_admin/account_entry/add_domains.jsp",
		"/account_entries_admin/account_entry/select_default_address.jsp",
		"/account_entries_admin/edit_account_role.jsp",
		"/account_entries_admin/error.jsp",
		"/account_entries_admin/invite_account_users.jsp",
		"/account_entries_admin/select_account_organizations.jsp",
		"/account_entries_admin/select_account_roles.jsp",
		"/account_entries_admin/select_account_users.jsp",
		"/account_entries_admin/view.jsp",
		"/account_users_admin/account_user/view_valid_domains.jsp",
		"/account_users_admin/edit_account_user.jsp");

	@Reference
	private AccountEntryGroupSettings _accountEntryGroupSettings;

	@Reference
	private Portal _portal;

}