/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.change.tracking.rest.resource.v1_0.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.change.tracking.model.CTCollection;
import com.liferay.change.tracking.model.CTPreferences;
import com.liferay.change.tracking.rest.client.dto.v1_0.CTProcess;
import com.liferay.change.tracking.rest.client.pagination.Page;
import com.liferay.change.tracking.rest.client.pagination.Pagination;
import com.liferay.change.tracking.rest.client.resource.v1_0.CTProcessResource;
import com.liferay.change.tracking.service.CTCollectionLocalService;
import com.liferay.change.tracking.service.CTPreferencesLocalService;
import com.liferay.change.tracking.service.CTProcessLocalService;
import com.liferay.dynamic.data.mapping.test.util.DDMStructureTestUtil;
import com.liferay.journal.model.JournalArticle;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.portal.kernel.change.tracking.CTCollectionThreadLocal;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.Inject;

import jakarta.ws.rs.core.Response;

import java.util.List;

import org.junit.After;
import org.junit.Before;
import org.junit.Ignore;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Pei-Jung Lan
 */
@RunWith(Arquillian.class)
public class CTProcessResourceTest extends BaseCTProcessResourceTestCase {

	@Before
	@Override
	public void setUp() throws Exception {
		super.setUp();

		_ctCollectionIds = TransformUtil.transform(
			_ctCollectionLocalService.getCTCollections(
				QueryUtil.ALL_POS, QueryUtil.ALL_POS),
			CTCollection::getCtCollectionId);
		_ctProcessIds = TransformUtil.transform(
			_ctProcessLocalService.getCTProcesses(
				QueryUtil.ALL_POS, QueryUtil.ALL_POS),
			com.liferay.change.tracking.model.CTProcess::getCtProcessId);

		String password = RandomTestUtil.randomString();

		_user = UserTestUtil.addUser(testCompany, password);

		_userCTProcessResource = CTProcessResource.builder(
		).authentication(
			_user.getEmailAddress(), password
		).endpoint(
			testCompany.getVirtualHostname(),
			PortalUtil.getPortalServerPort(false), "http"
		).locale(
			LocaleUtil.getDefault()
		).build();
	}

	@After
	@Override
	public void tearDown() throws Exception {
		CTPreferences ctPreferences =
			_ctPreferencesLocalService.fetchCTPreferences(
				TestPropsValues.getCompanyId(), TestPropsValues.getUserId());

		if (ctPreferences != null) {
			_ctPreferencesLocalService.deleteCTPreferences(ctPreferences);
		}

		for (com.liferay.change.tracking.model.CTProcess ctProcess :
				_ctProcessLocalService.getCTProcesses(
					QueryUtil.ALL_POS, QueryUtil.ALL_POS)) {

			if (_ctProcessIds.contains(ctProcess.getCtProcessId())) {
				continue;
			}

			_ctProcessLocalService.deleteCTProcess(ctProcess);
		}

		for (CTCollection ctCollection :
				_ctCollectionLocalService.getCTCollections(
					QueryUtil.ALL_POS, QueryUtil.ALL_POS)) {

			if (_ctCollectionIds.contains(ctCollection.getCtCollectionId())) {
				continue;
			}

			_ctCollectionLocalService.deleteCTCollection(ctCollection);
		}

		super.tearDown();
	}

	@Ignore
	@Override
	@Test
	public void testBatchEngineDeleteImportTask() throws Exception {
		super.testBatchEngineDeleteImportTask();
	}

	@Ignore
	@Override
	@Test
	public void testDeleteCTProcessBatch() throws Exception {
		super.testDeleteCTProcessBatch();
	}

	@Override
	@Test
	public void testGetCTProcess() throws Exception {
		super.testGetCTProcess();

		_testGetCTProcessWithoutPermission();
	}

	@Override
	@Test
	public void testGetCTProcessesPage() throws Exception {
		super.testGetCTProcessesPage();

		_addCTProcess();
		_addCTProcess();

		Page<CTProcess> descPage = ctProcessResource.getCTProcessesPage(
			null, null, null, Pagination.of(1, 10), "datePublished:desc");
		Page<CTProcess> page = ctProcessResource.getCTProcessesPage(
			null, null, null, Pagination.of(1, 10), null);

		assertEquals(
			(List<CTProcess>)descPage.getItems(),
			(List<CTProcess>)page.getItems());
	}

	@Override
	protected String[] getAdditionalAssertFieldNames() {
		return new String[] {"description", "name"};
	}

	@Override
	protected String[] getIgnoredEntityFieldNames() {
		return new String[] {"description", "ownerName", "status"};
	}

	@Override
	protected CTProcess testDeleteCTProcess_addCTProcess() throws Exception {
		return _addCTProcess();
	}

	@Override
	protected CTProcess testGetCTProcess_addCTProcess() throws Exception {
		return _addCTProcess();
	}

	@Override
	protected CTProcess testGetCTProcessesPage_addCTProcess(CTProcess ctProcess)
		throws Exception {

		CTProcess postCTProcess = _addCTProcess(
			ctProcess.getName(), ctProcess.getDescription());

		com.liferay.change.tracking.model.CTProcess serviceBuilderCTProcess =
			_ctProcessLocalService.getCTProcess(postCTProcess.getId());

		serviceBuilderCTProcess.setCreateDate(ctProcess.getDatePublished());

		_ctProcessLocalService.updateCTProcess(serviceBuilderCTProcess);

		return ctProcessResource.getCTProcess(
			serviceBuilderCTProcess.getCtProcessId());
	}

	@Override
	protected CTProcess testGraphQLCTProcess_addCTProcess() throws Exception {
		return _addCTProcess();
	}

	@Override
	protected CTProcess testPostCTProcessRevert_addCTProcess()
		throws Exception {

		CTProcess ctProcess = _addCTProcess();

		com.liferay.change.tracking.model.CTProcess serviceBuilderCTProcess =
			_ctProcessLocalService.getCTProcess(ctProcess.getId());

		CTCollection ctCollection = _ctCollectionLocalService.getCTCollection(
			serviceBuilderCTProcess.getCtCollectionId());

		ctCollection.setStatus(WorkflowConstants.STATUS_APPROVED);

		_ctCollectionLocalService.updateCTCollection(ctCollection);

		return ctProcess;
	}

	private CTProcess _addCTProcess() throws Exception {
		return _addCTProcess(
			RandomTestUtil.randomString(), RandomTestUtil.randomString());
	}

	private CTProcess _addCTProcess(String name, String description)
		throws Exception {

		return _addCTProcess(name, description, TestPropsValues.getUserId());
	}

	private CTProcess _addCTProcess(
			String name, String description, long userId)
		throws Exception {

		CTCollection ctCollection = _ctCollectionLocalService.addCTCollection(
			null, TestPropsValues.getCompanyId(), userId, 0, name, description);

		try (SafeCloseable safeCloseable =
				CTCollectionThreadLocal.setCTCollectionIdWithSafeCloseable(
					ctCollection.getCtCollectionId())) {

			DDMStructureTestUtil.addStructure(
				TestPropsValues.getGroupId(), JournalArticle.class.getName());
		}

		com.liferay.change.tracking.model.CTProcess serviceBuilderCTProcess =
			_ctProcessLocalService.addCTProcess(
				TestPropsValues.getUserId(), ctCollection.getCtCollectionId());

		return ctProcessResource.getCTProcess(
			serviceBuilderCTProcess.getCtProcessId());
	}

	private void _testGetCTProcessWithoutPermission() throws Exception {
		CTProcess ctProcess1 = _addCTProcess();

		assertHttpResponseStatusCode(
			Response.Status.NOT_FOUND.getStatusCode(),
			_userCTProcessResource.getCTProcessHttpResponse(
				ctProcess1.getId()));

		CTProcess ctProcess2 = _addCTProcess(
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			_user.getUserId());

		assertEquals(
			ctProcess2,
			_userCTProcessResource.getCTProcess(ctProcess2.getId()));
	}

	private List<Long> _ctCollectionIds;

	@Inject
	private CTCollectionLocalService _ctCollectionLocalService;

	@Inject
	private CTPreferencesLocalService _ctPreferencesLocalService;

	private List<Long> _ctProcessIds;

	@Inject
	private CTProcessLocalService _ctProcessLocalService;

	private User _user;
	private CTProcessResource _userCTProcessResource;

}