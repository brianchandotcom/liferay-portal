/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.cdn.internal.events.test;

import com.liferay.portal.kernel.events.LifecycleAction;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.Inject;

import org.junit.Assert;
import org.junit.Test;

/**
 * @author Gianmarco Brunialti Masera
 */
@FeatureFlag("LPD-107638")
public class CDNSignedInLogoutPostActionTest extends BaseActionTestCase {

	@Override
	@Test
	@TestInfo("LPD-115501")
	public void testProcessLifecycleEvent() throws Exception {
		super.testProcessLifecycleEvent();

		testProcessLifecycleEvent(
			_lifecycleAction, false, Assert::assertNull, null);
		testProcessLifecycleEvent(
			_lifecycleAction, false,
			cookie -> {
				Assert.assertEquals(0, cookie.getMaxAge());
				Assert.assertEquals("/", cookie.getPath());
			},
			"true");
	}

	@Override
	protected LifecycleAction getLifecycleAction() {
		return _lifecycleAction;
	}

	@Override
	protected boolean isSignedIn() {
		return false;
	}

	@Inject(
		filter = "component.name=com.liferay.cdn.internal.events.CDNSignedInLogoutPostAction"
	)
	private LifecycleAction _lifecycleAction;

}