/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.content.internal.messaging;

import com.liferay.layout.content.constants.LayoutContentVersionPreviewConstants;
import com.liferay.layout.content.internal.constants.LayoutContentVersionPreviewDestinationNames;
import com.liferay.layout.content.model.LayoutContentVersion;
import com.liferay.layout.content.service.LayoutContentVersionLocalService;
import com.liferay.layout.content.service.LayoutContentVersionPreviewLocalService;
import com.liferay.layout.provider.LayoutStructureProvider;
import com.liferay.layout.renderer.LayoutPreviewRenderer;
import com.liferay.layout.util.LayoutServiceContextHelper;
import com.liferay.layout.util.structure.CommonStylesUtil;
import com.liferay.layout.util.structure.LayoutStructure;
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

import java.util.Locale;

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
		long plid = message.getLong("plid");

		Layout layout = _layoutLocalService.getLayout(plid);

		LayoutContentVersion layoutContentVersion =
			_layoutContentVersionLocalService.getLayoutContentVersion(
				message.getLong("layoutContentVersionId"));

		long userId = message.getLong("userId");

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

			for (SegmentsExperience segmentsExperience :
					_segmentsExperienceLocalService.getSegmentsExperiences(
						layout.getGroupId(), layout.getPlid())) {

				_addLayoutContentVersionPreviews(
					layout, layoutContentVersion, segmentsExperience,
					serviceContext, userId);
			}
		}
		catch (Exception exception) {
			if (_log.isWarnEnabled()) {
				_log.warn(
					"Unable to add layout content version previews for PLID " +
						layout.getPlid(),
					exception);
			}
		}
	}

	private String _addCommonStylesCSS(String css, String html) {
		if (Validator.isNull(css)) {
			return html;
		}

		return StringUtil.replaceFirst(
			html, "</head>", "<style>" + css + "</style></head>");
	}

	private void _addLayoutContentVersionPreviews(
		Layout layout, LayoutContentVersion layoutContentVersion,
		SegmentsExperience segmentsExperience, ServiceContext serviceContext,
		long userId) {

		String css = null;

		LayoutStructure layoutStructure =
			_layoutStructureProvider.getLayoutStructure(
				layout.getPlid(), segmentsExperience.getSegmentsExperienceId());

		if (layoutStructure != null) {
			css = CommonStylesUtil.getCSS(layout, layoutStructure, false);
		}

		for (Locale locale :
				_language.getAvailableLocales(layout.getGroupId())) {

			String html = StringPool.BLANK;
			int status = LayoutContentVersionPreviewConstants.STATUS_COMPLETED;

			try {
				html = _addCommonStylesCSS(
					css,
					_layoutPreviewRenderer.render(
						layout, locale,
						segmentsExperience.getSegmentsExperienceId(),
						serviceContext));
			}
			catch (Exception exception) {
				if (_log.isWarnEnabled()) {
					_log.warn(
						StringBundler.concat(
							"Unable to render layout content version preview ",
							"for language ID ", LocaleUtil.toLanguageId(locale),
							", PLID ", layout.getPlid(),
							", and segments experience ",
							segmentsExperience.getSegmentsExperienceId()),
						exception);
				}

				status = LayoutContentVersionPreviewConstants.STATUS_FAILED;
			}

			try {
				_layoutContentVersionPreviewLocalService.
					addLayoutContentVersionPreview(
						userId,
						layoutContentVersion.getLayoutContentVersionId(), html,
						LocaleUtil.toLanguageId(locale),
						segmentsExperience.getExternalReferenceCode(), status);
			}
			catch (Exception exception) {
				if (_log.isWarnEnabled()) {
					_log.warn(
						StringBundler.concat(
							"Unable to persist layout content version preview ",
							"for language ID ", LocaleUtil.toLanguageId(locale),
							", PLID ", layout.getPlid(),
							", and segments experience ",
							segmentsExperience.getSegmentsExperienceId()),
						exception);
				}
			}
		}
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

	private static final Log _log = LogFactoryUtil.getLog(
		LayoutContentVersionPreviewMessageListener.class);

	@Reference
	private Language _language;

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