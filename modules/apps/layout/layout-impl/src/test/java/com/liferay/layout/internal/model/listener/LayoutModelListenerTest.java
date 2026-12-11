/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.layout.internal.model.listener;

import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.LayoutWrapper;
import com.liferay.portal.kernel.module.util.SystemBundleUtil;
import com.liferay.portal.kernel.search.Indexer;
import com.liferay.portal.kernel.search.IndexerPostProcessor;
import com.liferay.portal.kernel.search.IndexerRegistry;
import com.liferay.portal.kernel.search.dummy.DummyIndexer;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Set;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.osgi.framework.BundleContext;
import org.osgi.framework.ServiceRegistration;

/**
 * @author Shuyang Zhou
 */
public class LayoutModelListenerTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() {
		BundleContext bundleContext = SystemBundleUtil.getBundleContext();

		_serviceRegistration = bundleContext.registerService(
			IndexerRegistry.class,
			new IndexerRegistry() {

				@Override
				public <T> Indexer<T> getIndexer(Class<T> clazz) {
					return getIndexer(clazz.getName());
				}

				@Override
				public <T> Indexer<T> getIndexer(String className) {
					return (Indexer<T>)_indexer;
				}

				@Override
				public List<IndexerPostProcessor> getIndexerPostProcessors(
					Indexer<?> indexer) {

					return Collections.emptyList();
				}

				@Override
				public List<IndexerPostProcessor> getIndexerPostProcessors(
					String className) {

					return Collections.emptyList();
				}

				@Override
				public Set<Indexer<?>> getIndexers() {
					return Collections.emptySet();
				}

				@Override
				public <T> Indexer<T> nullSafeGetIndexer(Class<T> clazz) {
					return nullSafeGetIndexer(clazz.getName());
				}

				@Override
				public <T> Indexer<T> nullSafeGetIndexer(String className) {
					Indexer<T> indexer = getIndexer(className);

					if (indexer == null) {
						return (Indexer<T>)new DummyIndexer();
					}

					return indexer;
				}

			},
			null);
	}

	@After
	public void tearDown() {
		_serviceRegistration.unregister();
	}

	@Test
	public void testOnAfterUpdate() {
		_testOnAfterUpdateWithIndexer();

		_layoutModelListener.onAfterUpdate(
			_getLayout(new Date(0)), _getLayout(new Date(1)));
	}

	private Layout _getLayout(Date modifiedDate) {
		return new LayoutWrapper(null) {

			@Override
			public Date getModifiedDate() {
				return modifiedDate;
			}

			@Override
			public int getPriority() {
				return 0;
			}

		};
	}

	private void _testOnAfterUpdateWithIndexer() {
		Object[] reindexedObjects = new Object[1];

		_indexer = new DummyIndexer() {

			@Override
			public void reindex(Object object) {
				reindexedObjects[0] = object;
			}

		};

		try {
			Layout layout = _getLayout(new Date(1));

			_layoutModelListener.onAfterUpdate(_getLayout(new Date(0)), layout);

			Assert.assertSame(layout, reindexedObjects[0]);
		}
		finally {
			_indexer = null;
		}
	}

	private Indexer<?> _indexer;
	private final LayoutModelListener _layoutModelListener =
		new LayoutModelListener();
	private ServiceRegistration<IndexerRegistry> _serviceRegistration;

}