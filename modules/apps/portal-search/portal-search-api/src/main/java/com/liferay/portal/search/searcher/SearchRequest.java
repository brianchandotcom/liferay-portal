/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.searcher;

import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.search.QueryConfig;
import com.liferay.portal.kernel.search.SearchContext;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.search.aggregation.Aggregation;
import com.liferay.portal.search.aggregation.pipeline.PipelineAggregation;
import com.liferay.portal.search.collapse.Collapse;
import com.liferay.portal.search.constants.SearchContextAttributes;
import com.liferay.portal.search.filter.ComplexQueryPart;
import com.liferay.portal.search.groupby.GroupByRequest;
import com.liferay.portal.search.highlight.Highlight;
import com.liferay.portal.search.query.Query;
import com.liferay.portal.search.rescore.Rescore;
import com.liferay.portal.search.sort.Sort;
import com.liferay.portal.search.stats.StatsRequest;

import java.io.Serializable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Holds the parameters used when performing a search. Build the search request
 * with the {@link SearchRequestBuilder}.
 *
 * @author André de Oliveira
 */
public class SearchRequest implements Serializable {

	public static boolean isBasicFacetSelection(SearchContext searchContext) {
		return GetterUtil.getBoolean(
			searchContext.getAttribute(
				SearchContextAttributes.ATTRIBUTE_KEY_BASIC_FACET_SELECTION));
	}

	public SearchRequest(SearchContext searchContext) {
		_searchContext = searchContext;
	}

	public SearchRequest(SearchRequest searchRequest) {
		_aggregationsMap.putAll(searchRequest._aggregationsMap);
		_basicFacetSelection = searchRequest._basicFacetSelection;
		_collapse = searchRequest._collapse;
		_complexQueryParts.addAll(searchRequest._complexQueryParts);
		_connectionId = searchRequest._connectionId;
		_emptySearchEnabled = searchRequest._emptySearchEnabled;
		_excludeContributors.addAll(searchRequest._excludeContributors);
		_explain = searchRequest._explain;
		_facetSampleSize = searchRequest._facetSampleSize;
		_federatedSearchKey = searchRequest._federatedSearchKey;
		_federatedSearchRequestsMap.putAll(
			searchRequest._federatedSearchRequestsMap);
		_groupByRequests.addAll(searchRequest._groupByRequests);
		_highlight = searchRequest._highlight;
		_includeContributors.addAll(searchRequest._includeContributors);
		_includeResponseString = searchRequest._includeResponseString;
		_modelIndexerClassNames.addAll(searchRequest._modelIndexerClassNames);
		_pipelineAggregationsMap.putAll(searchRequest._pipelineAggregationsMap);
		_postFilterComplexQueryParts.addAll(
			searchRequest._postFilterComplexQueryParts);
		_postFilterQuery = searchRequest._postFilterQuery;
		_query = searchRequest._query;
		_rescoreQuery = searchRequest._rescoreQuery;
		_rescores.addAll(searchRequest._rescores);
		_retainFacetSelections = searchRequest._retainFacetSelections;
		_searchContext = searchRequest._searchContext;
		_sorts.addAll(searchRequest._sorts);
		_statsRequests.addAll(searchRequest._statsRequests);
		_trackTotalHitsLimit = searchRequest._trackTotalHitsLimit;
	}

	public void addAggregation(Aggregation aggregation) {
		_aggregationsMap.put(aggregation.getName(), aggregation);
	}

	public void addComplexQueryPart(ComplexQueryPart complexQueryPart) {
		_complexQueryParts.add(complexQueryPart);
	}

	public void addEntryClassNames(String... entryClassNames) {
		_searchContext.setEntryClassNames(entryClassNames);
	}

	public void addExcludeContributors(String... ids) {
		Collections.addAll(_excludeContributors, ids);
	}

	public void addFederatedSearchRequest(SearchRequest searchRequest) {
		_federatedSearchRequestsMap.put(
			searchRequest.getFederatedSearchKey(), searchRequest);
	}

	public void addIncludeContributors(String... ids) {
		Collections.addAll(_includeContributors, ids);
	}

	public void addIndex(String index) {
		QueryConfig queryConfig = _searchContext.getQueryConfig();

		queryConfig.setSelectedIndexNames(
			ArrayUtil.append(queryConfig.getSelectedIndexNames(), index));
	}

	public void addPipelineAggregation(
		PipelineAggregation pipelineAggregation) {

		_pipelineAggregationsMap.put(
			pipelineAggregation.getName(), pipelineAggregation);
	}

	public void addPostFilterQueryPart(ComplexQueryPart complexQueryPart) {
		_postFilterComplexQueryParts.add(complexQueryPart);
	}

	public void addRescore(Rescore rescore) {
		_rescores.add(rescore);
	}

	public void addSelectedFieldNames(String... selectedFieldNames) {
		QueryConfig queryConfig = _searchContext.getQueryConfig();

		queryConfig.addSelectedFieldNames(selectedFieldNames);
	}

	public void addSort(Sort sort) {
		_sorts.add(sort);
	}

	public Map<String, Aggregation> getAggregationsMap() {
		return Collections.unmodifiableMap(_aggregationsMap);
	}

	public Collapse getCollapse() {
		return _collapse;
	}

	public List<ComplexQueryPart> getComplexQueryParts() {
		return Collections.unmodifiableList(_complexQueryParts);
	}

	public String getConnectionId() {
		return _connectionId;
	}

	public List<String> getEntryClassNames() {
		return Collections.unmodifiableList(
			Arrays.asList(_searchContext.getEntryClassNames()));
	}

	public List<String> getExcludeContributors() {
		return Collections.unmodifiableList(_excludeContributors);
	}

	/**
	 * Provides the number of top scoring documents per shard that facet counts
	 * are computed on. The search engine connector limits this value to its
	 * track total hits limit.
	 *
	 * @return the facet sample size, or <code>null</code> if facets are
	 *         computed on every matching document
	 */
	public Integer getFacetSampleSize() {
		return _facetSampleSize;
	}

	public String getFederatedSearchKey() {
		return _federatedSearchKey;
	}

	public List<SearchRequest> getFederatedSearchRequests() {
		return new ArrayList<>(_federatedSearchRequestsMap.values());
	}

	public Boolean getFetchSource() {
		return _fetchSource;
	}

	public String[] getFetchSourceExcludes() {
		return _fetchSourceExcludes;
	}

	public String[] getFetchSourceIncludes() {
		return _fetchSourceIncludes;
	}

	public Integer getFrom() {
		if (_searchContext.getStart() == QueryUtil.ALL_POS) {
			return null;
		}

		return _getStart();
	}

	/**
	 * Provides the top hits aggregations used for grouping results by the
	 * specified fields.
	 *
	 * @return the GroupByRequests that are enabled for the search.
	 * @review
	 */
	public List<GroupByRequest> getGroupByRequests() {
		return Collections.unmodifiableList(_groupByRequests);
	}

	public Highlight getHighlight() {
		return _highlight;
	}

	public List<String> getIncludeContributors() {
		return Collections.unmodifiableList(_includeContributors);
	}

	public List<String> getIndexes() {
		QueryConfig queryConfig = _searchContext.getQueryConfig();

		return Collections.unmodifiableList(
			Arrays.asList(queryConfig.getSelectedIndexNames()));
	}

	public List<String> getModelIndexerClassNames() {
		return _modelIndexerClassNames;
	}

	/**
	 * @deprecated As of Athanasius (7.3.x), replaced by {@link
	 *             #getModelIndexerClassNames()}
	 */
	@Deprecated
	public List<Class<?>> getModelIndexerClasses() {
		return Collections.emptyList();
	}

	public String getPaginationStartParameterName() {
		return _paginationStartParameterName;
	}

	public Map<String, PipelineAggregation> getPipelineAggregationsMap() {
		return Collections.unmodifiableMap(_pipelineAggregationsMap);
	}

	public List<ComplexQueryPart> getPostFilterComplexQueryParts() {
		return Collections.unmodifiableList(_postFilterComplexQueryParts);
	}

	public Query getPostFilterQuery() {
		return _postFilterQuery;
	}

	public Query getQuery() {
		return _query;
	}

	public String getQueryString() {
		return _searchContext.getKeywords();
	}

	/**
	 * @deprecated As of Athanasius (7.3.x), replaced by {@link #getRescores()}
	 */
	@Deprecated
	public Query getRescoreQuery() {
		return _rescoreQuery;
	}

	/**
	 * Provides secondary queries to reorder the top documents returned.
	 *
	 * @return the rescore queries
	 */
	public List<Rescore> getRescores() {
		return _rescores;
	}

	public SearchContext getSearchContext() {
		return _searchContext;
	}

	public Integer getSize() {
		if (_searchContext.getEnd() == QueryUtil.ALL_POS) {
			return null;
		}

		return _searchContext.getEnd() - _getStart();
	}

	public List<Sort> getSorts() {
		return Collections.unmodifiableList(_sorts);
	}

	/**
	 * Provides the metric aggregations to be computed for each field.
	 *
	 * @return the stats that are enabled for each field
	 */
	public List<StatsRequest> getStatsRequests() {
		return Collections.unmodifiableList(_statsRequests);
	}

	public String[] getStoredFields() {
		return _storedFields;
	}

	public Integer getTrackTotalHitsLimit() {
		return _trackTotalHitsLimit;
	}

	public boolean isBasicFacetSelection() {
		return _basicFacetSelection;
	}

	public boolean isEmptySearchEnabled() {
		return _emptySearchEnabled;
	}

	/**
	 * Returns <code>true</code> if the explanation for how each hit's score is
	 * computed.
	 *
	 * @return <code>true</code> if the scores are explained; <code>false</code>
	 *         otherwise
	 */
	public boolean isExplain() {
		return _explain;
	}

	/**
	 * Returns <code>true</code> if the search engine's response string is
	 * included with the returned results.
	 *
	 * @return <code>true</code> if the response string is included;
	 *         <code>false</code> otherwise
	 */
	public boolean isIncludeResponseString() {
		return _includeResponseString;
	}

	public boolean isRetainFacetSelections() {
		return _retainFacetSelections;
	}

	public void setBasicFacetSelection(boolean basicFacetSelection) {
		_basicFacetSelection = basicFacetSelection;

		_searchContext.setAttribute(
			SearchContextAttributes.ATTRIBUTE_KEY_BASIC_FACET_SELECTION,
			Boolean.valueOf(basicFacetSelection));
	}

	public void setCollapse(Collapse collapse) {
		_collapse = collapse;
	}

	public void setCompanyId(Long companyId) {
		_searchContext.setCompanyId(GetterUtil.getLong(companyId));
	}

	public void setConnectionId(String connectionId) {
		_connectionId = connectionId;
	}

	public void setEmptySearchEnabled(boolean emptySearchEnabled) {
		_emptySearchEnabled = emptySearchEnabled;

		_searchContext.setAttribute(
			SearchContextAttributes.ATTRIBUTE_KEY_EMPTY_SEARCH,
			Boolean.valueOf(emptySearchEnabled));
	}

	public void setExplain(boolean explain) {
		_explain = explain;
	}

	public void setFacetSampleSize(Integer facetSampleSize) {
		_facetSampleSize = facetSampleSize;
	}

	public void setFederatedSearchKey(String federatedSearchKey) {
		_federatedSearchKey = federatedSearchKey;
	}

	public void setFetchSource(boolean fetchSource) {
		_fetchSource = fetchSource;
	}

	public void setFetchSourceExcludes(String[] fetchSourceExcludes) {
		_fetchSourceExcludes = fetchSourceExcludes;
	}

	public void setFetchSourceIncludes(String[] fetchSourceIncludes) {
		_fetchSourceIncludes = fetchSourceIncludes;
	}

	public void setFrom(Integer from) {
		_setEnd(GetterUtil.getInteger(from), getSize());
		_searchContext.setStart(GetterUtil.getInteger(from, QueryUtil.ALL_POS));
	}

	public void setGroupByRequests(GroupByRequest... groupByRequests) {
		_groupByRequests.clear();

		Collections.addAll(_groupByRequests, groupByRequests);
	}

	public void setGroupIds(long... groupIds) {
		_searchContext.setGroupIds(groupIds);
	}

	public void setHighlight(Highlight highlight) {
		_highlight = highlight;
	}

	public void setHighlightEnabled(boolean highlightEnabled) {
		QueryConfig queryConfig = _searchContext.getQueryConfig();

		queryConfig.setHighlightEnabled(highlightEnabled);
	}

	public void setHighlightFields(String... highlightFields) {
		QueryConfig queryConfig = _searchContext.getQueryConfig();

		queryConfig.setHighlightFieldNames(highlightFields);
	}

	public void setIncludeResponseString(boolean includeResponseString) {
		_includeResponseString = includeResponseString;
	}

	public void setIndexes(String... indexes) {
		QueryConfig queryConfig = _searchContext.getQueryConfig();

		queryConfig.setSelectedIndexNames(indexes);
	}

	public void setLocale(Locale locale) {
		_searchContext.setLocale(locale);
	}

	public void setModelIndexerClassNames(String... classNames) {
		_modelIndexerClassNames.clear();

		Collections.addAll(_modelIndexerClassNames, classNames);
	}

	public void setOwnerUserId(Long userId) {
		_searchContext.setOwnerUserId(GetterUtil.getLong(userId));
	}

	public void setPaginationStartParameterName(
		String paginationStartParameterName) {

		_paginationStartParameterName = paginationStartParameterName;
	}

	public void setPostFilterQuery(Query query) {
		_postFilterQuery = query;
	}

	public void setQuery(Query query) {
		_query = query;
	}

	public void setQueryString(String queryString) {
		_searchContext.setKeywords(queryString);
	}

	public void setRescores(List<Rescore> rescores) {
		_rescores = rescores;
	}

	public void setRetainFacetSelections(boolean retainFacetSelections) {
		_retainFacetSelections = retainFacetSelections;

		_searchContext.setAttribute(
			SearchContextAttributes.ATTRIBUTE_KEY_RETAIN_FACET_SELECTIONS,
			Boolean.valueOf(retainFacetSelections));
	}

	public void setSelectedFieldNames(String... selectedFieldNames) {
		QueryConfig queryConfig = _searchContext.getQueryConfig();

		queryConfig.setSelectedFieldNames(selectedFieldNames);
	}

	public void setSize(Integer size) {
		if (size == null) {
			_searchContext.setEnd(QueryUtil.ALL_POS);

			return;
		}

		_setEnd(_getStart(), size);
	}

	public void setSorts(Sort... sorts) {
		_sorts.clear();

		Collections.addAll(_sorts, sorts);
	}

	public void setStatsRequests(StatsRequest... statsRequests) {
		_statsRequests.clear();

		Collections.addAll(_statsRequests, statsRequests);
	}

	public void setStoredFields(String... storedFields) {
		_storedFields = storedFields;
	}

	public void setTrackTotalHitsLimit(Integer trackTotalHitsLimit) {
		_trackTotalHitsLimit = trackTotalHitsLimit;
	}

	private int _getStart() {
		return Math.max(_searchContext.getStart(), 0);
	}

	private void _setEnd(int start, Integer size) {
		if (start < 0) {
			throw new IllegalArgumentException("Invalid \"from\" " + start);
		}

		if (size == null) {
			return;
		}

		if (size < 0) {
			throw new IllegalArgumentException("Invalid \"size\" " + size);
		}

		if (size > (Integer.MAX_VALUE - start)) {
			throw new IllegalArgumentException(
				StringBundler.concat(
					"Invalid \"from\" ", start, " and \"size\" ", size));
		}

		_searchContext.setEnd(start + size);
	}

	private final Map<String, Aggregation> _aggregationsMap =
		new LinkedHashMap<>();
	private boolean _basicFacetSelection;
	private Collapse _collapse;
	private final List<ComplexQueryPart> _complexQueryParts = new ArrayList<>();
	private String _connectionId;
	private boolean _emptySearchEnabled;
	private final List<String> _excludeContributors = new ArrayList<>();
	private boolean _explain;
	private Integer _facetSampleSize;
	private String _federatedSearchKey;
	private final Map<String, SearchRequest> _federatedSearchRequestsMap =
		new LinkedHashMap<>();
	private Boolean _fetchSource;
	private String[] _fetchSourceExcludes;
	private String[] _fetchSourceIncludes;
	private final List<GroupByRequest> _groupByRequests = new ArrayList<>();
	private Highlight _highlight;
	private final List<String> _includeContributors = new ArrayList<>();
	private boolean _includeResponseString;
	private final List<String> _modelIndexerClassNames = new ArrayList<>();
	private String _paginationStartParameterName;
	private final Map<String, PipelineAggregation> _pipelineAggregationsMap =
		new LinkedHashMap<>();
	private final List<ComplexQueryPart> _postFilterComplexQueryParts =
		new ArrayList<>();
	private Query _postFilterQuery;
	private Query _query;
	private Query _rescoreQuery;
	private List<Rescore> _rescores = new ArrayList<>();
	private boolean _retainFacetSelections;
	private final SearchContext _searchContext;
	private final List<Sort> _sorts = new ArrayList<>();
	private final List<StatsRequest> _statsRequests = new ArrayList<>();
	private String[] _storedFields;
	private Integer _trackTotalHitsLimit;

}