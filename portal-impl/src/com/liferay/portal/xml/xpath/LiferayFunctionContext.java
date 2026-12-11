/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.xml.xpath;

import org.jaxen.XPathFunctionContext;

/**
 * @author Raymond Augé
 */
public class LiferayFunctionContext extends XPathFunctionContext {

	public static LiferayFunctionContext getInstance() {
		return _liferayFunctionContext;
	}

	public LiferayFunctionContext() {
		super(true);

		registerFunction(null, "matches", new MatchesFunction());
	}

	private static final LiferayFunctionContext _liferayFunctionContext =
		new LiferayFunctionContext();

}