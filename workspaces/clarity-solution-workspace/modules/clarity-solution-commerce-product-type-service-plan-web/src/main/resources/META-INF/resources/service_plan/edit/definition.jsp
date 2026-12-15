<%--
/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */
--%>

<%@ include file="/init.jsp" %>

<%
CPDefinition cpDefinition = (CPDefinition)request.getAttribute(ServicePlanWebKeys.CP_DEFINITION);

ExpandoValueLocalService expandoValueLocalService = (ExpandoValueLocalService)request.getAttribute("expandoValueLocalService");

String defaultValue = null;
%>

<portlet:actionURL name="/cp_definitions/edit_cp_definition_service_plan" var="editServicePlanURL">
	<portlet:param name="cpDefinitionId" value="<%= String.valueOf(cpDefinition.getCPDefinitionId()) %>" />
</portlet:actionURL>

<aui:form action="<%= editServicePlanURL %>" method="post" name="fm">
	<aui:input name="cpDefinitionId" type="hidden" value="<%= cpDefinition.getCPDefinitionId() %>" />

	<div class="sheet">
		<div class="panel-group panel-group-flush">
			<aui:fieldset label="service-plan-settings">
				<aui:select label="coverage-duration" name="coverageDuration" value='<%= GetterUtil.getString(expandoValueLocalService.getData(themeDisplay.getCompanyId(), CPDefinition.class.getName(), ExpandoTableConstants.DEFAULT_TABLE_NAME, "servicePlan_coverageDuration", cpDefinition.getCPDefinitionId(), defaultValue)) %>'>
					<aui:option label="12 months" value="12 months" />
					<aui:option label="24 months" value="24 months" />
					<aui:option label="36 months" value="36 months" />
					<aui:option label="Custom" value="Custom" />
				</aui:select>

				<aui:input label="grace-period" name="gracePeriod" type="number" value='<%= GetterUtil.getString(expandoValueLocalService.getData(themeDisplay.getCompanyId(), CPDefinition.class.getName(), ExpandoTableConstants.DEFAULT_TABLE_NAME, "servicePlan_gracePeriod", cpDefinition.getCPDefinitionId(), defaultValue)) %>'>
					<aui:validator name="digits" />
					<aui:validator name="min">0</aui:validator>
				</aui:input>

				<aui:input label="max-number-of-claims" name="maxNumberOfClaims" type="text" value='<%= GetterUtil.getString(expandoValueLocalService.getData(themeDisplay.getCompanyId(), CPDefinition.class.getName(), ExpandoTableConstants.DEFAULT_TABLE_NAME, "servicePlan_maxNumberOfClaims", cpDefinition.getCPDefinitionId(), defaultValue)) %>'>
					<aui:validator name="digits" />
					<aui:validator name="min">0</aui:validator>
				</aui:input>

				<aui:input label="max-claim-value" name="maxClaimValue" step="0.01" type="number" value='<%= GetterUtil.getString(expandoValueLocalService.getData(themeDisplay.getCompanyId(), CPDefinition.class.getName(), ExpandoTableConstants.DEFAULT_TABLE_NAME, "servicePlan_maxClaimValue", cpDefinition.getCPDefinitionId(), defaultValue)) %>' />

				<aui:select label="replacement-method" name="replacementMethod" value='<%= GetterUtil.getString(expandoValueLocalService.getData(themeDisplay.getCompanyId(), CPDefinition.class.getName(), ExpandoTableConstants.DEFAULT_TABLE_NAME, "servicePlan_replacementMethod", cpDefinition.getCPDefinitionId(), defaultValue)) %>'>
					<aui:option label="Repair" value="Repair" />
					<aui:option label="Repair or Replace" value="Repair or Replace" />
					<aui:option label="Replace" value="Replace" />
				</aui:select>

				<aui:input label="underwriter" name="underwriter" type="text" value='<%= GetterUtil.getString(expandoValueLocalService.getData(themeDisplay.getCompanyId(), CPDefinition.class.getName(), ExpandoTableConstants.DEFAULT_TABLE_NAME, "servicePlan_underwriter", cpDefinition.getCPDefinitionId(), defaultValue)) %>' />

				<aui:input label="terms-url" name="termsUrl" type="text" value='<%= GetterUtil.getString(expandoValueLocalService.getData(themeDisplay.getCompanyId(), CPDefinition.class.getName(), ExpandoTableConstants.DEFAULT_TABLE_NAME, "servicePlan_termsUrl", cpDefinition.getCPDefinitionId(), defaultValue)) %>' />
			</aui:fieldset>
		</div>
	</div>
</aui:form>