<%--
/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */
--%>

<%@ taglib uri="jakarta.tags.core" prefix="c" %>

<%@ taglib uri="http://liferay.com/tld/theme" prefix="liferay-theme" %><%@
taglib uri="http://liferay.com/tld/ui" prefix="liferay-ui" %>

<%@ page import="com.liferay.clarity.solution.commerce.product.renderer.service.plan.web.internal.ServicePlanWebKeys" %><%@
page import="com.liferay.commerce.product.model.CPDefinition" %><%@
page import="com.liferay.expando.kernel.model.ExpandoTableConstants" %><%@
page import="com.liferay.expando.kernel.service.ExpandoValueLocalService" %><%@
page import="com.liferay.portal.kernel.util.GetterUtil" %>

<liferay-theme:defineObjects />