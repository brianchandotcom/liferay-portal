/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.xml;

import com.liferay.portal.xml.xpath.LiferayFunctionContext;

import org.dom4j.XPath;

/**
 * @author Jorge Díaz
 */
public class DocumentFactory extends org.dom4j.DocumentFactory {

	public static DocumentFactory getInstance() {
		return _documentFactory;
	}

	@Override
	public XPath createXPath(String xPathExpression) {
		XPath xPath = super.createXPath(xPathExpression);

		xPath.setFunctionContext(LiferayFunctionContext.getInstance());

		return xPath;
	}

	@Override
	protected QNameCache createQNameCache() {
		return new QNameCache(this);
	}

	private static final DocumentFactory _documentFactory =
		new DocumentFactory();

}