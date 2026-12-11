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

		// extension functions defined in XSLT

		registerFunction(null, "document", new DocumentFunction());

		// extension functions should go into a namespace, but which one?
		// for now, keep them in default namespace to not break any code

		registerFunction(null, "evaluate", new EvaluateFunction());
		registerFunction(null, "lower-case", new LowerFunction());
		registerFunction(null, "upper-case", new UpperFunction());
		registerFunction(null, "ends-with", new EndsWithFunction());

		registerFunction(null, "matches", new MatchesFunction());
	}

	private static final LiferayFunctionContext _liferayFunctionContext =
		new LiferayFunctionContext();

}