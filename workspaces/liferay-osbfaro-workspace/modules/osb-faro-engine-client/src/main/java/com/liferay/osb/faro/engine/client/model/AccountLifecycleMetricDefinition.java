/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.osb.faro.engine.client.model;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.Date;
import java.util.List;

/**
 * @author Leslie Wong
 */
public class AccountLifecycleMetricDefinition {

	@JsonProperty("source")
	public AccountLifecycleMetricSource getAccountLifecycleMetricSource() {
		return _accountLifecycleMetricSource;
	}

	@JsonProperty("lifecycles")
	public List<AccountLifecycle> getAccountLifecycles() {
		return _accountLifecycles;
	}

	public String getAuthorId() {
		return _authorId;
	}

	public String getAuthorName() {
		return _authorName;
	}

	public Date getCreateDate() {
		if (_createDate == null) {
			return null;
		}

		return new Date(_createDate.getTime());
	}

	public String getDescription() {
		return _description;
	}

	public String getExternalReferenceCode() {
		return _externalReferenceCode;
	}

	public String getFilterMetadata() {
		return _filterMetadata;
	}

	public String getFilterString() {
		return _filterString;
	}

	public String getId() {
		return _id;
	}

	public String getKey() {
		return _key;
	}

	public Date getModifiedDate() {
		if (_modifiedDate == null) {
			return null;
		}

		return new Date(_modifiedDate.getTime());
	}

	public String getName() {
		return _name;
	}

	@JsonProperty("source")
	public void setAccountLifecycleMetricSource(
		AccountLifecycleMetricSource accountLifecycleMetricSource) {

		_accountLifecycleMetricSource = accountLifecycleMetricSource;
	}

	@JsonProperty("accountLifecycles")
	public void setAccountLifecycles(List<AccountLifecycle> accountLifecycles) {
		_accountLifecycles = accountLifecycles;
	}

	public void setAuthorId(String authorId) {
		_authorId = authorId;
	}

	public void setAuthorName(String authorName) {
		_authorName = authorName;
	}

	public void setCreateDate(Date createDate) {
		if (createDate != null) {
			_createDate = new Date(createDate.getTime());
		}
	}

	public void setDescription(String description) {
		_description = description;
	}

	public void setExternalReferenceCode(String externalReferenceCode) {
		_externalReferenceCode = externalReferenceCode;
	}

	public void setFilterMetadata(String filterMetadata) {
		_filterMetadata = filterMetadata;
	}

	public void setFilterString(String filterString) {
		_filterString = filterString;
	}

	public void setId(String id) {
		_id = id;
	}

	public void setKey(String key) {
		_key = key;
	}

	public void setModifiedDate(Date modifiedDate) {
		if (modifiedDate != null) {
			_modifiedDate = new Date(modifiedDate.getTime());
		}
	}

	public void setName(String name) {
		_name = name;
	}

	private AccountLifecycleMetricSource _accountLifecycleMetricSource;
	private List<AccountLifecycle> _accountLifecycles;
	private String _authorId;
	private String _authorName;
	private Date _createDate;
	private String _description;
	private String _externalReferenceCode;
	private String _filterMetadata;
	private String _filterString;
	private String _id;
	private String _key;
	private Date _modifiedDate;
	private String _name;

}