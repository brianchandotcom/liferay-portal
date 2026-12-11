/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.xml;

import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.xml.Document;
import com.liferay.portal.kernel.xml.Element;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.io.File;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

import org.dom4j.XPathException;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

/**
 * @author Tina Tian
 */
public class DocumentImplTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	public void testValueOf() throws Exception {
		SAXReaderImpl saxReaderImpl = new SAXReaderImpl();

		Document document = saxReaderImpl.createDocument();

		Element element = document.addElement("root");

		String value = RandomTestUtil.randomString();

		element.addAttribute("value", value);

		File file = temporaryFolder.newFile();

		String xml = document.asXML();

		Files.write(file.toPath(), xml.getBytes(StandardCharsets.UTF_8));

		Assert.assertEquals(value, document.valueOf("/root/@value"));
		Assert.assertEquals(
			"true",
			document.valueOf(
				StringBundler.concat(
					"ends-with(/root/@value, '", value, "')")));
		Assert.assertEquals(
			value, document.valueOf("evaluate('/root/@value')"));
		Assert.assertEquals(
			StringUtil.toLowerCase(value),
			document.valueOf("lower-case(/root/@value)"));
		Assert.assertEquals(
			"true",
			document.valueOf(
				StringBundler.concat("matches(/root/@value, '", value, "')")));
		Assert.assertEquals(
			StringUtil.toUpperCase(value),
			document.valueOf("upper-case(/root/@value)"));

		String xPathExpression = StringBundler.concat(
			"document('", file.toURI(), "')/root/@value");

		try {
			document.valueOf(xPathExpression);

			Assert.fail();
		}
		catch (XPathException xPathException) {
			Assert.assertEquals(
				StringBundler.concat(
					"Exception occurred evaluting XPath: ", xPathExpression,
					". Exception: No Such Function document"),
				xPathException.getMessage());
		}
	}

	@Rule
	public TemporaryFolder temporaryFolder = new TemporaryFolder();

}