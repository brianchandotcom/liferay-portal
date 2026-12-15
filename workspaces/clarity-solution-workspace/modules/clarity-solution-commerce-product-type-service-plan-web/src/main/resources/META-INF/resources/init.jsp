<%--
/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */
--%>

<%@ taglib uri="http://liferay.com/tld/aui" prefix="aui" %><%@
taglib uri="http://liferay.com/tld/frontend" prefix="liferay-frontend" %><%@
taglib uri="http://liferay.com/tld/portlet" prefix="portlet" %><%@
taglib uri="http://liferay.com/tld/theme" prefix="liferay-theme" %>

<%@ page import="com.liferay.clarity.solution.commerce.product.type.service.plan.web.internal.ServicePlanWebKeys" %><%@
page import="com.liferay.commerce.product.model.CPDefinition" %><%@
page import="com.liferay.expando.kernel.model.ExpandoTableConstants" %><%@
page import="com.liferay.expando.kernel.service.ExpandoValueLocalService" %><%@
page import="com.liferay.portal.kernel.util.GetterUtil" %>

<liferay-frontend:defineObjects />

<liferay-theme:defineObjects />