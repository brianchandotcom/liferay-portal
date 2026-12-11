/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.xml.xpath;

import org.jaxen.XPathFunctionContext;
import org.jaxen.function.ext.EndsWithFunction;
import org.jaxen.function.ext.EvaluateFunction;
import org.jaxen.function.ext.LowerFunction;
import org.jaxen.function.ext.UpperFunction;
import org.jaxen.function.xslt.DocumentFunction;

/**
 * @author Raymond Augé
 */
public class LiferayFunctionContext extends XPathFunctionContext {

	public static LiferayFunctionContext getInstance() {
		return _liferayFunctionContext;
	}

	public LiferayFunctionContext() {
		super(false);

		registerFunction(null, "document", new DocumentFunction());
		registerFunction(null, "ends-with", new EndsWithFunction());
		registerFunction(null, "evaluate", new EvaluateFunction());
		registerFunction(null, "lower-case", new LowerFunction());
		registerFunction(null, "matches", new MatchesFunction());
		registerFunction(null, "upper-case", new UpperFunction());
	}

	private static final LiferayFunctionContext _liferayFunctionContext =
		new LiferayFunctionContext();

}