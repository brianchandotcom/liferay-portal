/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.searcher;

import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.search.SearchContext;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

/**
 * @author Joshua Cords
 */
public class SearchRequestTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	public void testSearchContextSetStartAndEnd() {
		SearchContext searchContext = new SearchContext();

		SearchRequest searchRequest = new SearchRequest(searchContext);

		_assertWindow(0, searchContext, searchRequest, 5);

		searchContext.setStart(3);

		_assertWindow(3, searchContext, searchRequest, 2);

		searchContext.setEnd(15);

		_assertWindow(3, searchContext, searchRequest, 12);

		searchContext.setEnd(QueryUtil.ALL_POS);

		_assertUnboundedEnd(3, searchContext, searchRequest);

		searchContext.setStart(QueryUtil.ALL_POS);

		Assert.assertEquals(QueryUtil.ALL_POS, searchContext.getEnd());
		Assert.assertEquals(QueryUtil.ALL_POS, searchContext.getStart());

		Assert.assertNull(searchRequest.getFrom());
		Assert.assertNull(searchRequest.getSize());

		searchContext.setEnd(5);

		_assertUnboundedStart(searchContext, searchRequest, 5);

		searchRequest.setFrom(0);
		searchRequest.setSize(8);

		searchContext.setEnd(22);
		searchContext.setStart(10);

		_assertWindow(10, searchContext, searchRequest, 12);
	}

	@Test
	public void testSetFromAndSize() {
		SearchContext searchContext = new SearchContext();

		SearchRequest searchRequest = new SearchRequest(searchContext);

		searchRequest.setFrom(10);

		_assertWindow(10, searchContext, searchRequest, 5);

		searchRequest.setFrom(null);

		_assertUnboundedStart(searchContext, searchRequest, 5);

		searchRequest.setSize(20);

		_assertUnboundedStart(searchContext, searchRequest, 20);

		searchRequest.setFrom(10);

		_assertWindow(10, searchContext, searchRequest, 20);

		searchRequest.setFrom(30);
		searchRequest.setSize(40);

		_assertWindow(30, searchContext, searchRequest, 40);

		searchRequest.setSize(0);

		_assertWindow(30, searchContext, searchRequest, 0);
	}

	@Test
	public void testSetFromAndSizeWithOverflowingValues() {
		SearchContext searchContext = new SearchContext();

		SearchRequest searchRequest = new SearchRequest(searchContext);

		searchRequest.setSize(Integer.MAX_VALUE);

		try {
			searchRequest.setFrom(1);

			Assert.fail();
		}
		catch (IllegalArgumentException illegalArgumentException) {
			_assertWindow(0, searchContext, searchRequest, Integer.MAX_VALUE);
		}

		searchRequest.setSize(5);

		_assertWindow(0, searchContext, searchRequest, 5);

		searchRequest.setFrom(10);

		try {
			searchRequest.setSize(Integer.MAX_VALUE);

			Assert.fail();
		}
		catch (IllegalArgumentException illegalArgumentException) {
			_assertWindow(10, searchContext, searchRequest, 5);
		}
	}

	@Test
	public void testSetFromWithNegativeFrom() {
		SearchContext searchContext = new SearchContext();

		SearchRequest searchRequest = new SearchRequest(searchContext);

		try {
			searchRequest.setFrom(-1);

			Assert.fail();
		}
		catch (IllegalArgumentException illegalArgumentException) {
			_assertWindow(0, searchContext, searchRequest, 5);
		}
	}

	@Test
	public void testSetFromWithUnboundedSearchContext() {
		SearchContext searchContext = _getUnboundedSearchContext();

		SearchRequest searchRequest = new SearchRequest(searchContext);

		searchRequest.setFrom(10);

		_assertUnboundedEnd(10, searchContext, searchRequest);
	}

	@Test
	public void testSetSizeWithNegativeSize() {
		SearchContext searchContext = new SearchContext();

		SearchRequest searchRequest = new SearchRequest(searchContext);

		try {
			searchRequest.setSize(-1);

			Assert.fail();
		}
		catch (IllegalArgumentException illegalArgumentException) {
			_assertWindow(0, searchContext, searchRequest, 5);
		}
	}

	@Test
	public void testSetSizeWithNullSize() {
		SearchContext searchContext = new SearchContext();

		SearchRequest searchRequest = new SearchRequest(searchContext);

		searchRequest.setFrom(10);
		searchRequest.setSize(null);

		_assertUnboundedEnd(10, searchContext, searchRequest);

		searchRequest.setSize(5);

		_assertWindow(10, searchContext, searchRequest, 5);
	}

	@Test
	public void testSetSizeWithUnboundedSearchContext() {
		SearchContext searchContext = _getUnboundedSearchContext();

		SearchRequest searchRequest = new SearchRequest(searchContext);

		searchRequest.setSize(20);

		_assertUnboundedStart(searchContext, searchRequest, 20);
	}

	private void _assertUnboundedEnd(
		int from, SearchContext searchContext, SearchRequest searchRequest) {

		Assert.assertEquals(QueryUtil.ALL_POS, searchContext.getEnd());
		Assert.assertEquals(from, searchContext.getStart());
		Assert.assertEquals(Integer.valueOf(from), searchRequest.getFrom());
		Assert.assertNull(searchRequest.getSize());
	}

	private void _assertUnboundedStart(
		SearchContext searchContext, SearchRequest searchRequest, int size) {

		Assert.assertEquals(size, searchContext.getEnd());
		Assert.assertEquals(QueryUtil.ALL_POS, searchContext.getStart());
		Assert.assertNull(searchRequest.getFrom());
		Assert.assertEquals(Integer.valueOf(size), searchRequest.getSize());
	}

	private void _assertWindow(
		int from, SearchContext searchContext, SearchRequest searchRequest,
		int size) {

		Assert.assertEquals(from + size, searchContext.getEnd());
		Assert.assertEquals(from, searchContext.getStart());
		Assert.assertEquals(Integer.valueOf(from), searchRequest.getFrom());
		Assert.assertEquals(Integer.valueOf(size), searchRequest.getSize());
	}

	private SearchContext _getUnboundedSearchContext() {
		SearchContext searchContext = new SearchContext();

		searchContext.setEnd(QueryUtil.ALL_POS);
		searchContext.setStart(QueryUtil.ALL_POS);

		return searchContext;
	}

}