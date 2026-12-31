/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.workflow.metrics.rest.resource.v1_0.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.counter.kernel.service.CounterLocalService;
import com.liferay.petra.function.UnsafeFunction;
import com.liferay.petra.function.UnsafeTriConsumer;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.DataGuard;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.search.test.rule.SearchTestRule;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.workflow.metrics.model.WorkflowMetricsSLADefinition;
import com.liferay.portal.workflow.metrics.rest.client.dto.v1_0.Node;
import com.liferay.portal.workflow.metrics.rest.client.dto.v1_0.NodeKey;
import com.liferay.portal.workflow.metrics.rest.client.dto.v1_0.Process;
import com.liferay.portal.workflow.metrics.rest.client.dto.v1_0.SLA;
import com.liferay.portal.workflow.metrics.rest.client.dto.v1_0.StartNodeKeys;
import com.liferay.portal.workflow.metrics.rest.client.dto.v1_0.StopNodeKeys;
import com.liferay.portal.workflow.metrics.rest.client.http.HttpInvoker;
import com.liferay.portal.workflow.metrics.rest.client.pagination.Page;
import com.liferay.portal.workflow.metrics.rest.client.pagination.Pagination;
import com.liferay.portal.workflow.metrics.rest.client.resource.v1_0.SLAResource;
import com.liferay.portal.workflow.metrics.rest.resource.v1_0.test.helper.WorkflowMetricsRESTTestHelper;
import com.liferay.portal.workflow.metrics.service.WorkflowMetricsSLADefinitionLocalService;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Ignore;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Rafael Praxedes
 */
@DataGuard(scope = DataGuard.Scope.METHOD)
@RunWith(Arquillian.class)
public class SLAResourceTest extends BaseSLAResourceTestCase {

	@Before
	@Override
	public void setUp() throws Exception {
		super.setUp();

		_process = _workflowMetricsRESTTestHelper.addProcess(
			testGroup.getCompanyId());

		_node = _workflowMetricsRESTTestHelper.addNode(
			testGroup.getCompanyId(), _process.getId(), "1.0");
	}

	@After
	@Override
	public void tearDown() throws Exception {
		super.tearDown();

		if (_node != null) {
			_workflowMetricsRESTTestHelper.deleteNode(
				testGroup.getCompanyId(), _node, _process.getId());
		}

		if (_process != null) {
			_workflowMetricsRESTTestHelper.deleteProcess(
				testGroup.getCompanyId(), _process);
		}

		_deleteSLAs();
	}

	@Override
	@Test
	@TestInfo("LPD-124685")
	public void testDeleteSLA() throws Exception {
		super.testDeleteSLA();

		_testDeleteSLAOfAnotherCompany();
		_testDeleteSLAWithoutPermission();
	}

	@Override
	@Test
	public void testGetProcessSLAsPage() throws Exception {
		super.testGetProcessSLAsPage();

		_testGetProcessSLAsPage(
			WorkflowConstants.STATUS_APPROVED,
			(sla1, sla2, page) -> assertEquals(
				Collections.singletonList(sla1), (List<SLA>)page.getItems()));
		_testGetProcessSLAsPage(
			WorkflowConstants.STATUS_DRAFT,
			(sla1, sla2, page) -> assertEquals(
				Collections.singletonList(sla2), (List<SLA>)page.getItems()));
		_testGetProcessSLAsPage(
			null,
			(sla1, sla2, page) -> assertEquals(
				Arrays.asList(sla2, sla1), (List<SLA>)page.getItems()));
	}

	@Override
	@Test
	@TestInfo("LPD-124685")
	public void testGetSLA() throws Exception {
		super.testGetSLA();

		_testGetSLAOfAnotherCompany();
	}

	@Ignore
	@Override
	@Test
	public void testGraphQLPostProcessSLA() throws Exception {
		super.testGraphQLPostProcessSLA();
	}

	@Override
	@Test
	public void testPostProcessSLA() throws Exception {
		super.testPostProcessSLA();

		_testPostProcessSLAWithoutPermission();
	}

	@Override
	@Test
	@TestInfo("LPD-124685")
	public void testPutSLA() throws Exception {
		super.testPutSLA();

		_testPutSLAOfAnotherCompany();
		_testPutSLAWithoutPermission();
	}

	@Rule
	public SearchTestRule searchTestRule = new SearchTestRule();

	@Override
	protected String[] getAdditionalAssertFieldNames() {
		return new String[] {
			"duration", "name", "processId", "startNodeKeys", "status",
			"stopNodeKeys"
		};
	}

	@Override
	protected SLA randomSLA() throws Exception {
		SLA sla = super.randomSLA();

		sla.setCalendarKey(StringPool.BLANK);
		sla.setProcessId(_process.getId());
		sla.setStartNodeKeys(
			new StartNodeKeys() {
				{
					nodeKeys = new NodeKey[] {
						new NodeKey() {
							{
								executionType = "enter";
								id = String.valueOf(_node.getId());
							}
						}
					};
					status = WorkflowConstants.STATUS_APPROVED;
				}
			});
		sla.setStatus(WorkflowConstants.STATUS_APPROVED);
		sla.setStopNodeKeys(
			new StopNodeKeys() {
				{
					nodeKeys = new NodeKey[] {
						new NodeKey() {
							{
								executionType = "leave";
								id = String.valueOf(_node.getId());
							}
						}
					};
					status = WorkflowConstants.STATUS_APPROVED;
				}
			});

		return sla;
	}

	@Override
	protected SLA testDeleteSLA_addSLA() throws Exception {
		return super.testPostProcessSLA_addSLA(randomSLA());
	}

	@Override
	protected SLA testGetProcessSLAsPage_addSLA(Long processId, SLA sla)
		throws Exception {

		sla = super.testGetProcessSLAsPage_addSLA(processId, sla);

		_slas.add(sla);

		return sla;
	}

	@Override
	protected Map<String, Map<String, String>>
			testGetProcessSLAsPage_getExpectedActions(Long processId)
		throws Exception {

		return Collections.emptyMap();
	}

	@Override
	protected Long testGetProcessSLAsPage_getProcessId() throws Exception {
		return _process.getId();
	}

	@Override
	protected SLA testGetSLA_addSLA() throws Exception {
		SLA sla = super.testPostProcessSLA_addSLA(randomSLA());

		_slas.add(sla);

		return sla;
	}

	@Override
	protected SLA testGraphQLSLA_addSLA() throws Exception {
		return testGetSLA_addSLA();
	}

	@Override
	protected SLA testPostProcessSLA_addSLA(SLA sla) throws Exception {
		sla = super.testPostProcessSLA_addSLA(sla);

		_slas.add(sla);

		return sla;
	}

	@Override
	protected SLA testPutSLA_addSLA() throws Exception {
		SLA sla = super.testPostProcessSLA_addSLA(randomSLA());

		_slas.add(sla);

		return sla;
	}

	private void _assertOtherCompanySLAStatusCode(
			int expectedHttpResponseStatusCode,
			UnsafeFunction<Long, HttpInvoker.HttpResponse, Exception>
				unsafeFunction)
		throws Exception {

		WorkflowMetricsSLADefinition workflowMetricsSLADefinition =
			_workflowMetricsSLADefinitionLocalService.
				createWorkflowMetricsSLADefinition(
					_counterLocalService.increment());

		workflowMetricsSLADefinition.setCompanyId(
			testCompany.getCompanyId() + 1);
		workflowMetricsSLADefinition.setActive(true);
		workflowMetricsSLADefinition.setName(RandomTestUtil.randomString());
		workflowMetricsSLADefinition.setProcessId(_process.getId());
		workflowMetricsSLADefinition.setVersion("1.0");

		workflowMetricsSLADefinition =
			_workflowMetricsSLADefinitionLocalService.
				addWorkflowMetricsSLADefinition(workflowMetricsSLADefinition);

		long workflowMetricsSLADefinitionId =
			workflowMetricsSLADefinition.getWorkflowMetricsSLADefinitionId();

		try {
			assertHttpResponseStatusCode(
				expectedHttpResponseStatusCode,
				unsafeFunction.apply(workflowMetricsSLADefinitionId));

			WorkflowMetricsSLADefinition persistedWorkflowMetricsSLADefinition =
				_workflowMetricsSLADefinitionLocalService.
					getWorkflowMetricsSLADefinition(
						workflowMetricsSLADefinitionId);

			Assert.assertEquals(
				workflowMetricsSLADefinition.getMvccVersion(),
				persistedWorkflowMetricsSLADefinition.getMvccVersion());
		}
		finally {
			_workflowMetricsSLADefinitionLocalService.
				deleteWorkflowMetricsSLADefinition(
					workflowMetricsSLADefinitionId);
		}
	}

	private void _deleteSLAs() throws Exception {
		for (SLA sla : _slas) {
			slaResource.deleteSLA(sla.getId());
		}
	}

	private SLAResource _getUserWithoutPermissionsSLAResource()
		throws Exception {

		String password = RandomTestUtil.randomString();

		User user = UserTestUtil.addUser(testCompany, password);

		return SLAResource.builder(
		).authentication(
			user.getEmailAddress(), password
		).endpoint(
			testCompany.getVirtualHostname(),
			PortalUtil.getPortalServerPort(false), "http"
		).locale(
			LocaleUtil.getDefault()
		).build();
	}

	private void _testDeleteSLAOfAnotherCompany() throws Exception {
		_assertOtherCompanySLAStatusCode(
			403, slaResource::deleteSLAHttpResponse);
	}

	private void _testDeleteSLAWithoutPermission() throws Exception {
		SLA sla = testGetSLA_addSLA();

		SLAResource userSLAResource = _getUserWithoutPermissionsSLAResource();

		assertHttpResponseStatusCode(
			403, userSLAResource.deleteSLAHttpResponse(sla.getId()));

		assertHttpResponseStatusCode(
			200, slaResource.getSLAHttpResponse(sla.getId()));
	}

	private void _testGetProcessSLAsPage(
			Integer status,
			UnsafeTriConsumer<SLA, SLA, Page<SLA>, Exception> unsafeTriConsumer)
		throws Exception {

		_deleteSLAs();

		SLA sla1 = testGetProcessSLAsPage_addSLA(_process.getId(), randomSLA());

		SLA sla2 = testGetProcessSLAsPage_addSLA(_process.getId(), randomSLA());

		sla2.setStatus(WorkflowConstants.STATUS_DRAFT);

		sla2 = slaResource.putSLA(sla2.getId(), sla2);

		Page<SLA> page = slaResource.getProcessSLAsPage(
			_process.getId(), status, Pagination.of(1, 2));

		unsafeTriConsumer.accept(sla1, sla2, page);
	}

	private void _testGetSLAOfAnotherCompany() throws Exception {
		_assertOtherCompanySLAStatusCode(404, slaResource::getSLAHttpResponse);
	}

	private void _testPostProcessSLAWithoutPermission() throws Exception {
		Page<SLA> page = slaResource.getProcessSLAsPage(
			_process.getId(), null, Pagination.of(1, 1));

		long totalCount = page.getTotalCount();

		SLAResource userSLAResource = _getUserWithoutPermissionsSLAResource();

		assertHttpResponseStatusCode(
			403,
			userSLAResource.postProcessSLAHttpResponse(
				_process.getId(), randomSLA()));

		page = slaResource.getProcessSLAsPage(
			_process.getId(), null, Pagination.of(1, 1));

		Assert.assertEquals(totalCount, page.getTotalCount());
	}

	private void _testPutSLAOfAnotherCompany() throws Exception {
		SLA sla = randomSLA();

		_assertOtherCompanySLAStatusCode(
			403, slaId -> slaResource.putSLAHttpResponse(slaId, sla));
	}

	private void _testPutSLAWithoutPermission() throws Exception {
		SLA sla = testPutSLA_addSLA();

		SLAResource userSLAResource = _getUserWithoutPermissionsSLAResource();

		assertHttpResponseStatusCode(
			403, userSLAResource.putSLAHttpResponse(sla.getId(), randomSLA()));

		assertEquals(sla, slaResource.getSLA(sla.getId()));
	}

	@Inject
	private CounterLocalService _counterLocalService;

	private Node _node;
	private Process _process;
	private final List<SLA> _slas = new ArrayList<>();

	@Inject
	private WorkflowMetricsRESTTestHelper _workflowMetricsRESTTestHelper;

	@Inject
	private WorkflowMetricsSLADefinitionLocalService
		_workflowMetricsSLADefinitionLocalService;

}