/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.content.service.impl;

import com.liferay.layout.content.constants.LayoutContentVersionPreviewConstants;
import com.liferay.layout.content.exception.DuplicateLayoutContentVersionPreviewException;
import com.liferay.layout.content.model.LayoutContentVersion;
import com.liferay.layout.content.model.LayoutContentVersionPreview;
import com.liferay.layout.content.model.LayoutContentVersionPreviewTable;
import com.liferay.layout.content.service.base.LayoutContentVersionPreviewLocalServiceBaseImpl;
import com.liferay.layout.content.service.persistence.LayoutContentVersionPersistence;
import com.liferay.petra.sql.dsl.DSLQueryFactoryUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.aop.AopService;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.feature.flag.FeatureFlagManagerUtil;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.service.UserLocalService;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Lourdes Fernández Besada
 */
@Component(
	property = "model.class.name=com.liferay.layout.content.model.LayoutContentVersionPreview",
	service = AopService.class
)
public class LayoutContentVersionPreviewLocalServiceImpl
	extends LayoutContentVersionPreviewLocalServiceBaseImpl {

	@Override
	public LayoutContentVersionPreview addLayoutContentVersionPreview(
			long userId, long layoutContentVersionId, String html,
			String languageId, String segmentsExperienceERC, int status)
		throws PortalException {

		LayoutContentVersion layoutContentVersion =
			_layoutContentVersionPersistence.findByPrimaryKey(
				layoutContentVersionId);

		FeatureFlagManagerUtil.checkEnabled(
			layoutContentVersion.getCompanyId(), "LPD-10622");

		_validate(layoutContentVersionId, languageId, segmentsExperienceERC);

		LayoutContentVersionPreview layoutContentVersionPreview =
			layoutContentVersionPreviewPersistence.create(
				counterLocalService.increment(
					LayoutContentVersionPreview.class.getName()));

		layoutContentVersionPreview.setGroupId(
			layoutContentVersion.getGroupId());
		layoutContentVersionPreview.setCompanyId(
			layoutContentVersion.getCompanyId());
		layoutContentVersionPreview.setUserId(userId);

		User user = _userLocalService.getUser(userId);

		layoutContentVersionPreview.setUserName(user.getFullName());

		layoutContentVersionPreview.setLayoutContentVersionId(
			layoutContentVersionId);
		layoutContentVersionPreview.setHtml(html);
		layoutContentVersionPreview.setLanguageId(languageId);
		layoutContentVersionPreview.setSegmentsExperienceERC(
			segmentsExperienceERC);
		layoutContentVersionPreview.setStatus(status);

		return layoutContentVersionPreviewPersistence.update(
			layoutContentVersionPreview);
	}

	@Override
	public void checkLayoutContentVersionPreviews(
		long inProgressTimeoutMinutes, long pendingTimeoutMinutes) {

		long now = System.currentTimeMillis();

		Date inProgressCutoffDate = new Date(
			now - TimeUnit.MINUTES.toMillis(inProgressTimeoutMinutes));
		Date pendingCutoffDate = new Date(
			now - TimeUnit.MINUTES.toMillis(pendingTimeoutMinutes));

		List<LayoutContentVersionPreview> layoutContentVersionPreviews =
			layoutContentVersionPreviewPersistence.dslQuery(
				DSLQueryFactoryUtil.select(
					LayoutContentVersionPreviewTable.INSTANCE
				).from(
					LayoutContentVersionPreviewTable.INSTANCE
				).where(
					LayoutContentVersionPreviewTable.INSTANCE.status.eq(
						LayoutContentVersionPreviewConstants.STATUS_IN_PROGRESS
					).and(
						LayoutContentVersionPreviewTable.INSTANCE.modifiedDate.
							lt(inProgressCutoffDate)
					).or(
						LayoutContentVersionPreviewTable.INSTANCE.status.eq(
							LayoutContentVersionPreviewConstants.STATUS_PENDING
						).and(
							LayoutContentVersionPreviewTable.INSTANCE.
								modifiedDate.lt(pendingCutoffDate)
						)
					)
				));

		for (LayoutContentVersionPreview layoutContentVersionPreview :
				layoutContentVersionPreviews) {

			try {
				layoutContentVersionPreview.setStatus(
					LayoutContentVersionPreviewConstants.STATUS_FAILED);

				layoutContentVersionPreview =
					layoutContentVersionPreviewPersistence.update(
						layoutContentVersionPreview);
			}
			catch (Exception exception) {
				if (_log.isWarnEnabled()) {
					_log.warn(
						StringBundler.concat(
							"Unable to fail expired preview for layout ",
							"content version ",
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
		}
	}

	@Override
	public void deleteLayoutContentVersionPreviews(long layoutContentVersionId)
		throws PortalException {

		LayoutContentVersion layoutContentVersion =
			_layoutContentVersionPersistence.findByPrimaryKey(
				layoutContentVersionId);

		FeatureFlagManagerUtil.checkEnabled(
			layoutContentVersion.getCompanyId(), "LPD-10622");

		layoutContentVersionPreviewPersistence.removeByLayoutContentVersionId(
			layoutContentVersionId);
	}

	@Override
	public LayoutContentVersionPreview fetchLayoutContentVersionPreview(
			long layoutContentVersionId, String languageId,
			String segmentsExperienceERC)
		throws PortalException {

		LayoutContentVersion layoutContentVersion =
			_layoutContentVersionPersistence.findByPrimaryKey(
				layoutContentVersionId);

		FeatureFlagManagerUtil.checkEnabled(
			layoutContentVersion.getCompanyId(), "LPD-10622");

		return layoutContentVersionPreviewPersistence.fetchByLCVI_L_SEERC(
			layoutContentVersionId, languageId, segmentsExperienceERC);
	}

	@Override
	public List<LayoutContentVersionPreview> getLayoutContentVersionPreviews(
			long layoutContentVersionId)
		throws PortalException {

		LayoutContentVersion layoutContentVersion =
			_layoutContentVersionPersistence.findByPrimaryKey(
				layoutContentVersionId);

		FeatureFlagManagerUtil.checkEnabled(
			layoutContentVersion.getCompanyId(), "LPD-10622");

		return layoutContentVersionPreviewPersistence.
			findByLayoutContentVersionId(layoutContentVersionId);
	}

	@Override
	public List<LayoutContentVersionPreview> getLayoutContentVersionPreviews(
			long layoutContentVersionId, int status)
		throws PortalException {

		LayoutContentVersion layoutContentVersion =
			_layoutContentVersionPersistence.findByPrimaryKey(
				layoutContentVersionId);

		FeatureFlagManagerUtil.checkEnabled(
			layoutContentVersion.getCompanyId(), "LPD-10622");

		return layoutContentVersionPreviewPersistence.findByLCVI_S(
			layoutContentVersionId, status);
	}

	@Override
	public Map<String, List<String>> getSegmentsExperienceERCsLanguageIds(
			long layoutContentVersionId)
		throws PortalException {

		Map<String, List<String>> segmentsExperienceERCsLanguageIds =
			new HashMap<>();

		LayoutContentVersion layoutContentVersion =
			_layoutContentVersionPersistence.findByPrimaryKey(
				layoutContentVersionId);

		FeatureFlagManagerUtil.checkEnabled(
			layoutContentVersion.getCompanyId(), "LPD-10622");

		List<Object[]> rows = dslQuery(
			DSLQueryFactoryUtil.select(
				LayoutContentVersionPreviewTable.INSTANCE.segmentsExperienceERC,
				LayoutContentVersionPreviewTable.INSTANCE.languageId
			).from(
				LayoutContentVersionPreviewTable.INSTANCE
			).where(
				LayoutContentVersionPreviewTable.INSTANCE.
					layoutContentVersionId.eq(layoutContentVersionId)
			).orderBy(
				LayoutContentVersionPreviewTable.INSTANCE.segmentsExperienceERC.
					ascending(),
				LayoutContentVersionPreviewTable.INSTANCE.languageId.ascending()
			));

		for (Object[] row : rows) {
			List<String> languageIds =
				segmentsExperienceERCsLanguageIds.computeIfAbsent(
					(String)row[0], segmentsExperienceERC -> new ArrayList<>());

			languageIds.add((String)row[1]);
		}

		return segmentsExperienceERCsLanguageIds;
	}

	@Override
	public LayoutContentVersionPreview updateLayoutContentVersionPreview(
			long layoutContentVersionId, String html, String languageId,
			String segmentsExperienceERC, int fromStatus, int toStatus)
		throws PortalException {

		LayoutContentVersionPreview layoutContentVersionPreview =
			layoutContentVersionPreviewPersistence.findByLCVI_L_SEERC(
				layoutContentVersionId, languageId, segmentsExperienceERC);

		FeatureFlagManagerUtil.checkEnabled(
			layoutContentVersionPreview.getCompanyId(), "LPD-10622");

		if (layoutContentVersionPreview.getStatus() != fromStatus) {
			return layoutContentVersionPreview;
		}

		layoutContentVersionPreview.setHtml(html);
		layoutContentVersionPreview.setStatus(toStatus);

		return layoutContentVersionPreviewPersistence.update(
			layoutContentVersionPreview);
	}

	@Override
	public void updateLayoutContentVersionPreviews(
			long layoutContentVersionId, int fromStatus, int toStatus)
		throws PortalException {

		if (fromStatus == toStatus) {
			return;
		}

		LayoutContentVersion layoutContentVersion =
			_layoutContentVersionPersistence.findByPrimaryKey(
				layoutContentVersionId);

		FeatureFlagManagerUtil.checkEnabled(
			layoutContentVersion.getCompanyId(), "LPD-10622");

		List<LayoutContentVersionPreview> layoutContentVersionPreviews =
			layoutContentVersionPreviewPersistence.findByLCVI_S(
				layoutContentVersionId, fromStatus);

		for (LayoutContentVersionPreview layoutContentVersionPreview :
				layoutContentVersionPreviews) {

			layoutContentVersionPreview.setStatus(toStatus);

			layoutContentVersionPreviewPersistence.update(
				layoutContentVersionPreview);
		}
	}

	private void _validate(
			long layoutContentVersionId, String languageId,
			String segmentsExperienceERC)
		throws PortalException {

		LayoutContentVersionPreview layoutContentVersionPreview =
			layoutContentVersionPreviewPersistence.fetchByLCVI_L_SEERC(
				layoutContentVersionId, languageId, segmentsExperienceERC);

		if (layoutContentVersionPreview == null) {
			return;
		}

		throw new DuplicateLayoutContentVersionPreviewException(
			StringBundler.concat(
				"Duplicate layout content version preview for layout content ",
				"version ", layoutContentVersionId, ", language ID ",
				languageId,
				", and segments experience external reference code ",
				segmentsExperienceERC));
	}

	private static final Log _log = LogFactoryUtil.getLog(
		LayoutContentVersionPreviewLocalServiceImpl.class);

	@Reference
	private LayoutContentVersionPersistence _layoutContentVersionPersistence;

	@Reference
	private UserLocalService _userLocalService;

}