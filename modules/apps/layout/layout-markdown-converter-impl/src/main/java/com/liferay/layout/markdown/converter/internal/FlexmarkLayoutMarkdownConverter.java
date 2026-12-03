/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.markdown.converter.internal;

import com.liferay.layout.markdown.converter.LayoutMarkdownConverter;
import com.liferay.petra.string.StringPool;

import com.vladsch.flexmark.html2md.converter.FlexmarkHtmlConverter;
import com.vladsch.flexmark.util.data.MutableDataSet;

import org.osgi.service.component.annotations.Component;

/**
 * @author Balázs Sáfrány-Kovalik
 */
@Component(service = LayoutMarkdownConverter.class)
public class FlexmarkLayoutMarkdownConverter
	implements LayoutMarkdownConverter {

	public FlexmarkLayoutMarkdownConverter() {
		MutableDataSet mutableDataSet = new MutableDataSet();

		mutableDataSet.set(
			FlexmarkHtmlConverter.SETEXT_HEADINGS, Boolean.FALSE);

		_flexmarkHtmlConverter = FlexmarkHtmlConverter.builder(
			mutableDataSet
		).build();
	}

	@Override
	public String convert(String html) {
		if (html == null) {
			return StringPool.BLANK;
		}

		return _flexmarkHtmlConverter.convert(html);
	}

	private final FlexmarkHtmlConverter _flexmarkHtmlConverter;

}