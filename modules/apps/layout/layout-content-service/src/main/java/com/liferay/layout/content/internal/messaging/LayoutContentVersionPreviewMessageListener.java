/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.content.internal.messaging;

import com.liferay.layout.content.constants.LayoutContentVersionPreviewConstants;
import com.liferay.layout.content.internal.constants.LayoutContentVersionPreviewDestinationNames;
import com.liferay.layout.content.model.LayoutContentVersion;
import com.liferay.layout.content.model.LayoutContentVersionPreview;
import com.liferay.layout.content.service.LayoutContentVersionLocalService;
import com.liferay.layout.content.service.LayoutContentVersionPreviewLocalService;
import com.liferay.layout.provider.LayoutStructureProvider;
import com.liferay.layout.renderer.LayoutPreviewRenderer;
import com.liferay.layout.util.LayoutServiceContextHelper;
import com.liferay.layout.util.structure.CommonStylesUtil;
import com.liferay.layout.util.structure.LayoutStructure;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.messaging.BaseMessageListener;
import com.liferay.portal.kernel.messaging.Message;
import com.liferay.portal.kernel.messaging.MessageListener;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.LayoutConstants;
import com.liferay.portal.kernel.model.LayoutSet;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.service.LayoutService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.ServiceContextThreadLocal;
import com.liferay.portal.kernel.servlet.DynamicServletRequest;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.HttpComponentsUtil;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.kernel.webserver.WebServerServletToken;
import com.liferay.segments.model.SegmentsExperience;
import com.liferay.segments.service.SegmentsExperienceLocalService;

import jakarta.servlet.http.HttpServletRequest;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Lourdes Fernández Besada
 */
@Component(
	property = "destination.name=" + LayoutContentVersionPreviewDestinationNames.LAYOUT_CONTENT_VERSION_PREVIEW_GENERATION,
	service = MessageListener.class
)
public class LayoutContentVersionPreviewMessageListener
	extends BaseMessageListener {

	@Override
	protected void doReceive(Message message) throws Exception {
		long layoutContentVersionId = message.getLong("layoutContentVersionId");

		LayoutContentVersion layoutContentVersion =
			_layoutContentVersionLocalService.fetchLayoutContentVersion(
				layoutContentVersionId);

		if (layoutContentVersion == null) {
			if (_log.isDebugEnabled()) {
				_log.debug(
					StringBundler.concat(
						"Skipping deferred preview generation because layout ",
						"content version ", layoutContentVersionId,
						" no longer exists"));
			}

			return;
		}

		List<LayoutContentVersionPreview> layoutContentVersionPreviews =
			_layoutContentVersionPreviewLocalService.
				getLayoutContentVersionPreviews(
					layoutContentVersionId,
					LayoutContentVersionPreviewConstants.STATUS_PENDING);

		if (ListUtil.isEmpty(layoutContentVersionPreviews)) {
			return;
		}

		long plid = message.getLong("plid");

		Layout layout = _layoutLocalService.fetchLayout(plid);

		if (layout == null) {
			if (_log.isDebugEnabled()) {
				_log.debug(
					StringBundler.concat(
						"Skipping deferred preview generation for layout ",
						"content version ", layoutContentVersionId,
						" because layout with PLID ", plid,
						" no longer exists"));
			}

			return;
		}

		if (!_isLatestLayoutContentVersionId(layoutContentVersionId, plid)) {
			_layoutContentVersionPreviewLocalService.
				updateLayoutContentVersionPreviews(
					layoutContentVersionId,
					LayoutContentVersionPreviewConstants.STATUS_PENDING,
					LayoutContentVersionPreviewConstants.STATUS_SKIPPED);

			return;
		}

		Map<String, SegmentsExperience> segmentsExperienceMap =
			_getSegmentsExperienceMap(layout);

		Set<String> missingSegmentsExperienceERCs = new HashSet<>();

		layoutContentVersionPreviews = TransformUtil.unsafeTransform(
			layoutContentVersionPreviews,
			layoutContentVersionPreview -> {
				String segmentsExperienceERC =
					layoutContentVersionPreview.getSegmentsExperienceERC();

				if (segmentsExperienceMap.containsKey(segmentsExperienceERC)) {
					return layoutContentVersionPreview;
				}

				missingSegmentsExperienceERCs.add(segmentsExperienceERC);

				_layoutContentVersionPreviewLocalService.
					updateLayoutContentVersionPreview(
						layoutContentVersionPreview.getLayoutContentVersionId(),
						StringPool.BLANK,
						layoutContentVersionPreview.getLanguageId(),
						segmentsExperienceERC,
						LayoutContentVersionPreviewConstants.STATUS_PENDING,
						LayoutContentVersionPreviewConstants.STATUS_FAILED);

				return null;
			});

		if (!missingSegmentsExperienceERCs.isEmpty() && _log.isDebugEnabled()) {
			_log.debug(
				"Marking previews as failed for missing segments " +
					"experiences: " + missingSegmentsExperienceERCs);
		}

		if (ListUtil.isEmpty(layoutContentVersionPreviews)) {
			return;
		}

		try (AutoCloseable autoCloseable =
				_layoutServiceContextHelper.getServiceContextAutoCloseable(
					layout)) {

			ServiceContext serviceContext =
				ServiceContextThreadLocal.getServiceContext();

			_initThemeDisplay(serviceContext.getRequest(), layout);

			DynamicServletRequest dynamicServletRequest =
				new DynamicServletRequest(serviceContext.getRequest());

			dynamicServletRequest.setParameter(
				"disableCommonStyles", Boolean.TRUE.toString());

			serviceContext.setRequest(dynamicServletRequest);

			for (LayoutContentVersionPreview layoutContentVersionPreview :
					layoutContentVersionPreviews) {

				if (!_isLatestLayoutContentVersionId(
						layoutContentVersionId, plid)) {

					_layoutContentVersionPreviewLocalService.
						updateLayoutContentVersionPreviews(
							layoutContentVersionId,
							LayoutContentVersionPreviewConstants.STATUS_PENDING,
							LayoutContentVersionPreviewConstants.
								STATUS_SKIPPED);

					return;
				}

				_processLayoutContentVersionPreview(
					layout, layoutContentVersionPreview, segmentsExperienceMap,
					serviceContext);
			}
		}
	}

	private Map<String, SegmentsExperience> _getSegmentsExperienceMap(
		Layout layout) {

		Map<String, SegmentsExperience> segmentsExperienceMap = new HashMap<>();

		for (SegmentsExperience segmentsExperience :
				_segmentsExperienceLocalService.getSegmentsExperiences(
					layout.getGroupId(), layout.getPlid())) {

			segmentsExperienceMap.put(
				segmentsExperience.getExternalReferenceCode(),
				segmentsExperience);
		}

		return segmentsExperienceMap;
	}

	private void _initThemeDisplay(
			HttpServletRequest httpServletRequest, Layout layout)
		throws PortalException {

		ThemeDisplay themeDisplay =
			(ThemeDisplay)httpServletRequest.getAttribute(
				WebKeys.THEME_DISPLAY);

		String companyLogo = _portal.getPathImage() + "/company_logo";

		Company company = themeDisplay.getCompany();

		long companyLogoId = company.getLogoId();

		if (companyLogoId > 0) {
			companyLogo = StringBundler.concat(
				companyLogo, "?img_id=", companyLogoId, "&t=",
				_webServerServletToken.getToken(companyLogoId));
		}

		String layoutSetLogo = null;

		LayoutSet layoutSet = layout.getLayoutSet();

		if (company.isSiteLogo() && layoutSet.isLogo()) {
			long layoutSetLogoId = layoutSet.getLogoId();

			if (layoutSetLogoId > 0) {
				layoutSetLogo = StringBundler.concat(
					_portal.getPathImage(), "/layout_set_logo?img_id=",
					layoutSetLogoId, "&t=",
					_webServerServletToken.getToken(layoutSetLogoId));

				companyLogo = layoutSetLogo;
			}
		}

		themeDisplay.setCompanyLogo(companyLogo);
		themeDisplay.setLayoutSetLogo(layoutSetLogo);

		themeDisplay.setLayouts(
			ListUtil.filter(
				_layoutService.getLayouts(
					layout.getGroupId(), layout.isPrivateLayout(),
					LayoutConstants.DEFAULT_PARENT_LAYOUT_ID),
				curLayout -> !curLayout.isHidden() && curLayout.isPublished()));
		themeDisplay.setPathContext(_portal.getPathContext());
		themeDisplay.setPathImage(_portal.getPathImage());
		themeDisplay.setPathMain(_portal.getPathMain());
		themeDisplay.setRealCompanyLogo(companyLogo);
		themeDisplay.setRequest(httpServletRequest);
		themeDisplay.setURLSignIn(
			HttpComponentsUtil.addParameter(
				StringBundler.concat(
					themeDisplay.getPortalURL(), _portal.getPathMain(),
					"/portal/login"),
				"p_l_id", layout.getPlid()));
	}

	private boolean _isLatestLayoutContentVersionId(
		long layoutContentVersionId, long plid) {

		long latestLayoutContentVersionId =
			_layoutContentVersionLocalService.getLatestLayoutContentVersionId(
				plid);

		if (latestLayoutContentVersionId == layoutContentVersionId) {
			return true;
		}

		if (_log.isDebugEnabled()) {
			_log.debug(
				StringBundler.concat(
					"Canceling deferred preview generation for layout ",
					"content version ", layoutContentVersionId, " on PLID ",
					plid, " because a newer layout content version exists"));
		}

		return false;
	}

	private void _processLayoutContentVersionPreview(
		Layout layout, LayoutContentVersionPreview layoutContentVersionPreview,
		Map<String, SegmentsExperience> segmentsExperienceMap,
		ServiceContext serviceContext) {

		try {
			layoutContentVersionPreview =
				_layoutContentVersionPreviewLocalService.
					updateLayoutContentVersionPreview(
						layoutContentVersionPreview.getLayoutContentVersionId(),
						StringPool.BLANK,
						layoutContentVersionPreview.getLanguageId(),
						layoutContentVersionPreview.getSegmentsExperienceERC(),
						LayoutContentVersionPreviewConstants.STATUS_PENDING,
						LayoutContentVersionPreviewConstants.
							STATUS_IN_PROGRESS);

			if (layoutContentVersionPreview.getStatus() !=
					LayoutContentVersionPreviewConstants.STATUS_IN_PROGRESS) {

				return;
			}

			String html = null;

			try {
				html = _render(
					layout, layoutContentVersionPreview, segmentsExperienceMap,
					serviceContext);
			}
			catch (Exception exception) {
				if (_log.isWarnEnabled()) {
					_log.warn(
						StringBundler.concat(
							"Unable to render preview for layout content ",
							"version ",
							layoutContentVersionPreview.
								getLayoutContentVersionId(),
							" language ",
							layoutContentVersionPreview.getLanguageId(),
							" experience ",
							layoutContentVersionPreview.
								getSegmentsExperienceERC()),
						exception);
				}
			}

			if (html == null) {
				if (_log.isWarnEnabled()) {
					_log.warn(
						StringBundler.concat(
							"Marking preview as failed for layout content ",
							"version ",
							layoutContentVersionPreview.
								getLayoutContentVersionId(),
							" language ",
							layoutContentVersionPreview.getLanguageId(),
							" experience ",
							layoutContentVersionPreview.
								getSegmentsExperienceERC(),
							" because the renderer returned no HTML"));
				}

				_layoutContentVersionPreviewLocalService.
					updateLayoutContentVersionPreview(
						layoutContentVersionPreview.getLayoutContentVersionId(),
						StringPool.BLANK,
						layoutContentVersionPreview.getLanguageId(),
						layoutContentVersionPreview.getSegmentsExperienceERC(),
						LayoutContentVersionPreviewConstants.STATUS_IN_PROGRESS,
						LayoutContentVersionPreviewConstants.STATUS_FAILED);

				return;
			}

			_layoutContentVersionPreviewLocalService.
				updateLayoutContentVersionPreview(
					layoutContentVersionPreview.getLayoutContentVersionId(),
					html, layoutContentVersionPreview.getLanguageId(),
					layoutContentVersionPreview.getSegmentsExperienceERC(),
					LayoutContentVersionPreviewConstants.STATUS_IN_PROGRESS,
					LayoutContentVersionPreviewConstants.STATUS_COMPLETED);
		}
		catch (Exception exception) {
			if (_log.isWarnEnabled()) {
				_log.warn(
					StringBundler.concat(
						"Unable to persist preview for layout content version ",
						layoutContentVersionPreview.getLayoutContentVersionId(),
						" language ",
						layoutContentVersionPreview.getLanguageId(),
						" experience ",
						layoutContentVersionPreview.getSegmentsExperienceERC()),
					exception);
			}
		}
	}

	private String _render(
			Layout layout,
			LayoutContentVersionPreview layoutContentVersionPreview,
			Map<String, SegmentsExperience> segmentsExperienceMap,
			ServiceContext serviceContext)
		throws Exception {

		SegmentsExperience segmentsExperience = segmentsExperienceMap.get(
			layoutContentVersionPreview.getSegmentsExperienceERC());

		Locale locale = LocaleUtil.fromLanguageId(
			layoutContentVersionPreview.getLanguageId());

		String html = _layoutPreviewRenderer.render(
			layout, locale, segmentsExperience.getSegmentsExperienceId(),
			serviceContext);

		LayoutStructure layoutStructure =
			_layoutStructureProvider.getLayoutStructure(
				layout.getPlid(), segmentsExperience.getSegmentsExperienceId());

		if (layoutStructure == null) {
			return html;
		}

		String css = CommonStylesUtil.getCSS(layout, layoutStructure, false);

		if (Validator.isNull(css)) {
			return html;
		}

		return StringUtil.replaceFirst(
			html, "</head>", "<style>" + css + "</style></head>");
	}

	private static final Log _log = LogFactoryUtil.getLog(
		LayoutContentVersionPreviewMessageListener.class);

	@Reference
	private LayoutContentVersionLocalService _layoutContentVersionLocalService;

	@Reference
	private LayoutContentVersionPreviewLocalService
		_layoutContentVersionPreviewLocalService;

	@Reference
	private LayoutLocalService _layoutLocalService;

	@Reference
	private LayoutPreviewRenderer _layoutPreviewRenderer;

	@Reference
	private LayoutService _layoutService;

	@Reference
	private LayoutServiceContextHelper _layoutServiceContextHelper;

	@Reference
	private LayoutStructureProvider _layoutStructureProvider;

	@Reference
	private Portal _portal;

	@Reference
	private SegmentsExperienceLocalService _segmentsExperienceLocalService;

	@Reference
	private WebServerServletToken _webServerServletToken;

}