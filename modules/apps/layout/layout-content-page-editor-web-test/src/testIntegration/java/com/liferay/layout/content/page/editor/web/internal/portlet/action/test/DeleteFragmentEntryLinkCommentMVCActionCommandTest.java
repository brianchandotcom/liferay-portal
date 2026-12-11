/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.content.page.editor.web.internal.portlet.action.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.fragment.model.FragmentEntryLink;
import com.liferay.layout.test.util.ContentLayoutTestUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.portal.kernel.comment.CommentManager;
import com.liferay.portal.kernel.exception.NoSuchModelException;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCActionCommand;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.test.AssertUtils;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionResponse;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;
import com.liferay.segments.service.SegmentsExperienceLocalService;

import jakarta.portlet.ActionRequest;
import jakarta.portlet.ActionResponse;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Víctor Galán
 */
@RunWith(Arquillian.class)
public class DeleteFragmentEntryLinkCommentMVCActionCommandTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Test
	public void testDoTransactionalCommand() throws Exception {
		Group group = GroupTestUtil.addGroup();

		Layout layout = LayoutTestUtil.addTypeContentLayout(group);

		Layout draftLayout = layout.fetchDraftLayout();

		FragmentEntryLink fragmentEntryLink = _addFragmentEntryLink(
			draftLayout);

		User user = UserTestUtil.addGroupAdminUser(group);

		long commentId = _addComment(
			FragmentEntryLink.class.getName(),
			fragmentEntryLink.getFragmentEntryLinkId(), draftLayout, user);

		JSONObject jsonObject = _transactionalCommand(
			commentId, draftLayout, user);

		Assert.assertEquals(commentId, jsonObject.getLong("deletedCommentId"));

		Assert.assertNull(_commentManager.fetchComment(commentId));

		_testDoTransactionalCommandFromAnotherLayout(draftLayout, user);
		_testDoTransactionalCommandWithInvalidClassName(draftLayout, user);
	}

	private long _addComment(
			String className, long classPK, Layout layout, User user)
		throws Exception {

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(
				layout.getGroupId(), user.getUserId());

		return _commentManager.addComment(
			user.getUserId(), layout.getGroupId(), className, classPK,
			RandomTestUtil.randomString(), name -> serviceContext);
	}

	private FragmentEntryLink _addFragmentEntryLink(Layout layout)
		throws Exception {

		return ContentLayoutTestUtil.addFragmentEntryLinkToLayout(
			"{}", layout,
			_segmentsExperienceLocalService.fetchDefaultSegmentsExperienceId(
				layout.getPlid()));
	}

	private void _assertFailure(long commentId, Layout layout, User user)
		throws Exception {

		AssertUtils.assertFailure(
			NoSuchModelException.class,
			"No comment exists with the primary key " + commentId,
			() -> _transactionalCommand(commentId, layout, user));

		Assert.assertNotNull(_commentManager.fetchComment(commentId));
	}

	private ActionRequest _getActionRequest(
			long commentId, Layout layout, User user)
		throws Exception {

		MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
			new MockLiferayPortletActionRequest();

		mockLiferayPortletActionRequest.setAttribute(WebKeys.LAYOUT, layout);
		mockLiferayPortletActionRequest.setAttribute(
			WebKeys.THEME_DISPLAY, _getThemeDisplay(layout, user));
		mockLiferayPortletActionRequest.setParameter(
			"commentId", String.valueOf(commentId));

		return mockLiferayPortletActionRequest;
	}

	private ThemeDisplay _getThemeDisplay(Layout layout, User user)
		throws Exception {

		ThemeDisplay themeDisplay = new ThemeDisplay();

		themeDisplay.setLayout(layout);
		themeDisplay.setPermissionChecker(
			PermissionCheckerFactoryUtil.create(user));
		themeDisplay.setPlid(layout.getPlid());
		themeDisplay.setScopeGroupId(layout.getGroupId());
		themeDisplay.setUser(user);

		return themeDisplay;
	}

	private void _testDoTransactionalCommandFromAnotherLayout(
			Layout layout, User user)
		throws Exception {

		Layout anotherLayout = LayoutTestUtil.addTypeContentLayout(
			layout.getGroup());

		FragmentEntryLink fragmentEntryLink = _addFragmentEntryLink(
			anotherLayout.fetchDraftLayout());

		_assertFailure(
			_addComment(
				FragmentEntryLink.class.getName(),
				fragmentEntryLink.getFragmentEntryLinkId(), layout, user),
			layout, user);
	}

	private void _testDoTransactionalCommandWithInvalidClassName(
			Layout layout, User user)
		throws Exception {

		_assertFailure(
			_addComment(Layout.class.getName(), layout.getPlid(), layout, user),
			layout, user);
	}

	private JSONObject _transactionalCommand(
			long commentId, Layout layout, User user)
		throws Exception {

		return ReflectionTestUtil.invoke(
			_mvcActionCommand, "doTransactionalCommand",
			new Class<?>[] {ActionRequest.class, ActionResponse.class},
			_getActionRequest(commentId, layout, user),
			new MockLiferayPortletActionResponse());
	}

	@Inject
	private CommentManager _commentManager;

	@Inject(
		filter = "mvc.command.name=/layout_content_page_editor/delete_fragment_entry_link_comment"
	)
	private MVCActionCommand _mvcActionCommand;

	@Inject
	private SegmentsExperienceLocalService _segmentsExperienceLocalService;

}