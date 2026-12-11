/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osb.faro.engine.client.model;

/**
 * @author Riccardo Ferrari
 */
public class AccountLifecycleMetric {

	public String getMetricId() {
		return _metricId;
	}

	public Trend getTrend() {
		return _trend;
	}

	public Double getValue() {
		return _value;
	}

	public boolean isError() {
		return _error;
	}

	public void setError(boolean error) {
		_error = error;
	}

	public void setMetricId(String metricId) {
		_metricId = metricId;
	}

	public void setTrend(Trend trend) {
		_trend = trend;
	}

	public void setValue(Double value) {
		_value = value;
	}

	private boolean _error;
	private String _metricId;
	private Trend _trend;
	private Double _value;

}