/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.headless.admin.fragment.internal.exportimport.data.handler.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.document.library.kernel.service.DLAppLocalService;
import com.liferay.exportimport.kernel.lar.ExportImportDateUtil;
import com.liferay.exportimport.kernel.lar.ManifestSummary;
import com.liferay.exportimport.kernel.lar.PortletDataContext;
import com.liferay.exportimport.kernel.lar.PortletDataContextFactoryUtil;
import com.liferay.exportimport.test.util.exportimport.data.handler.BaseSiteBatchEnginePortletDataHandlerTestCase;
import com.liferay.fragment.constants.FragmentConstants;
import com.liferay.fragment.model.FragmentCollection;
import com.liferay.fragment.service.FragmentCollectionLocalService;
import com.liferay.fragment.service.FragmentEntryLocalService;
import com.liferay.headless.admin.fragment.dto.v1_0.Fragment;
import com.liferay.headless.admin.fragment.dto.v1_0.FragmentSet;
import com.liferay.headless.admin.fragment.dto.v1_0.ResourceFile;
import com.liferay.headless.admin.fragment.dto.v1_0.ResourceFolder;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.repository.model.Folder;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.ContentTypes;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.UnicodeProperties;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import java.util.Date;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Rubén Pulido
 */
@RunWith(Arquillian.class)
public class FragmentSetSiteBatchEnginePortletDataHandlerTest
	extends BaseSiteBatchEnginePortletDataHandlerTestCase {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Override
	@Test
	@TestInfo("LPD-110851")
	public void testExportImportData() throws Exception {
		String externalReferenceCode = StringUtil.toLowerCase(
			RandomTestUtil.randomString());
		Group group = getGroup();

		addEntry(externalReferenceCode, group.getGroupId());

		super.testExportImportData();

		FragmentCollection fragmentCollection = _getFragmentCollection(
			externalReferenceCode, group.getGroupId());

		Group targetGroup = getTargetGroup();

		FragmentCollection targetFragmentCollection = _getFragmentCollection(
			externalReferenceCode, targetGroup.getGroupId());

		Assert.assertEquals(
			fragmentCollection.getFragmentCollectionKey(),
			targetFragmentCollection.getFragmentCollectionKey());
		Assert.assertEquals(
			fragmentCollection.getName(), targetFragmentCollection.getName());
	}

	@Override
	@Test
	@TestInfo({"LPD-122241", "LPD-123121"})
	public void testPrepareManifestSummary() throws Exception {
		super.testPrepareManifestSummary();

		_testPrepareManifestSummaryWithMarketplaceContent(
			1, 1, 0, 0, getGroup());

		Group liveGroup = getTargetGroup();

		GroupTestUtil.enableLocalStaging(liveGroup);

		_testPrepareManifestSummaryWithMarketplaceContent(
			2, 3, 1, 1,
			_groupLocalService.fetchStagingGroup(liveGroup.getGroupId()));

		_group = GroupTestUtil.addGroup();

		UnicodeProperties typeSettingsUnicodeProperties =
			_group.getTypeSettingsProperties();

		typeSettingsUnicodeProperties.setProperty(
			"stagedRemotely", Boolean.TRUE.toString());

		_testPrepareManifestSummaryWithMarketplaceContent(
			2, 3, 1, 1,
			_groupLocalService.updateGroup(
				_group.getGroupId(), typeSettingsUnicodeProperties.toString()));
	}

	@Override
	protected void addEntry(String externalReferenceCode, long groupId)
		throws Exception {

		_fragmentCollectionLocalService.addFragmentCollection(
			externalReferenceCode, TestPropsValues.getUserId(), groupId,
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), false,
			ServiceContextTestUtil.getServiceContext(
				groupId, TestPropsValues.getUserId()));
	}

	@Override
	protected void deleteEntry(String externalReferenceCode, long groupId)
		throws Exception {

		_fragmentCollectionLocalService.deleteFragmentCollection(
			_getFragmentCollection(externalReferenceCode, groupId));
	}

	@Override
	protected long getCreatorUserId(String externalReferenceCode, long groupId)
		throws Exception {

		FragmentCollection fragmentCollection = _getFragmentCollection(
			externalReferenceCode, groupId);

		return fragmentCollection.getUserId();
	}

	@Override
	protected String getEntityClassName() {
		return FragmentSet.class.getName();
	}

	@Override
	protected long getPrimaryKey(String externalReferenceCode, long groupId)
		throws Exception {

		FragmentCollection fragmentCollection = _getFragmentCollection(
			externalReferenceCode, groupId);

		return fragmentCollection.getFragmentCollectionId();
	}

	@Override
	protected boolean hasEntry(String externalReferenceCode, long groupId) {
		FragmentCollection fragmentCollection =
			_fragmentCollectionLocalService.
				fetchFragmentCollectionByExternalReferenceCode(
					externalReferenceCode, groupId);

		if (fragmentCollection == null) {
			return false;
		}

		return true;
	}

	@Override
	protected boolean supportsComments() {
		return false;
	}

	@Override
	protected boolean supportsEmptyEntries() {
		return false;
	}

	@Override
	protected boolean supportsPermissions() {
		return false;
	}

	@Override
	protected void updateCreatorUserId(
			String externalReferenceCode, long groupId, long userId)
		throws Exception {

		FragmentCollection fragmentCollection = _getFragmentCollection(
			externalReferenceCode, groupId);

		fragmentCollection.setUserId(userId);

		_fragmentCollectionLocalService.updateFragmentCollection(
			fragmentCollection);
	}

	@Override
	protected void updateEntry(String externalReferenceCode, long groupId)
		throws Exception {

		FragmentCollection fragmentCollection = _getFragmentCollection(
			externalReferenceCode, groupId);

		_fragmentCollectionLocalService.updateFragmentCollection(
			fragmentCollection.getFragmentCollectionId(),
			RandomTestUtil.randomString(), RandomTestUtil.randomString());
	}

	@Override
	protected void updateModifiedDate(
			String externalReferenceCode, long groupId, Date modifiedDate)
		throws Exception {

		FragmentCollection fragmentCollection = _getFragmentCollection(
			externalReferenceCode, groupId);

		fragmentCollection.setModifiedDate(modifiedDate);

		_fragmentCollectionLocalService.updateFragmentCollection(
			fragmentCollection);
	}

	private FragmentCollection _addFragmentCollection(
			Group group, boolean marketplace, ServiceContext serviceContext)
		throws Exception {

		return _fragmentCollectionLocalService.addFragmentCollection(
			null, TestPropsValues.getUserId(), group.getGroupId(),
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), marketplace, serviceContext);
	}

	private void _addFragmentEntry(
			FragmentCollection fragmentCollection, boolean marketplace,
			ServiceContext serviceContext)
		throws Exception {

		_fragmentEntryLocalService.addFragmentEntry(
			null, TestPropsValues.getUserId(), fragmentCollection.getGroupId(),
			fragmentCollection.getFragmentCollectionId(), null,
			RandomTestUtil.randomString(), StringPool.BLANK,
			RandomTestUtil.randomString(), StringPool.BLANK, false,
			StringPool.BLANK, null, 0, marketplace, false,
			FragmentConstants.TYPE_COMPONENT, null,
			WorkflowConstants.STATUS_APPROVED, serviceContext);
	}

	private FragmentCollection _getFragmentCollection(
			String externalReferenceCode, long groupId)
		throws Exception {

		return _fragmentCollectionLocalService.
			getFragmentCollectionByExternalReferenceCode(
				externalReferenceCode, groupId);
	}

	private void _testPrepareManifestSummaryWithMarketplaceContent(
			int expectedFragmentSetsCount, int expectedFragmentsCount,
			int expectedResourceFilesCount, int expectedResourceFoldersCount,
			Group group)
		throws Exception {

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(
				group.getGroupId(), TestPropsValues.getUserId());

		FragmentCollection fragmentCollection = _addFragmentCollection(
			group, false, serviceContext);

		_addFragmentEntry(fragmentCollection, false, serviceContext);
		_addFragmentEntry(fragmentCollection, true, serviceContext);

		FragmentCollection marketplaceFragmentCollection =
			_addFragmentCollection(group, true, serviceContext);

		_addFragmentEntry(marketplaceFragmentCollection, true, serviceContext);

		Folder folder = _dlAppLocalService.getFolder(
			marketplaceFragmentCollection.getResourcesFolderId(true));

		String fileName = RandomTestUtil.randomString() + ".png";

		_dlAppLocalService.addFileEntry(
			null, TestPropsValues.getUserId(), folder.getRepositoryId(),
			folder.getFolderId(), fileName, ContentTypes.IMAGE_PNG, fileName,
			StringPool.BLANK, StringPool.BLANK, StringPool.BLANK,
			RandomTestUtil.randomBytes(), null, null, null, serviceContext);

		_dlAppLocalService.addFolder(
			null, TestPropsValues.getUserId(), folder.getRepositoryId(),
			folder.getFolderId(), RandomTestUtil.randomString(),
			StringPool.BLANK, serviceContext);

		PortletDataContext portletDataContext =
			PortletDataContextFactoryUtil.createPreparePortletDataContext(
				group.getCompanyId(), group.getGroupId(),
				ExportImportDateUtil.RANGE_ALL, null, null);

		portletDataHandler.prepareManifestSummary(portletDataContext);

		ManifestSummary manifestSummary =
			portletDataContext.getManifestSummary();

		Assert.assertEquals(
			expectedFragmentsCount,
			manifestSummary.getModelAdditionCount(Fragment.class.getName()));
		Assert.assertEquals(
			expectedFragmentSetsCount,
			manifestSummary.getModelAdditionCount(FragmentSet.class.getName()));
		Assert.assertEquals(
			expectedResourceFilesCount,
			manifestSummary.getModelAdditionCount(
				ResourceFile.class.getName()));
		Assert.assertEquals(
			expectedResourceFoldersCount,
			manifestSummary.getModelAdditionCount(
				ResourceFolder.class.getName()));
	}

	@Inject
	private DLAppLocalService _dlAppLocalService;

	@Inject
	private FragmentCollectionLocalService _fragmentCollectionLocalService;

	@Inject
	private FragmentEntryLocalService _fragmentEntryLocalService;

	@DeleteAfterTestRun
	private Group _group;

	@Inject
	private GroupLocalService _groupLocalService;

}