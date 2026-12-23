/**
 * SPDX-FileCopyrightText: (c) 2027 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.journal.internal.upgrade.v7_0_1.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.journal.constants.JournalContentPortletKeys;
import com.liferay.journal.constants.JournalFolderConstants;
import com.liferay.journal.model.JournalArticle;
import com.liferay.journal.service.JournalArticleLocalService;
import com.liferay.journal.test.util.JournalTestUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.cache.MultiVMPool;
import com.liferay.portal.kernel.dao.db.DB;
import com.liferay.portal.kernel.dao.db.DBManagerUtil;
import com.liferay.portal.kernel.dao.orm.EntityCache;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.upgrade.UpgradeProcess;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.UnicodeProperties;
import com.liferay.portal.kernel.util.UnicodePropertiesBuilder;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.portal.upgrade.registry.UpgradeStepRegistrator;
import com.liferay.portal.upgrade.test.util.UpgradeTestUtil;
import com.liferay.site.navigation.model.SiteNavigationMenu;
import com.liferay.site.navigation.model.SiteNavigationMenuItem;
import com.liferay.site.navigation.service.SiteNavigationMenuItemLocalService;
import com.liferay.site.navigation.service.SiteNavigationMenuLocalService;

import jakarta.portlet.PortletPreferences;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Mariano Álvaro Sáiz
 */
@RunWith(Arquillian.class)
public class JournalArticleExternalReferenceCodeUpgradeProcessTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Test
	@TestInfo("LPD-123236")
	public void testUpgrade() throws Exception {
		_testUpgradeLiveGroup();
		_testUpgradeSharedResourcePrimKey();
		_testUpgradeStagingGroup();
		_testUpgradeWithoutRemoteStaging();
	}

	private JournalArticle _addJournalArticle(Group group) throws Exception {
		JournalArticle journalArticle = JournalTestUtil.addArticle(
			group.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID);

		return _updateExternalReferenceCode(
			journalArticle.getArticleId(), journalArticle);
	}

	private Group _addLiveGroup() throws Exception {
		Group group = GroupTestUtil.addGroup();

		_groupLocalService.enableStaging(group.getGroupId());

		return group;
	}

	private void _assertExternalReferenceCode(
			String externalReferenceCode, JournalArticle journalArticle)
		throws Exception {

		journalArticle = _journalArticleLocalService.getJournalArticle(
			journalArticle.getId());

		Assert.assertEquals(
			externalReferenceCode, journalArticle.getExternalReferenceCode());
	}

	private void _runUpgrade() throws Exception {
		UpgradeProcess upgradeProcess = UpgradeTestUtil.getUpgradeStep(
			_upgradeStepRegistrator,
			"com.liferay.journal.internal.upgrade.v7_0_1." +
				"JournalArticleExternalReferenceCodeUpgradeProcess");

		upgradeProcess.upgrade();

		_entityCache.clearCache();
		_multiVMPool.clear();
	}

	private void _testReferences(
			String expectedExternalReferenceCode, String externalReferenceCode,
			Group group, String groupExternalReferenceCode)
		throws Exception {

		Layout layout = LayoutTestUtil.addTypePortletLayout(group);

		String portletId = LayoutTestUtil.addPortletToLayout(
			layout, JournalContentPortletKeys.JOURNAL_CONTENT,
			HashMapBuilder.put(
				"articleExternalReferenceCode",
				new String[] {externalReferenceCode}
			).put(
				"groupExternalReferenceCode",
				new String[] {groupExternalReferenceCode}
			).build());

		SiteNavigationMenu siteNavigationMenu =
			_siteNavigationMenuLocalService.addSiteNavigationMenu(
				null, TestPropsValues.getUserId(), group.getGroupId(),
				RandomTestUtil.randomString(),
				ServiceContextTestUtil.getServiceContext(group.getGroupId()));

		SiteNavigationMenuItem siteNavigationMenuItem =
			_siteNavigationMenuItemLocalService.addSiteNavigationMenuItem(
				null, TestPropsValues.getUserId(), group.getGroupId(),
				siteNavigationMenu.getSiteNavigationMenuId(), 0,
				JournalArticle.class.getName(),
				UnicodePropertiesBuilder.create(
					true
				).put(
					"externalReferenceCode", externalReferenceCode
				).put(
					"scopeExternalReferenceCode", groupExternalReferenceCode
				).buildString(),
				ServiceContextTestUtil.getServiceContext(group.getGroupId()));

		_runUpgrade();

		PortletPreferences portletPreferences =
			LayoutTestUtil.getPortletPreferences(layout, portletId);

		Assert.assertEquals(
			expectedExternalReferenceCode,
			portletPreferences.getValue("articleExternalReferenceCode", null));

		siteNavigationMenuItem =
			_siteNavigationMenuItemLocalService.getSiteNavigationMenuItem(
				siteNavigationMenuItem.getSiteNavigationMenuItemId());

		UnicodeProperties unicodeProperties = UnicodePropertiesBuilder.fastLoad(
			siteNavigationMenuItem.getTypeSettings()
		).build();

		Assert.assertEquals(
			expectedExternalReferenceCode,
			unicodeProperties.get("externalReferenceCode"));
	}

	private void _testUpgradeLiveGroup() throws Exception {
		Group group = _addLiveGroup();

		JournalArticle journalArticle1 = _addJournalArticle(group);
		JournalArticle journalArticle2 = JournalTestUtil.addArticle(
			group.getGroupId(),
			JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID);

		_testReferences(
			journalArticle1.getArticleResourceUuid(),
			journalArticle1.getArticleId(), group, null);

		_assertExternalReferenceCode(
			journalArticle1.getArticleResourceUuid(), journalArticle1);
		_assertExternalReferenceCode(
			journalArticle2.getExternalReferenceCode(), journalArticle2);
	}

	private void _testUpgradeSharedResourcePrimKey() throws Exception {
		Group group = _addLiveGroup();

		JournalArticle journalArticle1 = _addJournalArticle(group);
		JournalArticle journalArticle2 = _addJournalArticle(group);

		_updateResourcePrimKey(
			journalArticle2, journalArticle1.getResourcePrimKey());

		try {
			_runUpgrade();

			_assertExternalReferenceCode(
				journalArticle1.getArticleResourceUuid(), journalArticle1);
			_assertExternalReferenceCode(
				journalArticle2.getArticleId(), journalArticle2);
		}
		finally {
			_updateResourcePrimKey(
				journalArticle2, journalArticle2.getResourcePrimKey());
		}
	}

	private void _testUpgradeStagingGroup() throws Exception {
		Group group = GroupTestUtil.addGroup();

		String typeSettings = group.getTypeSettings();

		group = _groupLocalService.updateGroup(
			group.getGroupId(),
			UnicodePropertiesBuilder.create(
				true
			).put(
				"staged", "true"
			).put(
				"stagedRemotely", "true"
			).buildString());

		try {
			JournalArticle journalArticle = _addJournalArticle(group);

			_testReferences(
				journalArticle.getArticleResourceUuid(),
				journalArticle.getArticleId(), GroupTestUtil.addGroup(),
				group.getExternalReferenceCode());

			_assertExternalReferenceCode(
				journalArticle.getArticleResourceUuid(), journalArticle);
		}
		finally {
			_groupLocalService.updateGroup(group.getGroupId(), typeSettings);
		}
	}

	private void _testUpgradeWithoutRemoteStaging() throws Exception {
		Group group = GroupTestUtil.addGroup();

		JournalArticle journalArticle = _addJournalArticle(group);

		_testReferences(
			journalArticle.getArticleId(), journalArticle.getArticleId(), group,
			null);

		_assertExternalReferenceCode(
			journalArticle.getArticleId(), journalArticle);
	}

	private JournalArticle _updateExternalReferenceCode(
		String externalReferenceCode, JournalArticle journalArticle) {

		journalArticle.setExternalReferenceCode(externalReferenceCode);

		return _journalArticleLocalService.updateJournalArticle(journalArticle);
	}

	private void _updateResourcePrimKey(
			JournalArticle journalArticle, long resourcePrimKey)
		throws Exception {

		DB db = DBManagerUtil.getDB();

		db.runSQL(
			StringBundler.concat(
				"update JournalArticle set resourcePrimKey = ", resourcePrimKey,
				" where id_ = ", journalArticle.getId()));

		_entityCache.clearCache();
		_multiVMPool.clear();
	}

	@Inject
	private EntityCache _entityCache;

	@Inject
	private GroupLocalService _groupLocalService;

	@Inject
	private JournalArticleLocalService _journalArticleLocalService;

	@Inject
	private MultiVMPool _multiVMPool;

	@Inject
	private SiteNavigationMenuItemLocalService
		_siteNavigationMenuItemLocalService;

	@Inject
	private SiteNavigationMenuLocalService _siteNavigationMenuLocalService;

	@Inject(
		filter = "(&(component.name=com.liferay.journal.internal.upgrade.registry.JournalServiceUpgradeStepRegistrator))"
	)
	private UpgradeStepRegistrator _upgradeStepRegistrator;

}