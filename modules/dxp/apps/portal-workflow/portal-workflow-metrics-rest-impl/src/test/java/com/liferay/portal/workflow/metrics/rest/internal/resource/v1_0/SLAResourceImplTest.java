/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.workflow.metrics.rest.internal.resource.v1_0;

import com.liferay.petra.function.UnsafeRunnable;
import com.liferay.portal.kernel.model.CompanyWrapper;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.Portlet;
import com.liferay.portal.kernel.model.PortletWrapper;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.service.LayoutLocalServiceUtil;
import com.liferay.portal.kernel.service.LayoutLocalServiceWrapper;
import com.liferay.portal.kernel.service.PortletLocalServiceUtil;
import com.liferay.portal.kernel.service.PortletLocalServiceWrapper;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.ProxyUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;
import com.liferay.portal.workflow.metrics.model.WorkflowMetricsSLADefinition;
import com.liferay.portal.workflow.metrics.model.WorkflowMetricsSLADefinitionWrapper;
import com.liferay.portal.workflow.metrics.rest.dto.v1_0.SLA;
import com.liferay.portal.workflow.metrics.service.WorkflowMetricsSLADefinitionLocalServiceWrapper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Objects;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

/**
 * @author Shuyang Zhou
 */
public class SLAResourceImplTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() {
		LayoutLocalServiceUtil.setService(
			new LayoutLocalServiceWrapper(null) {

				@Override
				public Layout fetchLayout(long plid) {
					return null;
				}

			});

		_permissionChecker = PermissionThreadLocal.getPermissionChecker();

		PermissionThreadLocal.setPermissionChecker(
			(PermissionChecker)ProxyUtil.newProxyInstance(
				PermissionChecker.class.getClassLoader(),
				new Class<?>[] {PermissionChecker.class},
				(proxy, method, arguments) -> {
					if (Objects.equals(method.getName(), "getCompanyId")) {
						return _COMPANY_ID;
					}

					if (Objects.equals(
							method.getName(), "getPermissionChecksMap")) {

						return new HashMap<>();
					}

					if (Objects.equals(method.getName(), "getUserId")) {
						return RandomTestUtil.randomLong();
					}

					return true;
				}));

		PortletLocalServiceUtil.setService(
			new PortletLocalServiceWrapper(null) {

				@Override
				public Portlet getPortletById(
					long companyId, String portletId) {

					return new PortletWrapper(null) {

						@Override
						public long getMvccVersion() {
							return 0;
						}

						@Override
						public String getPortletId() {
							return portletId;
						}

						@Override
						public boolean isUndeployedPortlet() {
							return false;
						}

					};
				}

			});

		_slaResourceImpl.setContextCompany(
			new CompanyWrapper(null) {

				@Override
				public long getCompanyId() {
					return _COMPANY_ID;
				}

			});

		ReflectionTestUtil.setFieldValue(
			_slaResourceImpl, "_workflowMetricsSLADefinitionLocalService",
			new WorkflowMetricsSLADefinitionLocalServiceWrapper(null) {

				@Override
				public void deactivateWorkflowMetricsSLADefinition(
					WorkflowMetricsSLADefinition workflowMetricsSLADefinition,
					ServiceContext serviceContext) {

					_slaIds.add(
						workflowMetricsSLADefinition.
							getWorkflowMetricsSLADefinitionId());
				}

				@Override
				public WorkflowMetricsSLADefinition
					getWorkflowMetricsSLADefinition(
						long workflowMetricsSLADefinitionId) {

					return _createWorkflowMetricsSLADefinition(
						workflowMetricsSLADefinitionId);
				}

				@Override
				public WorkflowMetricsSLADefinition
					getWorkflowMetricsSLADefinition(
						long workflowMetricsSLADefinitionId, boolean active) {

					return _createWorkflowMetricsSLADefinition(
						workflowMetricsSLADefinitionId);
				}

				@Override
				public WorkflowMetricsSLADefinition
					updateWorkflowMetricsSLADefinition(
						WorkflowMetricsSLADefinition
							workflowMetricsSLADefinition,
						String calendarKey, String description, long duration,
						String name, String[] pauseNodeKeys,
						String[] startNodeKeys, String[] stopNodeKeys,
						int status, ServiceContext serviceContext) {

					_slaIds.add(
						workflowMetricsSLADefinition.
							getWorkflowMetricsSLADefinitionId());

					return workflowMetricsSLADefinition;
				}

			});
	}

	@After
	public void tearDown() {
		LayoutLocalServiceUtil.setService(null);

		PermissionThreadLocal.setPermissionChecker(_permissionChecker);

		PortletLocalServiceUtil.setService(null);
	}

	@Test
	@TestInfo("LPD-124685")
	public void testDeleteSLA() throws Exception {
		_assertMustHavePermission(
			ActionKeys.DELETE,
			() -> _slaResourceImpl.deleteSLA(_SLA_ID_OF_ANOTHER_COMPANY));

		_slaResourceImpl.deleteSLA(_SLA_ID);

		Assert.assertEquals(Collections.singletonList(_SLA_ID), _slaIds);
	}

	@Test
	@TestInfo("LPD-124685")
	public void testGetSLA() throws Exception {
		_assertMustHavePermission(
			ActionKeys.VIEW,
			() -> _slaResourceImpl.getSLA(_SLA_ID_OF_ANOTHER_COMPANY));

		SLA sla = _slaResourceImpl.getSLA(_SLA_ID);

		Assert.assertEquals(Long.valueOf(_SLA_ID), sla.getId());
	}

	@Test
	@TestInfo("LPD-124685")
	public void testPutSLA() throws Exception {
		SLA sla = new SLA();

		sla.setDuration(RandomTestUtil::randomLong);

		_assertMustHavePermission(
			ActionKeys.UPDATE,
			() -> _slaResourceImpl.putSLA(_SLA_ID_OF_ANOTHER_COMPANY, sla));

		_slaResourceImpl.putSLA(_SLA_ID, sla);

		Assert.assertEquals(Collections.singletonList(_SLA_ID), _slaIds);
	}

	private void _assertMustHavePermission(
			String actionId, UnsafeRunnable<Exception> unsafeRunnable)
		throws Exception {

		try {
			unsafeRunnable.run();

			Assert.fail();
		}
		catch (PrincipalException.MustHavePermission principalException) {
			Assert.assertArrayEquals(
				new String[] {actionId}, principalException.actionId);
			Assert.assertEquals(
				_SLA_ID_OF_ANOTHER_COMPANY, principalException.resourceId);
			Assert.assertEquals(
				WorkflowMetricsSLADefinition.class.getName(),
				principalException.resourceName);
		}
	}

	private WorkflowMetricsSLADefinition _createWorkflowMetricsSLADefinition(
		long slaId) {

		return new WorkflowMetricsSLADefinitionWrapper(null) {

			@Override
			public long getCompanyId() {
				if (slaId == _SLA_ID) {
					return _COMPANY_ID;
				}

				return _COMPANY_ID + 1;
			}

			@Override
			public long getPrimaryKey() {
				return slaId;
			}

			@Override
			public long getWorkflowMetricsSLADefinitionId() {
				return slaId;
			}

		};
	}

	private static final long _COMPANY_ID = RandomTestUtil.randomLong();

	private static final long _SLA_ID = RandomTestUtil.randomLong();

	private static final long _SLA_ID_OF_ANOTHER_COMPANY = _SLA_ID + 1;

	private PermissionChecker _permissionChecker;
	private final List<Long> _slaIds = new ArrayList<>();
	private final SLAResourceImpl _slaResourceImpl = new SLAResourceImpl();

}