/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.admin.web.internal.item.selector;

import com.liferay.frontend.taglib.clay.servlet.taglib.VerticalCard;
import com.liferay.item.selector.ItemSelectorViewDescriptor;
import com.liferay.layout.admin.web.internal.frontend.taglib.clay.servlet.taglib.SelectMasterLayoutVerticalCard;
import com.liferay.layout.page.template.model.LayoutPageTemplateEntry;
import com.liferay.layout.page.template.util.LayoutPageTemplateEntryUtil;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.dao.search.RowChecker;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;

import jakarta.portlet.RenderRequest;

import java.util.Locale;

/**
 * @author Eudaldo Alonso
 */
public class MasterLayoutPageTemplateEntryItemDescriptor
	implements ItemSelectorViewDescriptor.ItemDescriptor {

	public MasterLayoutPageTemplateEntryItemDescriptor(
		long groupId, LayoutPageTemplateEntry layoutPageTemplateEntry,
		ThemeDisplay themeDisplay) {

		_groupId = groupId;
		_layoutPageTemplateEntry = layoutPageTemplateEntry;
		_themeDisplay = themeDisplay;
	}

	@Override
	public String getIcon() {
		return null;
	}

	@Override
	public String getImageURL() {
		return null;
	}

	@Override
	public String getPayload() {
		return JSONUtil.put(
			"masterLayoutPageTemplateEntryERC",
			_layoutPageTemplateEntry.getExternalReferenceCode()
		).put(
			"masterLayoutPageTemplateEntryScopeERC",
			LayoutPageTemplateEntryUtil.getScopeERC(
				_groupId, _layoutPageTemplateEntry)
		).put(
			"masterLayoutPageTemplateEntryScopeLabel",
			LayoutPageTemplateEntryUtil.getScopeLabel(
				_groupId, _layoutPageTemplateEntry, _themeDisplay.getLocale())
		).put(
			"name", _layoutPageTemplateEntry.getName()
		).put(
			"plid", String.valueOf(_layoutPageTemplateEntry.getPlid())
		).toString();
	}

	@Override
	public String getSubtitle(Locale locale) {
		return StringPool.BLANK;
	}

	@Override
	public String getTitle(Locale locale) {
		return StringPool.BLANK;
	}

	@Override
	public VerticalCard getVerticalCard(
		RenderRequest renderRequest, RowChecker rowChecker) {

		return new SelectMasterLayoutVerticalCard(
			_groupId, _layoutPageTemplateEntry, renderRequest);
	}

	private final long _groupId;
	private final LayoutPageTemplateEntry _layoutPageTemplateEntry;
	private final ThemeDisplay _themeDisplay;

}