/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.digital.signature.internal.manager;

import com.liferay.digital.signature.exception.DSEnvelopeException;
import com.liferay.digital.signature.internal.http.DSHttp;
import com.liferay.digital.signature.manager.DSCustomFieldManager;
import com.liferay.digital.signature.model.DSDocument;
import com.liferay.digital.signature.model.DSEnvelope;
import com.liferay.digital.signature.model.DSRecipient;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.json.JSONFactoryImpl;
import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.exception.SystemException;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;
import com.liferay.portal.vulcan.pagination.Page;
import com.liferay.portal.vulcan.pagination.Pagination;

import java.time.LocalDateTime;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

/**
 * @author Brian I. Kim
 */
public class DSEnvelopeManagerImplTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() {
		JSONFactoryUtil jsonFactoryUtil = new JSONFactoryUtil();

		jsonFactoryUtil.setJSONFactory(new JSONFactoryImpl());
	}

	@Test
	public void testAddDSEnvelope() throws Exception {
		ReflectionTestUtil.setFieldValue(
			_dsEnvelopeManagerImpl, "_dsCustomFieldManager",
			Mockito.mock(DSCustomFieldManager.class));

		DSHttp dsHttp = _mockDSHttp(JSONFactoryUtil.createJSONObject());

		Mockito.when(
			dsHttp.get(
				Mockito.anyLong(), Mockito.anyLong(), Mockito.anyString())
		).thenReturn(
			JSONUtil.put(
				"errorCode", "ENVELOPE_DOES_NOT_EXIST"
			).put(
				"message", RandomTestUtil.randomString()
			)
		);

		String dsEnvelopeId = RandomTestUtil.randomString();

		Mockito.when(
			dsHttp.post(
				Mockito.anyLong(), Mockito.anyLong(), Mockito.eq("envelopes"),
				Mockito.any(JSONObject.class))
		).thenReturn(
			JSONUtil.put("envelopeId", dsEnvelopeId)
		);

		long companyId = RandomTestUtil.randomLong();
		long groupId = RandomTestUtil.randomLong();

		SystemException systemException = Assert.assertThrows(
			SystemException.class,
			() -> _dsEnvelopeManagerImpl.addDSEnvelope(
				companyId, groupId, new DSEnvelope()));

		Assert.assertEquals(
			"Unable to read digital signature envelope " + dsEnvelopeId,
			systemException.getMessage());

		Mockito.verify(
			dsHttp
		).put(
			Mockito.eq(companyId), Mockito.eq(groupId),
			Mockito.eq("envelopes/" + dsEnvelopeId),
			Mockito.any(JSONObject.class)
		);

		Mockito.when(
			dsHttp.put(
				Mockito.anyLong(), Mockito.anyLong(), Mockito.anyString(),
				Mockito.any(JSONObject.class))
		).thenReturn(
			JSONUtil.put(
				"errorCode", "ENVELOPE_CANNOT_VOID_INVALID_STATE"
			).put(
				"message", RandomTestUtil.randomString()
			)
		);

		systemException = Assert.assertThrows(
			SystemException.class,
			() -> _dsEnvelopeManagerImpl.addDSEnvelope(
				companyId, groupId, new DSEnvelope()));

		Throwable[] suppressedThrowables = systemException.getSuppressed();

		Assert.assertEquals(
			DSEnvelopeException.MustBeVoidable.class,
			suppressedThrowables[0].getClass());
		Assert.assertEquals(
			Arrays.toString(suppressedThrowables), 1,
			suppressedThrowables.length);
	}

	@Test
	public void testGetDSEnvelopesPage() throws Exception {
		long companyId = RandomTestUtil.randomLong();
		long groupId = RandomTestUtil.randomLong();
		List<String> locations = new ArrayList<>();

		JSONObject jsonObject = JSONFactoryUtil.createJSONObject(
			StringUtil.read(getClass(), "dependencies/envelopes.json"));

		_setDSHttp(companyId, groupId, jsonObject, locations);

		Page<DSEnvelope> dsEnvelopesPage =
			_dsEnvelopeManagerImpl.getDSEnvelopesPage(
				companyId, groupId, "2021-01-01", true, "contract", "asc",
				Pagination.of(2, 2), "sent");

		Assert.assertEquals(
			Collections.singletonList(
				StringBundler.concat(
					"envelopes?count=2&from_date=2021-01-01",
					"&folder_types=sentitems&start_position=2",
					"&include=custom_fields,documents,recipients&order=asc",
					"&search_text=contract&status=sent")),
			locations);
		Assert.assertEquals(5, dsEnvelopesPage.getTotalCount());

		List<DSEnvelope> dsEnvelopes =
			(List<DSEnvelope>)dsEnvelopesPage.getItems();

		Assert.assertEquals(
			Arrays.asList(
				"3f2e5a3c-6c1d-4b8e-9a8b-1c2d3e4f5a6b",
				"7a8b9c0d-1e2f-4a3b-8c4d-5e6f7a8b9c0d"),
			TransformUtil.transform(dsEnvelopes, DSEnvelope::getDSEnvelopeId));

		DSEnvelope dsEnvelope = dsEnvelopes.get(0);

		Assert.assertEquals(
			LocalDateTime.of(2026, 12, 1, 10, 15, 30, 123000000),
			dsEnvelope.getCreatedLocalDateTime());

		List<DSDocument> dsDocuments = dsEnvelope.getDSDocuments();

		DSDocument dsDocument = dsDocuments.get(0);

		Assert.assertEquals("1", dsDocument.getDSDocumentId());
		Assert.assertEquals("pdf", dsDocument.getFileExtension());
		Assert.assertEquals("Contract A.pdf", dsDocument.getName());

		List<DSRecipient> dsRecipients = dsEnvelope.getDSRecipients();

		DSRecipient dsRecipient = dsRecipients.get(0);

		Assert.assertEquals("1", dsRecipient.getDSRecipientId());
		Assert.assertEquals(
			"recipient.a@liferay.com", dsRecipient.getEmailAddress());
		Assert.assertEquals("Recipient A", dsRecipient.getName());
		Assert.assertEquals(1, dsRecipient.getRoutingOrder());
		Assert.assertEquals("sent", dsRecipient.getStatus());

		Assert.assertEquals(
			"Please sign contract A.", dsEnvelope.getEmailBlurb());
		Assert.assertEquals("Contract A subject", dsEnvelope.getEmailSubject());
		Assert.assertEquals("Contract A", dsEnvelope.getName());
		Assert.assertEquals(
			"sender.a@liferay.com", dsEnvelope.getSenderEmailAddress());
		Assert.assertEquals("sent", dsEnvelope.getStatus());

		dsEnvelope = dsEnvelopes.get(1);

		dsRecipients = dsEnvelope.getDSRecipients();

		dsRecipient = dsRecipients.get(0);

		Assert.assertEquals(
			LocalDateTime.of(2026, 12, 3, 9, 0),
			dsRecipient.getStatusLocalDateTime());

		Assert.assertEquals("Contract B", dsEnvelope.getName());
		Assert.assertEquals(
			"sender.b@liferay.com", dsEnvelope.getSenderEmailAddress());
		Assert.assertEquals("declined", dsEnvelope.getStatus());

		locations.clear();

		_dsEnvelopeManagerImpl.getDSEnvelopesPage(
			companyId, groupId, null, false, null, null, Pagination.of(1, 20),
			null);

		Assert.assertEquals(
			Collections.singletonList(
				"envelopes?count=20&from_date=2000-01-01&folder_types=" +
					"sentitems&start_position=0&include=custom_fields," +
						"recipients&order="),
			locations);

		locations.clear();

		JSONArray jsonArray = jsonObject.getJSONArray("envelopes");

		_setDSHttp(companyId, groupId, jsonArray.getJSONObject(1), locations);

		dsEnvelopesPage = _dsEnvelopeManagerImpl.getDSEnvelopesPage(
			companyId, groupId, null, false,
			"7a8b9c0d-1e2f-4a3b-8c4d-5e6f7a8b9c0d", null, Pagination.of(1, 2),
			null);

		Assert.assertEquals(
			Collections.singletonList(
				"envelopes/7a8b9c0d-1e2f-4a3b-8c4d-5e6f7a8b9c0d?include=" +
					"custom_fields,documents,recipients"),
			locations);
		Assert.assertEquals(1, dsEnvelopesPage.getTotalCount());

		Assert.assertEquals(
			Collections.singletonList("7a8b9c0d-1e2f-4a3b-8c4d-5e6f7a8b9c0d"),
			TransformUtil.transform(
				(List<DSEnvelope>)dsEnvelopesPage.getItems(),
				DSEnvelope::getDSEnvelopeId));

		_setDSHttp(
			companyId, groupId,
			JSONUtil.put(
				"errorCode", "ENVELOPE_DOES_NOT_EXIST"
			).put(
				"message", RandomTestUtil.randomString()
			),
			locations);

		dsEnvelopesPage = _dsEnvelopeManagerImpl.getDSEnvelopesPage(
			companyId, groupId, null, false,
			"7a8b9c0d-1e2f-4a3b-8c4d-5e6f7a8b9c0d", null, Pagination.of(1, 2),
			null);

		Assert.assertEquals(0, dsEnvelopesPage.getTotalCount());
		Assert.assertEquals(
			Collections.emptyList(),
			TransformUtil.transform(
				(List<DSEnvelope>)dsEnvelopesPage.getItems(),
				DSEnvelope::getDSEnvelopeId));
	}

	@Test
	public void testVoidDSEnvelope() throws Exception {
		DSHttp dsHttp = _mockDSHttp(JSONFactoryUtil.createJSONObject());

		long companyId = RandomTestUtil.randomLong();
		String dsEnvelopeId = RandomTestUtil.randomString();
		long groupId = RandomTestUtil.randomLong();
		String voidedReason = RandomTestUtil.randomString();

		_dsEnvelopeManagerImpl.voidDSEnvelope(
			companyId, dsEnvelopeId, groupId, voidedReason);

		ArgumentCaptor<JSONObject> argumentCaptor = ArgumentCaptor.forClass(
			JSONObject.class);

		Mockito.verify(
			dsHttp
		).put(
			Mockito.eq(companyId), Mockito.eq(groupId),
			Mockito.eq("envelopes/" + dsEnvelopeId), argumentCaptor.capture()
		);

		JSONObject jsonObject = argumentCaptor.getValue();

		Assert.assertEquals("voided", jsonObject.getString("status"));
		Assert.assertEquals(voidedReason, jsonObject.getString("voidedReason"));

		_mockDSHttp(
			JSONUtil.put(
				"errorCode", "ENVELOPE_CANNOT_VOID_INVALID_STATE"
			).put(
				"message", "Only envelopes in the sent state may be voided."
			));

		DSEnvelopeException.MustBeVoidable mustBeVoidable = Assert.assertThrows(
			DSEnvelopeException.MustBeVoidable.class,
			() -> _dsEnvelopeManagerImpl.voidDSEnvelope(
				companyId, dsEnvelopeId, groupId, voidedReason));

		Assert.assertEquals(
			StringBundler.concat(
				"Unable to void digital signature envelope ", dsEnvelopeId,
				": Only envelopes in the sent state may be voided."),
			mustBeVoidable.getMessage());

		_mockDSHttp(
			JSONUtil.put(
				"errorCode", "USER_AUTHENTICATION_FAILED"
			).put(
				"message", "One or both of Username and Password are invalid."
			));

		PortalException portalException = Assert.assertThrows(
			PortalException.class,
			() -> _dsEnvelopeManagerImpl.voidDSEnvelope(
				companyId, dsEnvelopeId, groupId, voidedReason));

		Assert.assertFalse(
			portalException instanceof DSEnvelopeException.MustBeVoidable);
		Assert.assertEquals(
			StringBundler.concat(
				"Unable to void digital signature envelope ", dsEnvelopeId,
				": One or both of Username and Password are invalid."),
			portalException.getMessage());
	}

	private DSHttp _mockDSHttp(JSONObject jsonObject) {
		DSHttp dsHttp = Mockito.mock(DSHttp.class);

		Mockito.when(
			dsHttp.put(
				Mockito.anyLong(), Mockito.anyLong(), Mockito.anyString(),
				Mockito.any(JSONObject.class))
		).thenReturn(
			jsonObject
		);

		ReflectionTestUtil.setFieldValue(
			_dsEnvelopeManagerImpl, "_dsHttp", dsHttp);

		return dsHttp;
	}

	private void _setDSHttp(
		long companyId, long groupId, JSONObject jsonObject,
		List<String> locations) {

		ReflectionTestUtil.setFieldValue(
			_dsEnvelopeManagerImpl, "_dsHttp",
			new DSHttp() {

				@Override
				public JSONObject get(
					long actualCompanyId, long actualGroupId, String location) {

					Assert.assertEquals(companyId, actualCompanyId);
					Assert.assertEquals(groupId, actualGroupId);

					locations.add(location);

					return jsonObject;
				}

			});
	}

	private final DSEnvelopeManagerImpl _dsEnvelopeManagerImpl =
		new DSEnvelopeManagerImpl();

}