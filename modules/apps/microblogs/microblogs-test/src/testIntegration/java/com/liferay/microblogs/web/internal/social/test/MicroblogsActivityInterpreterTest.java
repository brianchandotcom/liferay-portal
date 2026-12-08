/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.microblogs.web.internal.social.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.microblogs.constants.MicroblogsEntryConstants;
import com.liferay.microblogs.constants.MicroblogsPortletKeys;
import com.liferay.microblogs.model.MicroblogsEntry;
import com.liferay.microblogs.service.MicroblogsEntryLocalService;
import com.liferay.portal.events.ServicePreAction;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.ServiceContextFactory;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.randomizerbumpers.NumericStringRandomizerBumper;
import com.liferay.portal.kernel.test.randomizerbumpers.UniqueStringRandomizerBumper;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.HtmlUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.social.kernel.model.SocialActivity;
import com.liferay.social.kernel.model.SocialActivityFeedEntry;
import com.liferay.social.kernel.model.SocialActivityInterpreter;
import com.liferay.social.kernel.service.SocialActivityLocalService;

import java.util.List;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * @author Brian Wulbern
 */
@RunWith(Arquillian.class)
public class MicroblogsActivityInterpreterTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Test
	@TestInfo("LPD-119642")
	public void testInterpret() throws Exception {
		Group group = GroupTestUtil.addGroup();

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setAttribute(
			WebKeys.COMPANY_ID, TestPropsValues.getCompanyId());
		mockHttpServletRequest.setAttribute(
			WebKeys.CURRENT_URL,
			"http://localhost:80/web" + group.getFriendlyURL());
		mockHttpServletRequest.setAttribute(
			WebKeys.USER, TestPropsValues.getUser());

		ServicePreAction servicePreAction = new ServicePreAction();

		servicePreAction.run(
			mockHttpServletRequest, new MockHttpServletResponse());

		ServiceContext serviceContext = ServiceContextFactory.getInstance(
			mockHttpServletRequest);

		String firstName = "<b>" + RandomTestUtil.randomString() + "</b>";

		User user = UserTestUtil.addUser(
			RandomTestUtil.randomString(
				NumericStringRandomizerBumper.INSTANCE,
				UniqueStringRandomizerBumper.INSTANCE),
			LocaleUtil.getDefault(), firstName, RandomTestUtil.randomString(),
			new long[] {group.getGroupId()});

		MicroblogsEntry microblogsEntry =
			_microblogsEntryLocalService.addMicroblogsEntry(
				TestPropsValues.getUserId(), "[@" + user.getScreenName() + "]",
				MicroblogsEntryConstants.TYPE_EVERYONE, 0,
				MicroblogsEntryConstants.TYPE_EVERYONE, serviceContext);

		List<SocialActivity> socialActivities =
			_socialActivityLocalService.getActivities(
				0, MicroblogsEntry.class.getName(),
				microblogsEntry.getMicroblogsEntryId(), 0, 1);

		SocialActivity socialActivity = socialActivities.get(0);

		SocialActivityFeedEntry socialActivityFeedEntry =
			_socialActivityInterpreter.interpret(
				socialActivity, serviceContext);

		String title = socialActivityFeedEntry.getTitle();

		Assert.assertTrue(title.contains(HtmlUtil.escape(firstName)));
		Assert.assertFalse(title.contains(firstName));
	}

	@Inject
	private MicroblogsEntryLocalService _microblogsEntryLocalService;

	@Inject(filter = "jakarta.portlet.name=" + MicroblogsPortletKeys.MICROBLOGS)
	private SocialActivityInterpreter _socialActivityInterpreter;

	@Inject
	private SocialActivityLocalService _socialActivityLocalService;

}