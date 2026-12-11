/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osb.faro.web.internal.util;

import com.liferay.osb.faro.engine.client.model.AccountLifecycle;
import com.liferay.osb.faro.engine.client.model.AccountLifecycleMetricDefinition;
import com.liferay.osb.faro.engine.client.model.AccountLifecycleMetricSource;
import com.liferay.osb.faro.engine.client.model.AccountLifecycleStage;
import com.liferay.osb.faro.engine.client.model.Metric;
import com.liferay.osb.faro.engine.client.model.Trend;
import com.liferay.portal.json.JSONFactoryImpl;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;

import java.math.BigDecimal;

import java.util.Collections;
import java.util.Date;
import java.util.List;

import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import org.skyscreamer.jsonassert.JSONAssert;
import org.skyscreamer.jsonassert.JSONCompareMode;

/**
 * @author Leslie Wong
 */
public class JSONUtilTest {

	@Before
	public void setUp() {
		JSONFactoryUtil jsonFactoryUtil = new JSONFactoryUtil();

		jsonFactoryUtil.setJSONFactory(new JSONFactoryImpl());
	}

	@Test
	public void testReadValueWithAccountLifecycleMetrics() throws Exception {
		String id = RandomTestUtil.randomString();
		String name = RandomTestUtil.randomString();

		AccountLifecycle accountLifecycle = JSONUtil.readValue(
			com.liferay.portal.kernel.json.JSONUtil.put(
				"accountLifecycleMetrics",
				com.liferay.portal.kernel.json.JSONUtil.putAll(
					com.liferay.portal.kernel.json.JSONUtil.put("id", id),
					com.liferay.portal.kernel.json.JSONUtil.put("name", name))
			).toString(),
			AccountLifecycle.class);

		List<AccountLifecycleMetricDefinition>
			accountLifecycleMetricDefinitions =
				accountLifecycle.getAccountLifecycleMetricDefinitions();

		AccountLifecycleMetricDefinition accountLifecycleMetricDefinition1 =
			accountLifecycleMetricDefinitions.get(0);

		Assert.assertEquals(id, accountLifecycleMetricDefinition1.getId());

		AccountLifecycleMetricDefinition accountLifecycleMetricDefinition2 =
			accountLifecycleMetricDefinitions.get(1);

		Assert.assertNull(accountLifecycleMetricDefinition2.getId());
		Assert.assertEquals(name, accountLifecycleMetricDefinition2.getName());

		Assert.assertEquals(
			accountLifecycleMetricDefinitions.toString(), 2,
			accountLifecycleMetricDefinitions.size());
	}

	@Test
	public void testWriteValueAsStringExcludesNullMetricFields()
		throws Exception {

		Metric metric = new Metric();

		String metricType = RandomTestUtil.randomString();

		metric.setMetricType(metricType);

		JSONAssert.assertEquals(
			com.liferay.portal.kernel.json.JSONUtil.put(
				"metricType", metricType
			).put(
				"value", 0D
			).toString(),
			JSONUtil.writeValueAsString(metric), JSONCompareMode.STRICT);
	}

	@Test
	public void testWriteValueAsStringIncludesNonnullMetricFields()
		throws Exception {

		Metric metric = new Metric();

		String metricType = RandomTestUtil.randomString();

		metric.setMetricType(metricType);

		double previousValue = RandomTestUtil.randomDouble();

		metric.setPreviousValue(previousValue);

		String previousValueKey = RandomTestUtil.randomString();

		metric.setPreviousValueKey(previousValueKey);

		Trend trend = new Trend();

		double percentage = RandomTestUtil.randomDouble();

		trend.setPercentage(BigDecimal.valueOf(percentage));

		String trendClassification = RandomTestUtil.randomString();

		trend.setTrendClassification(trendClassification);

		metric.setTrend(trend);

		double value = RandomTestUtil.randomDouble();

		metric.setValue(value);

		String valueKey = RandomTestUtil.randomString();

		metric.setValueKey(valueKey);

		JSONAssert.assertEquals(
			com.liferay.portal.kernel.json.JSONUtil.put(
				"metricType", metricType
			).put(
				"previousValue", previousValue
			).put(
				"previousValueKey", previousValueKey
			).put(
				"trend",
				com.liferay.portal.kernel.json.JSONUtil.put(
					"percentage", percentage
				).put(
					"trendClassification", trendClassification
				)
			).put(
				"value", value
			).put(
				"valueKey", valueKey
			).toString(),
			JSONUtil.writeValueAsString(metric), JSONCompareMode.STRICT);
	}

	@Test
	public void testWriteValueAsStringWithAccountLifecycleMetricDefinition()
		throws Exception {

		AccountLifecycleMetricDefinition accountLifecycleMetricDefinition =
			new AccountLifecycleMetricDefinition();

		accountLifecycleMetricDefinition.setAccountLifecycleMetricSource(
			AccountLifecycleMetricSource.CUSTOM);

		AccountLifecycle accountLifecycle = new AccountLifecycle();

		String externalReferenceCode = RandomTestUtil.randomString();

		accountLifecycle.setExternalReferenceCode(externalReferenceCode);

		accountLifecycleMetricDefinition.setAccountLifecycles(
			Collections.singletonList(accountLifecycle));

		Date createDate = RandomTestUtil.nextDate();

		accountLifecycleMetricDefinition.setCreateDate(createDate);

		JSONAssert.assertEquals(
			com.liferay.portal.kernel.json.JSONUtil.put(
				"createDate", createDate.getTime()
			).put(
				"lifecycles",
				com.liferay.portal.kernel.json.JSONUtil.putAll(
					com.liferay.portal.kernel.json.JSONUtil.put(
						"externalReferenceCode", externalReferenceCode))
			).put(
				"source", "custom"
			).toString(),
			JSONUtil.writeValueAsString(accountLifecycleMetricDefinition),
			JSONCompareMode.LENIENT);
	}

	@Test
	public void testWriteValueAsStringWithAccountLifecycleMetrics()
		throws Exception {

		AccountLifecycle accountLifecycle = new AccountLifecycle();

		AccountLifecycleMetricDefinition accountLifecycleMetricDefinition =
			new AccountLifecycleMetricDefinition();

		String id = RandomTestUtil.randomString();

		accountLifecycleMetricDefinition.setId(id);

		accountLifecycle.setAccountLifecycleMetricDefinitions(
			Collections.singletonList(accountLifecycleMetricDefinition));

		JSONAssert.assertEquals(
			com.liferay.portal.kernel.json.JSONUtil.put(
				"accountLifecycleMetrics",
				com.liferay.portal.kernel.json.JSONUtil.putAll(
					com.liferay.portal.kernel.json.JSONUtil.put("id", id))
			).toString(),
			JSONUtil.writeValueAsString(accountLifecycle),
			JSONCompareMode.LENIENT);
	}

	@Test
	public void testWriteValueAsStringWithAccountLifecycleStages()
		throws Exception {

		AccountLifecycle accountLifecycle = new AccountLifecycle();

		AccountLifecycleStage accountLifecycleStage =
			new AccountLifecycleStage();

		String name = RandomTestUtil.randomString();

		accountLifecycleStage.setName(name);

		int position = RandomTestUtil.randomInt();

		accountLifecycleStage.setPosition(position);

		accountLifecycle.setAccountLifecycleStages(
			Collections.singletonList(accountLifecycleStage));

		JSONAssert.assertEquals(
			com.liferay.portal.kernel.json.JSONUtil.put(
				"accountLifecycleStages",
				com.liferay.portal.kernel.json.JSONUtil.putAll(
					com.liferay.portal.kernel.json.JSONUtil.put(
						"name", name
					).put(
						"position", position
					))
			).toString(),
			JSONUtil.writeValueAsString(accountLifecycle),
			JSONCompareMode.LENIENT);
	}

}