/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.source.formatter.check;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * @author Alan Huang
 */
public class SHWhitespaceCheck extends WhitespaceCheck {

	@Override
	protected String trimLine(
		String fileName, String absolutePath, String line) {

		Matcher matcher = _leadingSpacesPattern.matcher(line);

		return super.trimLine(
			fileName, absolutePath, matcher.replaceFirst("$1\t"));
	}

	private static final Pattern _leadingSpacesPattern = Pattern.compile(
		"^(\t+) +(?=\\S)");

}