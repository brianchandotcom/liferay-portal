/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.object.test.util;

import com.liferay.object.model.ObjectEntryVersion;
import com.liferay.object.service.ObjectEntryVersionLocalServiceUtil;
import com.liferay.portal.kernel.json.JSONObject;

import org.junit.Assert;

import org.skyscreamer.jsonassert.JSONAssert;
import org.skyscreamer.jsonassert.JSONCompareMode;

/**
 * @author Pedro Leite
 */
public class ObjectEntryVersionTestUtil {

	public static void assertObjectEntryVersion(
			JSONObject expectedJSONObject, int expectedVersion,
			long objectEntryId)
		throws Exception {

		Assert.assertEquals(
			expectedVersion,
			ObjectEntryVersionLocalServiceUtil.getObjectEntryVersionsCount(
				objectEntryId));

		ObjectEntryVersion objectEntryVersion =
			ObjectEntryVersionLocalServiceUtil.getObjectEntryVersion(
				objectEntryId, expectedVersion);

		JSONAssert.assertEquals(
			expectedJSONObject.toString(), objectEntryVersion.getContent(),
			JSONCompareMode.LENIENT);
	}

}