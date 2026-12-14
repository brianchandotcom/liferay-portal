/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.change.tracking.internal.closure;

import com.liferay.change.tracking.closure.CTClosure;
import com.liferay.change.tracking.internal.reference.TableReferenceDefinitionManager;
import com.liferay.change.tracking.model.CTEntry;
import com.liferay.change.tracking.service.CTEntryLocalService;
import com.liferay.change.tracking.service.persistence.CTCollectionPersistence;
import com.liferay.portal.cache.test.util.TestPortalCache;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.Mockito;

/**
 * @author Pei-Jung Lan
 */
public class CTClosureFactoryImplTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() {
		TableReferenceDefinitionManager tableReferenceDefinitionManager =
			Mockito.mock(TableReferenceDefinitionManager.class);

		Mockito.when(
			tableReferenceDefinitionManager.getCombinedTableReferenceInfos(
				Mockito.anyLong())
		).thenReturn(
			Collections.emptyMap()
		);

		ReflectionTestUtil.setFieldValue(
			_ctClosureFactoryImpl, "_tableReferenceDefinitionManager",
			tableReferenceDefinitionManager);

		CTEntryLocalService ctEntryLocalService = Mockito.mock(
			CTEntryLocalService.class);

		Mockito.when(
			ctEntryLocalService.getCTCollectionCTEntries(Mockito.anyLong())
		).thenAnswer(
			invocation -> {
				_buildsCount.incrementAndGet();

				Assert.assertTrue(
					_buildCountDownLatch.await(
						_TIMEOUT_SECONDS, TimeUnit.SECONDS));

				RuntimeException runtimeException =
					_buildRuntimeExceptionAtomicReference.getAndSet(null);

				if (runtimeException != null) {
					throw runtimeException;
				}

				return Collections.<CTEntry>emptyList();
			}
		);

		ReflectionTestUtil.setFieldValue(
			_ctClosureFactoryImpl, "_ctEntryLocalService", ctEntryLocalService);

		ReflectionTestUtil.setFieldValue(
			_ctClosureFactoryImpl, "_ctClosuresPortalCache",
			new TestPortalCache<>(RandomTestUtil.randomString()));

		ReflectionTestUtil.setFieldValue(
			_ctClosureFactoryImpl, "_ctCollectionPersistence",
			Mockito.mock(CTCollectionPersistence.class));
	}

	@After
	public void tearDown() throws Exception {
		_buildCountDownLatch.countDown();

		for (Thread thread : _threads) {
			thread.join(TimeUnit.SECONDS.toMillis(_TIMEOUT_SECONDS));
		}
	}

	@Test
	public void testCreate() {
		_buildCountDownLatch.countDown();

		CTClosure ctClosure = _ctClosureFactoryImpl.create(
			_CT_COLLECTION_ID, _CLASS_NAME_ID);

		Assert.assertSame(
			ctClosure,
			_ctClosureFactoryImpl.create(_CT_COLLECTION_ID, _CLASS_NAME_ID));

		Assert.assertEquals(1, _buildsCount.get());

		Assert.assertNotSame(
			ctClosure,
			_ctClosureFactoryImpl.create(
				_CT_COLLECTION_ID, RandomTestUtil.randomLong()));
		Assert.assertEquals(2, _buildsCount.get());
	}

	@Test
	public void testCreateAfterClearCacheDuringBuild() throws Exception {
		AtomicReference<CTClosure> ctClosureAtomicReference =
			new AtomicReference<>();

		Thread thread = _startThread(
			() -> ctClosureAtomicReference.set(
				_ctClosureFactoryImpl.create(
					_CT_COLLECTION_ID, _CLASS_NAME_ID)));

		_waitForBuildsCount(1);

		_ctClosureFactoryImpl.clearCache(_CT_COLLECTION_ID);

		_buildCountDownLatch.countDown();

		thread.join(TimeUnit.SECONDS.toMillis(_TIMEOUT_SECONDS));

		Assert.assertNotNull(ctClosureAtomicReference.get());

		CTClosure ctClosure = _ctClosureFactoryImpl.create(
			_CT_COLLECTION_ID, _CLASS_NAME_ID);

		Assert.assertNotSame(ctClosureAtomicReference.get(), ctClosure);

		Assert.assertEquals(2, _buildsCount.get());

		Assert.assertSame(
			ctClosure,
			_ctClosureFactoryImpl.create(_CT_COLLECTION_ID, _CLASS_NAME_ID));
		Assert.assertEquals(2, _buildsCount.get());
	}

	@Test
	public void testCreateAfterFailedBuild() {
		RuntimeException runtimeException1 = new RuntimeException();

		_buildRuntimeExceptionAtomicReference.set(runtimeException1);

		_buildCountDownLatch.countDown();

		try {
			_ctClosureFactoryImpl.create(_CT_COLLECTION_ID, _CLASS_NAME_ID);

			Assert.fail();
		}
		catch (RuntimeException runtimeException2) {
			Assert.assertSame(runtimeException1, runtimeException2);
		}

		Assert.assertNotNull(
			_ctClosureFactoryImpl.create(_CT_COLLECTION_ID, _CLASS_NAME_ID));
		Assert.assertEquals(2, _buildsCount.get());
	}

	@Test
	public void testCreateConcurrently() throws Exception {
		List<CTClosure> ctClosures = Collections.synchronizedList(
			new ArrayList<>());
		int threadsCount = 10;

		for (int i = 0; i < threadsCount; i++) {
			_startThread(
				() -> ctClosures.add(
					_ctClosureFactoryImpl.create(
						_CT_COLLECTION_ID, _CLASS_NAME_ID)));
		}

		_waitForWaitingThreads();

		_buildCountDownLatch.countDown();

		for (Thread thread : _threads) {
			thread.join(TimeUnit.SECONDS.toMillis(_TIMEOUT_SECONDS));
		}

		Assert.assertEquals(1, _buildsCount.get());
		Assert.assertEquals(
			ctClosures.toString(), threadsCount, ctClosures.size());

		for (CTClosure ctClosure : ctClosures) {
			Assert.assertSame(ctClosures.get(0), ctClosure);
		}
	}

	private boolean _isWaiting(Thread thread) {
		Thread.State state = thread.getState();

		if ((state == Thread.State.TIMED_WAITING) ||
			(state == Thread.State.WAITING)) {

			return true;
		}

		return false;
	}

	private Thread _startThread(Runnable runnable) {
		Thread thread = new Thread(runnable);

		_threads.add(thread);

		thread.start();

		return thread;
	}

	private void _waitForBuildsCount(int buildsCount) throws Exception {
		long deadline =
			System.currentTimeMillis() +
				TimeUnit.SECONDS.toMillis(_TIMEOUT_SECONDS);

		while (_buildsCount.get() < buildsCount) {
			Assert.assertTrue(System.currentTimeMillis() < deadline);

			Thread.sleep(10);
		}
	}

	private void _waitForWaitingThreads() throws Exception {
		long deadline =
			System.currentTimeMillis() +
				TimeUnit.SECONDS.toMillis(_TIMEOUT_SECONDS);

		for (Thread thread : _threads) {
			while (!_isWaiting(thread)) {
				Assert.assertTrue(System.currentTimeMillis() < deadline);

				Thread.sleep(10);
			}
		}
	}

	private static final long _CLASS_NAME_ID = RandomTestUtil.randomLong();

	private static final long _CT_COLLECTION_ID = RandomTestUtil.randomLong();

	private static final long _TIMEOUT_SECONDS = 30;

	private final CountDownLatch _buildCountDownLatch = new CountDownLatch(1);
	private final AtomicReference<RuntimeException>
		_buildRuntimeExceptionAtomicReference = new AtomicReference<>();
	private final AtomicInteger _buildsCount = new AtomicInteger();
	private final CTClosureFactoryImpl _ctClosureFactoryImpl =
		new CTClosureFactoryImpl();
	private final List<Thread> _threads = Collections.synchronizedList(
		new ArrayList<>());

}