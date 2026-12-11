/**
 * SPDX-FileCopyrightText: (c) 2025 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.cms.site.initializer.internal.struts;

import com.liferay.portal.kernel.comment.Comment;
import com.liferay.portal.kernel.comment.CommentManager;
import com.liferay.portal.kernel.comment.DiscussionPermission;
import com.liferay.portal.kernel.json.JSONFactory;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.language.Language;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.servlet.ServletResponseUtil;
import com.liferay.portal.kernel.struts.StrutsAction;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.ParamUtil;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.subscription.model.Subscription;
import com.liferay.subscription.service.SubscriptionLocalService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.util.Collections;
import java.util.List;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Víctor Galán
 */
@Component(
	property = "path=/cms/delete_content_item_comment",
	service = StrutsAction.class
)
public class DeleteContentItemCommentStrutsAction implements StrutsAction {

	@Override
	public String execute(
			HttpServletRequest httpServletRequest,
			HttpServletResponse httpServletResponse)
		throws Exception {

		ThemeDisplay themeDisplay =
			(ThemeDisplay)httpServletRequest.getAttribute(
				WebKeys.THEME_DISPLAY);

		try {
			long commentId = ParamUtil.getLong(httpServletRequest, "commentId");

			Comment comment = _commentManager.fetchComment(commentId);

			if ((comment != null) &&
				(themeDisplay.getUserId() != comment.getUserId())) {

				_discussionPermission.checkDeletePermission(
					themeDisplay.getPermissionChecker(), commentId);
			}

			_deleteComment(comment, commentId);

			ServletResponseUtil.write(
				httpServletResponse,
				JSONUtil.toString(_jsonFactory.createJSONObject()));
		}
		catch (Exception exception) {
			_log.error(exception);

			ServletResponseUtil.write(
				httpServletResponse,
				JSONUtil.toString(
					JSONUtil.put(
						"error",
						_language.get(
							themeDisplay.getLocale(),
							"an-unexpected-error-occurred"))));
		}

		return null;
	}

	private void _deleteComment(Comment comment, long commentId)
		throws Exception {

		if (comment == null) {
			_commentManager.deleteComment(commentId);

			return;
		}

		List<Subscription> subscriptions =
			_subscriptionLocalService.getSubscriptions(
				comment.getCompanyId(), Comment.class.getName(), commentId);

		List<Comment> promotedComments = Collections.emptyList();

		if (!subscriptions.isEmpty()) {
			int childCommentsCount = _commentManager.getChildCommentsCount(
				commentId, WorkflowConstants.STATUS_ANY);

			if (childCommentsCount > 0) {
				promotedComments = _commentManager.getChildComments(
					commentId, WorkflowConstants.STATUS_ANY, 0,
					childCommentsCount);
			}
		}

		_commentManager.deleteComment(commentId);

		for (Comment promotedComment : promotedComments) {
			for (Subscription subscription : subscriptions) {
				_subscriptionLocalService.addSubscription(
					subscription.getUserId(), subscription.getGroupId(),
					Comment.class.getName(), promotedComment.getCommentId());
			}
		}
	}

	private static final Log _log = LogFactoryUtil.getLog(
		DeleteContentItemCommentStrutsAction.class);

	@Reference
	private CommentManager _commentManager;

	@Reference
	private DiscussionPermission _discussionPermission;

	@Reference
	private JSONFactory _jsonFactory;

	@Reference
	private Language _language;

	@Reference
	private SubscriptionLocalService _subscriptionLocalService;

}