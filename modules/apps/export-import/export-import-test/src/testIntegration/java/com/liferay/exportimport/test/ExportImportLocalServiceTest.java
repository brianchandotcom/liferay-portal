/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.exportimport.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.expando.kernel.model.ExpandoColumn;
import com.liferay.expando.kernel.model.ExpandoColumnConstants;
import com.liferay.expando.kernel.model.ExpandoTable;
import com.liferay.expando.kernel.service.ExpandoColumnLocalServiceUtil;
import com.liferay.expando.kernel.service.ExpandoTableLocalServiceUtil;
import com.liferay.exportimport.kernel.configuration.ExportImportConfigurationParameterMapFactoryUtil;
import com.liferay.exportimport.kernel.configuration.ExportImportConfigurationSettingsMapFactoryUtil;
import com.liferay.exportimport.kernel.configuration.constants.ExportImportConfigurationConstants;
import com.liferay.exportimport.kernel.lar.PortletDataException;
import com.liferay.exportimport.kernel.lar.PortletDataHandlerKeys;
import com.liferay.exportimport.kernel.model.ExportImportConfiguration;
import com.liferay.exportimport.kernel.service.ExportImportConfigurationLocalServiceUtil;
import com.liferay.exportimport.kernel.service.ExportImportLocalServiceUtil;
import com.liferay.exportimport.test.util.ExportImportTestUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.GroupConstants;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.service.GroupLocalServiceUtil;
import com.liferay.portal.kernel.test.AssertUtils;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.PortletKeys;
import com.liferay.portal.kernel.xml.Document;
import com.liferay.portal.kernel.xml.Element;
import com.liferay.portal.kernel.xml.SAXReaderUtil;
import com.liferay.portal.kernel.zip.ZipReader;
import com.liferay.portal.kernel.zip.ZipWriter;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.staging.StagingGroupHelper;
import com.liferay.staging.StagingGroupHelperUtil;

import java.io.File;

import java.util.Map;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Adolfo Pérez
 */
@RunWith(Arquillian.class)
public class ExportImportLocalServiceTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_controlPanelGroup = GroupLocalServiceUtil.getGroup(
			TestPropsValues.getCompanyId(), GroupConstants.CONTROL_PANEL);

		_expandoTable = ExpandoTableLocalServiceUtil.addTable(
			TestPropsValues.getCompanyId(), User.class.getName(),
			RandomTestUtil.randomString());

		ExpandoColumnLocalServiceUtil.addColumn(
			_expandoTable.getTableId(), RandomTestUtil.randomString(),
			ExpandoColumnConstants.STRING);

		_defaultExpandoTable = ExpandoTableLocalServiceUtil.addDefaultTable(
			TestPropsValues.getCompanyId(), RandomTestUtil.randomString());

		_expandoColumn = ExpandoColumnLocalServiceUtil.addColumn(
			_defaultExpandoTable.getTableId(), RandomTestUtil.randomString(),
			ExpandoColumnConstants.STRING, RandomTestUtil.randomString());
	}

	@Test
	@TestInfo("LPD-120155")
	public void testImportLayouts() throws Exception {
		_group = GroupTestUtil.addGroup();

		Layout layout = LayoutTestUtil.addTypePortletLayout(_group);

		File larFile = ExportImportTestUtil.exportLayoutsAsFile(_group, layout);

		String expandoColumnName = RandomTestUtil.randomString();

		_addExpandoTablesZipEntry(larFile, expandoColumnName);

		User user = TestPropsValues.getUser();

		ExportImportLocalServiceUtil.importLayouts(
			ExportImportConfigurationLocalServiceUtil.
				addDraftExportImportConfiguration(
					user.getUserId(),
					ExportImportConfigurationConstants.TYPE_IMPORT_LAYOUT,
					ExportImportConfigurationSettingsMapFactoryUtil.
						buildImportLayoutSettingsMap(
							user, _group.getGroupId(), false, null,
							ExportImportConfigurationParameterMapFactoryUtil.
								buildParameterMap())),
			larFile);

		_assertExpandoColumns(expandoColumnName);
	}

	@Test
	@TestInfo({"LPD-115712", "LPD-120155"})
	public void testImportPortletInfo() throws Exception {
		_testImportPortletInfoIntoCompanyGroup();
		_testImportPortletInfoIntoControlPanelGroup();
		_testImportPortletInfoIntoSiteGroup();
		_testImportPortletInfoWithExpandoTables();
	}

	private void _addExpandoColumnElement(
		long columnId, Element expandoTableElement, String name) {

		Element expandoColumnElement = expandoTableElement.addElement(
			"expando-column");

		expandoColumnElement.addAttribute(
			"column-id", String.valueOf(columnId));
		expandoColumnElement.addAttribute("name", name);
		expandoColumnElement.addAttribute(
			"type", String.valueOf(ExpandoColumnConstants.STRING));

		Element defaultDataElement = expandoColumnElement.addElement(
			"default-data");

		defaultDataElement.addText(RandomTestUtil.randomString());

		Element typeSettingsElement = expandoColumnElement.addElement(
			"type-settings");

		typeSettingsElement.addText(
			ExpandoColumnConstants.PROPERTY_HIDDEN + "=true");
	}

	private void _addExpandoTablesZipEntry(
			File larFile, String expandoColumnName)
		throws Exception {

		long sourceGroupId = 0;

		try (ZipReader zipReader = new ZipReader(larFile)) {
			Document document = SAXReaderUtil.read(
				zipReader.getEntryAsString("/manifest.xml"));

			Element rootElement = document.getRootElement();

			Element headerElement = rootElement.element("header");

			sourceGroupId = GetterUtil.getLong(
				headerElement.attributeValue("group-id"));
		}

		Element expandoTablesElement = SAXReaderUtil.createElement(
			"expando-tables");

		Element expandoTableElement = expandoTablesElement.addElement(
			"expando-table");

		expandoTableElement.addAttribute(
			"class-name", _defaultExpandoTable.getClassName());

		_addExpandoColumnElement(
			RandomTestUtil.randomLong(), expandoTableElement,
			expandoColumnName);
		_addExpandoColumnElement(
			_expandoColumn.getColumnId(), expandoTableElement,
			_expandoColumn.getName());

		ZipWriter zipWriter = new ZipWriter(larFile);

		zipWriter.addEntry(
			"/group/" + sourceGroupId + "/expando-tables.xml",
			expandoTablesElement.asXML());
	}

	private void _assertExpandoColumns(String expandoColumnName)
		throws Exception {

		ExpandoColumn expandoColumn = ExpandoColumnLocalServiceUtil.getColumn(
			_expandoColumn.getColumnId());

		Assert.assertEquals(
			_expandoColumn.getDefaultData(), expandoColumn.getDefaultData());
		Assert.assertEquals(
			_expandoColumn.getTypeSettings(), expandoColumn.getTypeSettings());

		Assert.assertNull(
			ExpandoColumnLocalServiceUtil.fetchColumn(
				_defaultExpandoTable.getTableId(), expandoColumnName));
	}

	private File _exportPortletInfo(String portletId) throws Exception {
		User user = TestPropsValues.getUser();

		ExportImportConfiguration exportImportConfiguration =
			ExportImportConfigurationLocalServiceUtil.
				addDraftExportImportConfiguration(
					user.getUserId(),
					ExportImportConfigurationConstants.TYPE_EXPORT_PORTLET,
					ExportImportConfigurationSettingsMapFactoryUtil.
						buildExportPortletSettingsMap(
							user,
							PortalUtil.getControlPanelPlid(
								TestPropsValues.getCompanyId()),
							_controlPanelGroup.getGroupId(), portletId,
							_getParameterMap(portletId),
							RandomTestUtil.randomString()));

		return ExportImportLocalServiceUtil.exportPortletInfoAsFile(
			exportImportConfiguration);
	}

	private Map<String, String[]> _getParameterMap(String portletId) {
		return HashMapBuilder.put(
			PortletDataHandlerKeys.PORTLET_DATA,
			new String[] {Boolean.TRUE.toString()}
		).put(
			PortletDataHandlerKeys.PORTLET_DATA + "_" + portletId,
			new String[] {Boolean.TRUE.toString()}
		).put(
			PortletDataHandlerKeys.PORTLET_DATA_ALL,
			new String[] {Boolean.TRUE.toString()}
		).put(
			PortletDataHandlerKeys.PORTLET_DATA_CONTROL_DEFAULT,
			new String[] {Boolean.TRUE.toString()}
		).build();
	}

	private void _importPortletInfo(Group group, File larFile, String portletId)
		throws Exception {

		User user = TestPropsValues.getUser();

		ExportImportConfiguration exportImportConfiguration =
			ExportImportConfigurationLocalServiceUtil.
				addDraftExportImportConfiguration(
					user.getUserId(),
					ExportImportConfigurationConstants.TYPE_IMPORT_PORTLET,
					ExportImportConfigurationSettingsMapFactoryUtil.
						buildImportPortletSettingsMap(
							user,
							PortalUtil.getControlPanelPlid(
								TestPropsValues.getCompanyId()),
							group.getGroupId(), portletId,
							_getParameterMap(portletId)));

		ExportImportLocalServiceUtil.importPortletInfo(
			exportImportConfiguration, larFile);
	}

	private void _importPortletInfo(Group group, String portletId)
		throws Exception {

		_importPortletInfo(group, _exportPortletInfo(portletId), portletId);
	}

	private void _testImportPortletInfoIntoCompanyGroup() throws Exception {
		StagingGroupHelper stagingGroupHelper =
			StagingGroupHelperUtil.getStagingGroupHelper();

		Group group = stagingGroupHelper.fetchCompanyGroup(
			TestPropsValues.getCompanyId());

		_importPortletInfo(group, PortletKeys.EXPANDO);
		_importPortletInfo(group, PortletKeys.PASSWORD_POLICIES_ADMIN);
	}

	private void _testImportPortletInfoIntoControlPanelGroup()
		throws Exception {

		_importPortletInfo(_controlPanelGroup, PortletKeys.EXPANDO);
		_importPortletInfo(
			_controlPanelGroup, PortletKeys.PASSWORD_POLICIES_ADMIN);
	}

	private void _testImportPortletInfoIntoSiteGroup() throws Exception {
		Group group = GroupTestUtil.addGroup();

		try {
			AssertUtils.assertFailure(
				PortletDataException.class,
				"Unable to import a company scoped element into a site group",
				() -> _importPortletInfo(group, PortletKeys.EXPANDO));
			AssertUtils.assertFailure(
				PortletDataException.class,
				"Unable to import a company scoped element into a site group",
				() -> _importPortletInfo(
					group, PortletKeys.PASSWORD_POLICIES_ADMIN));
		}
		finally {
			GroupLocalServiceUtil.deleteGroup(group);
		}
	}

	private void _testImportPortletInfoWithExpandoTables() throws Exception {
		File larFile = _exportPortletInfo(PortletKeys.PASSWORD_POLICIES_ADMIN);

		String expandoColumnName = RandomTestUtil.randomString();

		_addExpandoTablesZipEntry(larFile, expandoColumnName);

		_importPortletInfo(
			_controlPanelGroup, larFile, PortletKeys.PASSWORD_POLICIES_ADMIN);

		_assertExpandoColumns(expandoColumnName);
	}

	private Group _controlPanelGroup;

	@DeleteAfterTestRun
	private ExpandoTable _defaultExpandoTable;

	private ExpandoColumn _expandoColumn;

	@DeleteAfterTestRun
	private ExpandoTable _expandoTable;

	@DeleteAfterTestRun
	private Group _group;

}