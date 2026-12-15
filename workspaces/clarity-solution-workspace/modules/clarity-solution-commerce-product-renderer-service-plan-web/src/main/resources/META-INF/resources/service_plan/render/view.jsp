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

long companyId = cpDefinition.getCompanyId();
String className = CPDefinition.class.getName();
long classPK = cpDefinition.getCPDefinitionId();
String defaultValue = null;

String coverageDuration = GetterUtil.getString(expandoValueLocalService.getData(companyId, className, ExpandoTableConstants.DEFAULT_TABLE_NAME, "servicePlan_coverageDuration", classPK, defaultValue));

String gracePeriod = GetterUtil.getString(expandoValueLocalService.getData(companyId, className, ExpandoTableConstants.DEFAULT_TABLE_NAME, "servicePlan_gracePeriod", classPK, defaultValue));

String maxNumberOfClaims = GetterUtil.getString(expandoValueLocalService.getData(companyId, className, ExpandoTableConstants.DEFAULT_TABLE_NAME, "servicePlan_maxNumberOfClaims", classPK, defaultValue));

String maxClaimValue = GetterUtil.getString(expandoValueLocalService.getData(companyId, className, ExpandoTableConstants.DEFAULT_TABLE_NAME, "servicePlan_maxClaimValue", classPK, defaultValue));

String replacementMethod = GetterUtil.getString(expandoValueLocalService.getData(companyId, className, ExpandoTableConstants.DEFAULT_TABLE_NAME, "servicePlan_replacementMethod", classPK, defaultValue));

String underwriter = GetterUtil.getString(expandoValueLocalService.getData(companyId, className, ExpandoTableConstants.DEFAULT_TABLE_NAME, "servicePlan_underwriter", classPK, defaultValue));

String termsUrl = GetterUtil.getString(expandoValueLocalService.getData(companyId, className, ExpandoTableConstants.DEFAULT_TABLE_NAME, "servicePlan_termsUrl", classPK, defaultValue));
%>

<div class="mt-3 service-plan-details" style="overflow: hidden; width: 100%;">
	<table style="border-collapse: collapse; font-size: 14px; table-layout: fixed; width: 100%;">
		<colgroup>
			<col style="width: 45%;" />
			<col style="width: 55%;" />
		</colgroup>

		<tbody>
			<tr style="border-bottom: 1px solid #dee2e6;">
				<th style="font-weight: 500; padding: 8px 4px; vertical-align: top; word-wrap: break-word;"><liferay-ui:message key="coverage-duration" /></th>
				<td style="padding: 8px 4px; vertical-align: top; word-wrap: break-word;"><%= coverageDuration %></td>
			</tr>
			<tr style="border-bottom: 1px solid #dee2e6;">
				<th style="font-weight: 500; padding: 8px 4px; vertical-align: top; word-wrap: break-word;"><liferay-ui:message key="grace-period" /></th>
				<td style="padding: 8px 4px; vertical-align: top; word-wrap: break-word;"><%= gracePeriod %></td>
			</tr>
			<tr style="border-bottom: 1px solid #dee2e6;">
				<th style="font-weight: 500; padding: 8px 4px; vertical-align: top; word-wrap: break-word;"><liferay-ui:message key="max-number-of-claims" /></th>
				<td style="padding: 8px 4px; vertical-align: top; word-wrap: break-word;"><%= maxNumberOfClaims %></td>
			</tr>
			<tr style="border-bottom: 1px solid #dee2e6;">
				<th style="font-weight: 500; padding: 8px 4px; vertical-align: top; word-wrap: break-word;"><liferay-ui:message key="max-claim-value" /></th>
				<td style="padding: 8px 4px; vertical-align: top; word-wrap: break-word;"><%= maxClaimValue %></td>
			</tr>
			<tr style="border-bottom: 1px solid #dee2e6;">
				<th style="font-weight: 500; padding: 8px 4px; vertical-align: top; word-wrap: break-word;"><liferay-ui:message key="replacement-method" /></th>
				<td style="padding: 8px 4px; vertical-align: top; word-wrap: break-word;"><%= replacementMethod %></td>
			</tr>
			<tr style="border-bottom: 1px solid #dee2e6;">
				<th style="font-weight: 500; padding: 8px 4px; vertical-align: top; word-wrap: break-word;"><liferay-ui:message key="underwriter" /></th>
				<td style="padding: 8px 4px; vertical-align: top; word-wrap: break-word;"><%= underwriter %></td>
			</tr>
			<tr>
				<th style="font-weight: 500; padding: 8px 4px; vertical-align: top; word-wrap: break-word;"><liferay-ui:message key="terms-url" /></th>
				<td style="padding: 8px 4px; vertical-align: top; word-wrap: break-word;">
					<c:if test="<%= !termsUrl.isEmpty() %>">
						<a href="<%= termsUrl %>" rel="noopener noreferrer" style="word-break: break-all;" target="_blank">
							<%= termsUrl %>
						</a>
					</c:if>
				</td>
			</tr>
		</tbody>
	</table>
</div>