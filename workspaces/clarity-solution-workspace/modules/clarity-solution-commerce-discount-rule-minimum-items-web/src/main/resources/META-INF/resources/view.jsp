<%--
/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */
--%>

<%@ taglib uri="http://liferay.com/tld/aui" prefix="aui" %>

<aui:input disabled="<%= false %>" label="minimum-number-of-items" name="typeSettings" type="text" value='<%= (String)request.getAttribute("view.jsp-minimumItemsDiscountRule") %>'>
	<aui:validator name="digits" />
	<aui:validator name="min">1</aui:validator>
</aui:input>