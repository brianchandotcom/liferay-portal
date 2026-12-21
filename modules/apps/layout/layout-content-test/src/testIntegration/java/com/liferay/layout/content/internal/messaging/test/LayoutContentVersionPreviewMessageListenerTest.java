/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.content.internal.messaging.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.layout.content.constants.LayoutContentVersionPreviewConstants;
import com.liferay.layout.content.internal.constants.LayoutContentVersionPreviewDestinationNames;
import com.liferay.layout.content.model.LayoutContentVersion;
import com.liferay.layout.content.model.LayoutContentVersionPreview;
import com.liferay.layout.content.service.LayoutContentVersionLocalService;
import com.liferay.layout.content.service.LayoutContentVersionPreviewLocalService;
import com.liferay.layout.content.service.persistence.LayoutContentVersionPreviewPersistence;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.portal.kernel.messaging.Message;
import com.liferay.portal.kernel.messaging.MessageListener;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.TransactionTestUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import java.util.List;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Lourdes Fernández Besada
 */
@FeatureFlag("LPD-10622")
@RunWith(Arquillian.class)
public class LayoutContentVersionPreviewMessageListenerTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();

		Layout layout = LayoutTestUtil.addTypeContentLayout(_group);

		_draftLayout = layout.fetchDraftLayout();

		_layoutContentVersion =
			_layoutContentVersionLocalService.addLayoutContentVersion(
				RandomTestUtil.randomString(), TestPropsValues.getUserId(),
				RandomTestUtil.randomString(),
				RandomTestUtil.randomLocaleStringMap(), _draftLayout.getPlid(),
				WorkflowConstants.STATUS_APPROVED);
	}

	@Test
	@TestInfo("LPD-118218")
	public void testDoReceive() throws Exception {
		_testDoReceiveTransitionsPendingPreviewsToCompleted();
		_testDoReceiveSkipsOnNoPendingPreviews();
		_testDoReceiveSkipsOnMissingEntity();
		_testDoReceiveMarksAllPendingPreviewsAsSkippedWhenNewerVersionExists();
		_testDoReceiveMarksOnlyPendingPreviewsAsSkippedWhenNewerVersionExists();
	}

	private void _assertLayoutContentVersionPreviewsStatus(
			int expectedStatus, long layoutContentVersionId)
		throws Exception {

		List<LayoutContentVersionPreview> layoutContentVersionPreviews =
			_layoutContentVersionPreviewLocalService.
				getLayoutContentVersionPreviews(layoutContentVersionId);

		for (LayoutContentVersionPreview layoutContentVersionPreview :
				layoutContentVersionPreviews) {

			Assert.assertEquals(
				expectedStatus, layoutContentVersionPreview.getStatus());
		}

		Assert.assertFalse(layoutContentVersionPreviews.isEmpty());
	}

	private void _receive(long layoutContentVersionId, long plid)
		throws Exception {

		Message message = new Message();

		message.put("layoutContentVersionId", layoutContentVersionId);
		message.put("plid", plid);

		ReflectionTestUtil.invoke(
			_layoutContentVersionPreviewMessageListener, "doReceive",
			new Class<?>[] {Message.class}, message);
	}

	private void _setAllLayoutContentVersionPreviewsStatus(int status)
		throws Exception {

		List<LayoutContentVersionPreview> layoutContentVersionPreviews =
			_layoutContentVersionPreviewLocalService.
				getLayoutContentVersionPreviews(
					_layoutContentVersion.getLayoutContentVersionId());

		for (LayoutContentVersionPreview layoutContentVersionPreview :
				layoutContentVersionPreviews) {

			_updateLayoutContentVersionPreviewStatus(
				layoutContentVersionPreview, status);
		}
	}

	private void _testDoReceiveMarksAllPendingPreviewsAsSkippedWhenNewerVersionExists()
		throws Exception {

		_setAllLayoutContentVersionPreviewsStatus(
			LayoutContentVersionPreviewConstants.STATUS_PENDING);

		LayoutContentVersion layoutContentVersion =
			_layoutContentVersionLocalService.addLayoutContentVersion(
				RandomTestUtil.randomString(), TestPropsValues.getUserId(),
				RandomTestUtil.randomString(),
				RandomTestUtil.randomLocaleStringMap(), _draftLayout.getPlid(),
				WorkflowConstants.STATUS_APPROVED);

		long layoutContentVersionId =
			_layoutContentVersion.getLayoutContentVersionId();

		_receive(layoutContentVersionId, _draftLayout.getPlid());

		_assertLayoutContentVersionPreviewsStatus(
			LayoutContentVersionPreviewConstants.STATUS_SKIPPED,
			layoutContentVersionId);

		_layoutContentVersionLocalService.deleteLayoutContentVersion(
			layoutContentVersion);
	}

	private void _testDoReceiveMarksOnlyPendingPreviewsAsSkippedWhenNewerVersionExists()
		throws Exception {

		_setAllLayoutContentVersionPreviewsStatus(
			LayoutContentVersionPreviewConstants.STATUS_COMPLETED);

		LayoutContentVersion layoutContentVersion =
			_layoutContentVersionLocalService.addLayoutContentVersion(
				RandomTestUtil.randomString(), TestPropsValues.getUserId(),
				RandomTestUtil.randomString(),
				RandomTestUtil.randomLocaleStringMap(), _draftLayout.getPlid(),
				WorkflowConstants.STATUS_APPROVED);

		long layoutContentVersionId =
			_layoutContentVersion.getLayoutContentVersionId();

		List<LayoutContentVersionPreview> layoutContentVersionPreviews =
			_layoutContentVersionPreviewLocalService.
				getLayoutContentVersionPreviews(layoutContentVersionId);

		_updateLayoutContentVersionPreviewStatus(
			layoutContentVersionPreviews.get(0),
			LayoutContentVersionPreviewConstants.STATUS_PENDING);

		_receive(layoutContentVersionId, _draftLayout.getPlid());

		layoutContentVersionPreviews =
			_layoutContentVersionPreviewLocalService.
				getLayoutContentVersionPreviews(layoutContentVersionId);

		int completedCount = 0;
		int skippedCount = 0;

		for (LayoutContentVersionPreview layoutContentVersionPreview :
				layoutContentVersionPreviews) {

			int status = layoutContentVersionPreview.getStatus();

			if (status ==
					LayoutContentVersionPreviewConstants.STATUS_COMPLETED) {

				completedCount++;
			}
			else if (status ==
						LayoutContentVersionPreviewConstants.STATUS_SKIPPED) {

				skippedCount++;
			}
		}

		Assert.assertEquals(
			layoutContentVersionPreviews.size() - 1, completedCount);
		Assert.assertEquals(1, skippedCount);

		_layoutContentVersionLocalService.deleteLayoutContentVersion(
			layoutContentVersion);
	}

	private void _testDoReceiveSkipsOnMissingEntity() throws Exception {
		_setAllLayoutContentVersionPreviewsStatus(
			LayoutContentVersionPreviewConstants.STATUS_PENDING);

		long layoutContentVersionId =
			_layoutContentVersion.getLayoutContentVersionId();

		_receive(layoutContentVersionId, RandomTestUtil.randomLong());

		_assertLayoutContentVersionPreviewsStatus(
			LayoutContentVersionPreviewConstants.STATUS_PENDING,
			layoutContentVersionId);

		_receive(RandomTestUtil.randomLong(), _draftLayout.getPlid());

		_assertLayoutContentVersionPreviewsStatus(
			LayoutContentVersionPreviewConstants.STATUS_PENDING,
			layoutContentVersionId);
	}

	private void _testDoReceiveSkipsOnNoPendingPreviews() throws Exception {
		_setAllLayoutContentVersionPreviewsStatus(
			LayoutContentVersionPreviewConstants.STATUS_COMPLETED);

		long layoutContentVersionId =
			_layoutContentVersion.getLayoutContentVersionId();

		_receive(layoutContentVersionId, _draftLayout.getPlid());

		_assertLayoutContentVersionPreviewsStatus(
			LayoutContentVersionPreviewConstants.STATUS_COMPLETED,
			layoutContentVersionId);
	}

	private void _testDoReceiveTransitionsPendingPreviewsToCompleted()
		throws Exception {

		_setAllLayoutContentVersionPreviewsStatus(
			LayoutContentVersionPreviewConstants.STATUS_PENDING);

		long layoutContentVersionId =
			_layoutContentVersion.getLayoutContentVersionId();

		_receive(layoutContentVersionId, _draftLayout.getPlid());

		_assertLayoutContentVersionPreviewsStatus(
			LayoutContentVersionPreviewConstants.STATUS_COMPLETED,
			layoutContentVersionId);

		List<LayoutContentVersionPreview> layoutContentVersionPreviews =
			_layoutContentVersionPreviewLocalService.
				getLayoutContentVersionPreviews(layoutContentVersionId);

		for (LayoutContentVersionPreview layoutContentVersionPreview :
				layoutContentVersionPreviews) {

			Assert.assertTrue(
				Validator.isNotNull(layoutContentVersionPreview.getHtml()));
		}
	}

	private void _updateLayoutContentVersionPreviewStatus(
			LayoutContentVersionPreview targetLayoutContentVersionPreview,
			int status)
		throws Exception {

		TransactionTestUtil.invoke(
			targetLayoutContentVersionPreview,
			layoutContentVersionPreview -> {
				layoutContentVersionPreview.setStatus(status);

				return _layoutContentVersionPreviewPersistence.update(
					layoutContentVersionPreview);
			});
	}

	private Layout _draftLayout;

	@DeleteAfterTestRun
	private Group _group;

	private LayoutContentVersion _layoutContentVersion;

	@Inject
	private LayoutContentVersionLocalService _layoutContentVersionLocalService;

	@Inject
	private LayoutContentVersionPreviewLocalService
		_layoutContentVersionPreviewLocalService;

	@Inject(
		filter = "destination.name=" + LayoutContentVersionPreviewDestinationNames.LAYOUT_CONTENT_VERSION_PREVIEW_GENERATION
	)
	private MessageListener _layoutContentVersionPreviewMessageListener;

	@Inject
	private LayoutContentVersionPreviewPersistence
		_layoutContentVersionPreviewPersistence;

}