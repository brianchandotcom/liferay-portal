/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.mcp.server.rest.internal.upgrade.registry.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.mcp.server.rest.test.util.MCPServerTestUtil;
import com.liferay.object.constants.ObjectEntryFolderConstants;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.object.service.ObjectEntryLocalService;
import com.liferay.object.service.ObjectFieldLocalService;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.cache.CacheRegistryUtil;
import com.liferay.portal.kernel.model.Release;
import com.liferay.portal.kernel.service.ReleaseLocalService;
import com.liferay.portal.kernel.service.persistence.ReleaseUtil;
import com.liferay.portal.kernel.test.AssertUtils;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DataGuard;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.upgrade.UpgradeProcess;
import com.liferay.portal.kernel.upgrade.util.UpgradeModules;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.version.Version;
import com.liferay.portal.test.log.LogCapture;
import com.liferay.portal.test.log.LoggerTestUtil;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.FeatureFlags;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.portal.upgrade.PortalUpgradeProcess;
import com.liferay.portal.upgrade.registry.UpgradeStepRegistrator;
import com.liferay.portal.upgrade.test.util.UpgradeTestUtil;

import java.io.Serializable;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.SortedMap;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Alejandro Tardín
 */
@DataGuard(scope = DataGuard.Scope.NONE)
@FeatureFlags(featureFlags = @FeatureFlag("LPD-63311"))
@RunWith(Arquillian.class)
public class MCPServerRestUpgradeStepRegistratorTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_release = _releaseLocalService.fetchRelease(_BUNDLE_SYMBOLIC_NAME);

		_deleteObjectDefinitions();

		MCPServerTestUtil.processBatchEngineUnits("batch");
		MCPServerTestUtil.processBatchEngineUnits("profile");

		_addObjectEntry(
			"L_MCP_SERVER_DEFAULT_PROFILE", RandomTestUtil.randomString(),
			"L_MCP_SERVER_PROFILE",
			HashMapBuilder.<String, Serializable>put(
				"tools",
				StringBundler.concat(
					"mcp-server-v1.0 getToolSetsPage\nmcp-server-v1.0 ",
					"getToolSetToolSetNameToolSummariesPage\n",
					"mcp-server-v1.0 getToolSetToolSetNameTool\n",
					"mcp-server-v1.0 postToolSetToolSetNameToolInvoke")
			).build());
		_addObjectEntry(
			"L_TEST_MCP_SERVER_PROMPT", "My Prompt", "L_MCP_SERVER_PROMPT",
			HashMapBuilder.<String, Serializable>put(
				"prompt", RandomTestUtil.randomString()
			).build());
	}

	@After
	public void tearDown() throws Exception {
		Release release = _releaseLocalService.fetchRelease(
			_BUNDLE_SYMBOLIC_NAME);

		if (release != null) {
			_releaseLocalService.deleteRelease(release);
		}

		_releaseLocalService.addRelease(_release);

		_deleteObjectDefinitions();

		MCPServerTestUtil.processBatchEngineUnits();
	}

	@Test
	public void testRegisterFrom2026Q3() throws Exception {
		_releaseLocalService.deleteRelease(_release.getReleaseId());

		_upgradeModules();

		Release release = _releaseLocalService.fetchRelease(
			_BUNDLE_SYMBOLIC_NAME);

		Assert.assertEquals("0.0.1", release.getSchemaVersion());

		_upgrade(
			"1.0.0", "1.1.0", "1.2.0", "1.3.0", "1.4.0", "1.5.0", "1.5.1",
			"1.5.2", "1.6.0");

		_assertUpgrade();

		MCPServerTestUtil.processBatchEngineUnits();

		_assertUpgrade();
	}

	@Test
	public void testRegisterFrom2026Q4() throws Exception {
		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				"com.liferay.batch.engine.internal." +
					"BatchEngineImportTaskExecutorImpl",
				LoggerTestUtil.ERROR)) {

			Exception exception = Assert.assertThrows(
				Exception.class,
				() -> MCPServerTestUtil.processBatchEngineUnits("2026.q4"));

			String message = exception.getMessage();

			Assert.assertTrue(
				message.contains(
					"02-object-definition.batch-engine-data.json: The tools " +
						"object field cannot be deleted"));
		}

		CacheRegistryUtil.clear();

		_upgrade("1.5.1", "1.5.2", "1.6.0");

		_assertUpgrade();

		MCPServerTestUtil.processBatchEngineUnits();

		_assertUpgrade();
	}

	private void _addObjectEntry(
			String externalReferenceCode, String name,
			String objectDefinitionExternalReferenceCode,
			Map<String, Serializable> values)
		throws Exception {

		ObjectDefinition objectDefinition = _getObjectDefinition(
			objectDefinitionExternalReferenceCode);

		_objectEntryLocalService.addObjectEntry(
			0, TestPropsValues.getUserId(),
			objectDefinition.getObjectDefinitionId(),
			ObjectEntryFolderConstants.PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
			null,
			HashMapBuilder.<String, Serializable>put(
				"description", RandomTestUtil.randomString()
			).put(
				"externalReferenceCode", externalReferenceCode
			).put(
				"name", name
			).putAll(
				values
			).build(),
			ServiceContextTestUtil.getServiceContext());
	}

	private void _assertUpgrade() throws Exception {
		ObjectDefinition profileObjectDefinition = _getObjectDefinition(
			"L_MCP_SERVER_PROFILE");

		Assert.assertNull(
			_objectFieldLocalService.fetchObjectField(
				profileObjectDefinition.getObjectDefinitionId(), "tools"));

		ObjectEntry profileObjectEntry = _getObjectEntry(
			"L_MCP_SERVER_DEFAULT_PROFILE", "L_MCP_SERVER_PROFILE");

		AssertUtils.assertEquals(
			Arrays.asList(
				"getToolSetToolSetNameTool",
				"getToolSetToolSetNameToolSummariesPage", "getToolSetsPage",
				"postToolSetToolSetNameToolInvoke"),
			MCPServerTestUtil.getMCPServerProfileToolNames(profileObjectEntry));

		Map<String, Serializable> values = _objectEntryLocalService.getValues(
			profileObjectEntry.getObjectEntryId());

		Assert.assertEquals("active", values.get("profileStatus"));

		ObjectEntry promptObjectEntry = _getObjectEntry(
			"L_TEST_MCP_SERVER_PROMPT", "L_MCP_SERVER_PROMPT");

		values = _objectEntryLocalService.getValues(
			promptObjectEntry.getObjectEntryId());

		Assert.assertEquals("my-prompt", values.get("identifier"));
		Assert.assertEquals("active", values.get("promptStatus"));
	}

	private void _deleteObjectDefinitions() throws Exception {
		MCPServerTestUtil.deleteObjectDefinition("L_MCP_SERVER_PROFILE_TOOL");

		MCPServerTestUtil.deleteObjectDefinition("L_MCP_SERVER_PROFILE");
		MCPServerTestUtil.deleteObjectDefinition("L_MCP_SERVER_PROMPT");
	}

	private ObjectDefinition _getObjectDefinition(String externalReferenceCode)
		throws Exception {

		return _objectDefinitionLocalService.
			getObjectDefinitionByExternalReferenceCode(
				externalReferenceCode, TestPropsValues.getCompanyId());
	}

	private ObjectEntry _getObjectEntry(
			String externalReferenceCode,
			String objectDefinitionExternalReferenceCode)
		throws Exception {

		ObjectDefinition objectDefinition = _getObjectDefinition(
			objectDefinitionExternalReferenceCode);

		return _objectEntryLocalService.getObjectEntry(
			externalReferenceCode, 0, objectDefinition.getObjectDefinitionId());
	}

	private void _upgrade(String... toSchemaVersions) throws Exception {
		for (String toSchemaVersion : toSchemaVersions) {
			for (UpgradeProcess upgradeProcess :
					UpgradeTestUtil.getUpgradeSteps(
						_upgradeStepRegistrator,
						Version.parseVersion(toSchemaVersion))) {

				upgradeProcess.upgrade();
			}
		}
	}

	private void _upgradeModules() throws Exception {
		SortedMap<Version, List<UpgradeProcess>> pendingUpgradeProcesses =
			PortalUpgradeProcess.getPendingUpgradeProcesses(
				new Version(0, 0, 0));

		for (List<UpgradeProcess> upgradeProcesses :
				pendingUpgradeProcesses.values()) {

			for (UpgradeProcess upgradeProcess : upgradeProcesses) {
				if (!(upgradeProcess instanceof UpgradeModules)) {
					continue;
				}

				UpgradeModules upgradeModules = (UpgradeModules)upgradeProcess;

				if (!ArrayUtil.contains(
						upgradeModules.getBundleSymbolicNames(),
						_BUNDLE_SYMBOLIC_NAME)) {

					continue;
				}

				upgradeModules.upgrade();
			}
		}

		ReleaseUtil.clearCache();
	}

	private static final String _BUNDLE_SYMBOLIC_NAME =
		"com.liferay.mcp.server.rest.impl";

	@Inject
	private ObjectDefinitionLocalService _objectDefinitionLocalService;

	@Inject
	private ObjectEntryLocalService _objectEntryLocalService;

	@Inject
	private ObjectFieldLocalService _objectFieldLocalService;

	private Release _release;

	@Inject
	private ReleaseLocalService _releaseLocalService;

	@Inject(
		filter = "component.name=com.liferay.mcp.server.rest.internal.upgrade.registry.MCPServerRestUpgradeStepRegistrator"
	)
	private UpgradeStepRegistrator _upgradeStepRegistrator;

}