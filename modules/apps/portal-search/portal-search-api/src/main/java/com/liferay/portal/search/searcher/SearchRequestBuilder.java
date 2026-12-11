/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.searcher;

import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.portal.kernel.search.SearchContext;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.search.aggregation.Aggregation;
import com.liferay.portal.search.aggregation.pipeline.PipelineAggregation;
import com.liferay.portal.search.collapse.Collapse;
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
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Builds a search request that can be used for executing a search.
 *
 * @author André de Oliveira
 */
public class SearchRequestBuilder {

	public SearchRequestBuilder() {
		this(new SearchContext());
	}

	public SearchRequestBuilder(SearchContext searchContext) {
		_searchContext = searchContext;

		_facetContext = new FacetContext(searchContext);
	}

	public SearchRequestBuilder(SearchRequest searchRequest) {
		this(
			new SearchRequest(
				searchRequest
			).getSearchContext());
	}

	public SearchRequestBuilder addAggregation(Aggregation aggregation) {
		_withSearchRequest(
			searchRequest -> searchRequest.addAggregation(aggregation));

		return this;
	}

	public SearchRequestBuilder addComplexQueryPart(
		ComplexQueryPart complexQueryPart) {

		if (complexQueryPart != null) {
			_withSearchRequest(
				searchRequest -> searchRequest.addComplexQueryPart(
					complexQueryPart));
		}

		return this;
	}

	public SearchRequestBuilder addFederatedSearchRequest(
		SearchRequest searchRequest) {

		_addFederatedSearchRequests(Arrays.asList(searchRequest));

		return this;
	}

	public SearchRequestBuilder addIndex(String index) {
		_withSearchRequest(searchRequest -> searchRequest.addIndex(index));

		return this;
	}

	public SearchRequestBuilder addPipelineAggregation(
		PipelineAggregation pipelineAggregation) {

		_withSearchRequest(
			searchRequest -> searchRequest.addPipelineAggregation(
				pipelineAggregation));

		return this;
	}

	public SearchRequestBuilder addPostFilterQueryPart(
		ComplexQueryPart complexQueryPart) {

		if (complexQueryPart != null) {
			_withSearchRequest(
				searchRequest -> searchRequest.addPostFilterQueryPart(
					complexQueryPart));
		}

		return this;
	}

	public SearchRequestBuilder addRescore(Rescore rescore) {
		_withSearchRequest(searchRequest -> searchRequest.addRescore(rescore));

		return this;
	}

	/**
	 * Adds fields to include in the search results as a map of keys and values.
	 *
	 * @param  selectedFieldNames the names of the fields to return
	 * @return the search request builder
	 */
	public SearchRequestBuilder addSelectedFieldNames(
		String... selectedFieldNames) {

		_withSearchRequest(
			searchRequest -> searchRequest.addSelectedFieldNames(
				selectedFieldNames));

		return this;
	}

	public SearchRequestBuilder addSort(Sort sort) {
		_withSearchRequest(searchRequest -> searchRequest.addSort(sort));

		return this;
	}

	public SearchRequestBuilder basicFacetSelection(
		boolean basicFacetSelection) {

		_withSearchRequest(
			searchRequest -> searchRequest.setBasicFacetSelection(
				basicFacetSelection));

		return this;
	}

	/**
	 * Builds the search request.
	 *
	 * @return the search request
	 */
	public SearchRequest build() {
		basicFacetSelection(
			SearchRequest.isBasicFacetSelection(_searchContext));

		_addFederatedSearchRequests(_buildFederatedSearchRequests());

		return _withSearchRequestGet(Function.identity());
	}

	public SearchRequestBuilder collapse(Collapse collapse) {
		_withSearchRequest(
			searchRequest -> searchRequest.setCollapse(collapse));

		return this;
	}

	public SearchRequestBuilder companyId(Long companyId) {
		_withSearchRequest(
			searchRequest -> searchRequest.setCompanyId(companyId));

		return this;
	}

	public SearchRequestBuilder connectionId(String connectionId) {
		_withSearchRequest(
			searchRequest -> searchRequest.setConnectionId(connectionId));

		return this;
	}

	public SearchRequestBuilder emptySearchEnabled(boolean emptySearchEnabled) {
		_withSearchRequest(
			searchRequest -> searchRequest.setEmptySearchEnabled(
				emptySearchEnabled));

		return this;
	}

	public SearchRequestBuilder entryClassNames(String... entryClassNames) {
		_withSearchRequest(
			searchRequest -> searchRequest.addEntryClassNames(entryClassNames));

		return this;
	}

	public SearchRequestBuilder excludeContributors(String... ids) {
		_withSearchRequest(
			searchRequest -> searchRequest.addExcludeContributors(ids));

		return this;
	}

	/**
	 * Enables explanation of how each hit's score was computed.
	 *
	 * @param  explain whether to explain scores
	 * @return the search request builder
	 */
	public SearchRequestBuilder explain(boolean explain) {
		_withSearchRequest(searchRequest -> searchRequest.setExplain(explain));

		return this;
	}

	/**
	 * Sets the number of top scoring documents per shard that facet counts are
	 * computed on. The search engine connector limits this value to its track
	 * total hits limit.
	 *
	 * @param  facetSampleSize the facet sample size, or <code>null</code> to
	 *         compute facets on every matching document
	 * @return the search request builder
	 */
	public SearchRequestBuilder facetSampleSize(Integer facetSampleSize) {
		_withSearchRequest(
			searchRequest -> searchRequest.setFacetSampleSize(facetSampleSize));

		return this;
	}

	public SearchRequestBuilder federatedSearchKey(String federatedSearchKey) {
		_withSearchRequest(
			searchRequest -> searchRequest.setFederatedSearchKey(
				federatedSearchKey));

		return this;
	}

	public SearchRequestBuilder fetchSource(boolean fetchSource) {
		_withSearchRequest(
			searchRequest -> searchRequest.setFetchSource(fetchSource));

		return this;
	}

	public SearchRequestBuilder fetchSourceExcludes(
		String[] fetchSourceExcludes) {

		_withSearchRequest(
			searchRequest -> searchRequest.setFetchSourceExcludes(
				fetchSourceExcludes));

		return this;
	}

	public SearchRequestBuilder fetchSourceIncludes(
		String[] fetchSourceIncludes) {

		_withSearchRequest(
			searchRequest -> searchRequest.setFetchSourceIncludes(
				fetchSourceIncludes));

		return this;
	}

	public SearchRequestBuilder fields(String... fields) {
		_withSearchRequest(
			searchRequest -> searchRequest.setSelectedFieldNames(fields));

		return this;
	}

	public SearchRequestBuilder from(Integer from) {
		_withSearchRequest(searchRequest -> searchRequest.setFrom(from));

		return this;
	}

	public SearchRequestBuilder getFederatedSearchRequestBuilder(
		String federatedSearchKey) {

		if (Validator.isBlank(federatedSearchKey)) {
			return this;
		}

		return _federatedSearchRequestBuildersMap.computeIfAbsent(
			federatedSearchKey, this::_newFederatedSearchRequestBuilder);
	}

	/**
	 * Provides a top hits aggregations for each of the specified fields.
	 *
	 * @param  groupByRequests the grouping that is enabled for each field
	 * @return the search request builder
	 * @review
	 */
	public SearchRequestBuilder groupByRequests(
		GroupByRequest... groupByRequests) {

		_withSearchRequest(
			searchRequest -> searchRequest.setGroupByRequests(groupByRequests));

		return this;
	}

	public SearchRequestBuilder groupIds(long... groupIds) {
		_withSearchRequest(
			searchRequest -> searchRequest.setGroupIds(groupIds));

		return this;
	}

	public SearchRequestBuilder highlight(Highlight highlight) {
		_withSearchRequest(
			searchRequest -> searchRequest.setHighlight(highlight));

		return this;
	}

	public SearchRequestBuilder highlightEnabled(boolean highlightEnabled) {
		_withSearchRequest(
			searchRequest -> searchRequest.setHighlightEnabled(
				highlightEnabled));

		return this;
	}

	public SearchRequestBuilder highlightFields(String... highlightFields) {
		_withSearchRequest(
			searchRequest -> searchRequest.setHighlightFields(highlightFields));

		return this;
	}

	public SearchRequestBuilder includeContributors(String... ids) {
		_withSearchRequest(
			searchRequest -> searchRequest.addIncludeContributors(ids));

		return this;
	}

	/**
	 * Enables inclusion of the search engine's response string with the
	 * returned results.
	 *
	 * @param  includeResponseString whether to include the response string
	 * @return the search request builder
	 */
	public SearchRequestBuilder includeResponseString(
		boolean includeResponseString) {

		_withSearchRequest(
			searchRequest -> searchRequest.setIncludeResponseString(
				includeResponseString));

		return this;
	}

	public SearchRequestBuilder indexes(String... indexes) {
		_withSearchRequest(searchRequest -> searchRequest.setIndexes(indexes));

		return this;
	}

	public SearchRequestBuilder locale(Locale locale) {
		_withSearchRequest(searchRequest -> searchRequest.setLocale(locale));

		return this;
	}

	public SearchRequestBuilder modelIndexerClassNames(String... classNames) {
		_withSearchRequest(
			searchRequest -> searchRequest.setModelIndexerClassNames(
				classNames));

		return this;
	}

	public SearchRequestBuilder modelIndexerClasses(Class<?>... classes) {
		_withSearchRequest(
			searchRequest -> searchRequest.setModelIndexerClassNames(
				TransformUtil.transform(
					classes, Class::getCanonicalName, String.class)));

		return this;
	}

	public SearchRequestBuilder ownerUserId(Long userId) {
		_withSearchRequest(
			searchRequest -> searchRequest.setOwnerUserId(userId));

		return this;
	}

	public void paginationStartParameterName(
		String paginationStartParameterName) {

		_withSearchRequest(
			searchRequest -> searchRequest.setPaginationStartParameterName(
				paginationStartParameterName));
	}

	public SearchRequestBuilder postFilterQuery(Query query) {
		_withSearchRequest(
			searchRequest -> searchRequest.setPostFilterQuery(query));

		return this;
	}

	public SearchRequestBuilder query(Query query) {
		_withSearchRequest(searchRequest -> searchRequest.setQuery(query));

		return this;
	}

	public SearchRequestBuilder queryString(String queryString) {
		_withSearchRequest(
			searchRequest -> searchRequest.setQueryString(queryString));

		return this;
	}

	/**
	 * @deprecated As of Athanasius (7.3.x), replaced by {@link #rescores(List)}
	 */
	@Deprecated
	public SearchRequestBuilder rescoreQuery(Query rescoreQuery) {
		return this;
	}

	/**
	 * Provides secondary queries to reorder the top documents returned.
	 *
	 * @param  rescores the rescore queries
	 * @return the search request builder
	 */
	public SearchRequestBuilder rescores(List<Rescore> rescores) {
		_withSearchRequest(
			searchRequest -> searchRequest.setRescores(rescores));

		return this;
	}

	public SearchRequestBuilder retainFacetSelections(
		boolean retainFacetSelections) {

		_withSearchRequest(
			searchRequest -> searchRequest.setRetainFacetSelections(
				retainFacetSelections));

		return this;
	}

	public SearchRequestBuilder size(Integer size) {
		_withSearchRequest(searchRequest -> searchRequest.setSize(size));

		return this;
	}

	public SearchRequestBuilder sorts(Sort... sorts) {
		_withSearchRequest(searchRequest -> searchRequest.setSorts(sorts));

		return this;
	}

	/**
	 * Provides the metric aggregations to be computed for each field.
	 *
	 * @param  statsRequests the stats that are enabled for each field
	 * @return the search request builder
	 */
	public SearchRequestBuilder statsRequests(StatsRequest... statsRequests) {
		_withSearchRequest(
			searchRequest -> searchRequest.setStatsRequests(statsRequests));

		return this;
	}

	public SearchRequestBuilder storedFields(String... storedFields) {
		_withSearchRequest(
			searchRequest -> searchRequest.setStoredFields(storedFields));

		return this;
	}

	public SearchRequestBuilder trackTotalHitsLimit(
		Integer trackTotalHitsLimit) {

		_withSearchRequest(
			searchRequest -> searchRequest.setTrackTotalHitsLimit(
				trackTotalHitsLimit));

		return this;
	}

	public SearchRequestBuilder withFacetContext(
		Consumer<FacetContext> facetContextConsumer) {

		facetContextConsumer.accept(_facetContext);

		return this;
	}

	public <T> T withFacetContextGet(
		Function<FacetContext, T> facetContextFunction) {

		return facetContextFunction.apply(_facetContext);
	}

	public SearchRequestBuilder withSearchContext(
		Consumer<SearchContext> searchContextConsumer) {

		searchContextConsumer.accept(_searchContext);

		return this;
	}

	public <T> T withSearchContextGet(
		Function<SearchContext, T> searchContextFunction) {

		return searchContextFunction.apply(_searchContext);
	}

	public SearchRequestBuilder withSearchRequestBuilder(
		Consumer<SearchRequestBuilder>... searchRequestBuilderConsumers) {

		for (Consumer<SearchRequestBuilder> searchRequestBuilderConsumer :
				searchRequestBuilderConsumers) {

			searchRequestBuilderConsumer.accept(this);
		}

		return this;
	}

	private void _addFederatedSearchRequests(
		List<SearchRequest> searchRequests) {

		_withSearchRequest(
			searchRequest -> searchRequests.forEach(
				searchRequest::addFederatedSearchRequest));
	}

	private List<SearchRequest> _buildFederatedSearchRequests() {
		Collection<SearchRequestBuilder> searchRequestBuilders =
			_federatedSearchRequestBuildersMap.values();

		List<SearchRequest> searchRequests = new ArrayList<>(
			searchRequestBuilders.size());

		for (SearchRequestBuilder searchRequestBuilder :
				searchRequestBuilders) {

			searchRequests.add(searchRequestBuilder.build());
		}

		return searchRequests;
	}

	private SearchRequest _getSearchRequest(SearchContext searchContext) {
		SearchRequest searchRequest = (SearchRequest)searchContext.getAttribute(
			_SEARCH_CONTEXT_KEY_SEARCH_REQUEST);

		if (searchRequest != null) {
			return searchRequest;
		}

		return _setAttribute(
			searchContext, _SEARCH_CONTEXT_KEY_SEARCH_REQUEST,
			new SearchRequest(searchContext));
	}

	private SearchRequestBuilder _newFederatedSearchRequestBuilder(
		String federatedSearchKey) {

		SearchRequestBuilder searchRequestBuilder = new SearchRequestBuilder();

		return searchRequestBuilder.federatedSearchKey(
			federatedSearchKey
		).withSearchContext(
			searchContext -> {
				searchContext.setCompanyId(_searchContext.getCompanyId());
				searchContext.setLayout(_searchContext.getLayout());
				searchContext.setTimeZone(_searchContext.getTimeZone());
				searchContext.setUserId(_searchContext.getUserId());
			}
		);
	}

	private <T extends Serializable> T _setAttribute(
		SearchContext searchContext, String key, T value) {

		searchContext.setAttribute(key, value);

		return value;
	}

	private void _withSearchRequest(
		Consumer<SearchRequest> searchRequestConsumer) {

		synchronized (_searchContext) {
			searchRequestConsumer.accept(_getSearchRequest(_searchContext));
		}
	}

	private <T> T _withSearchRequestGet(
		Function<SearchRequest, T> searchRequestFunction) {

		synchronized (_searchContext) {
			return searchRequestFunction.apply(
				_getSearchRequest(_searchContext));
		}
	}

	private static final String _SEARCH_CONTEXT_KEY_SEARCH_REQUEST =
		"search.request";

	private final FacetContext _facetContext;
	private final Map<String, SearchRequestBuilder>
		_federatedSearchRequestBuildersMap = new LinkedHashMap<>();
	private final SearchContext _searchContext;

}