/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.object.info.item.provider.util;

import com.liferay.info.field.InfoField;
import com.liferay.info.field.InfoFieldValue;
import com.liferay.info.field.type.RelationshipInfoFieldType;
import com.liferay.object.constants.ObjectFieldConstants;
import com.liferay.object.info.field.converter.ObjectFieldInfoFieldConverter;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectDefinitionWrapper;
import com.liferay.object.model.ObjectField;
import com.liferay.object.model.ObjectFieldWrapper;
import com.liferay.object.model.ObjectRelationship;
import com.liferay.object.model.ObjectRelationshipWrapper;
import com.liferay.object.model.bag.ObjectFieldBag;
import com.liferay.object.service.ObjectDefinitionLocalServiceWrapper;
import com.liferay.object.service.ObjectRelationshipLocalService;
import com.liferay.object.service.ObjectRelationshipLocalServiceUtil;
import com.liferay.object.service.ObjectRelationshipLocalServiceWrapper;
import com.liferay.portal.kernel.module.service.Snapshot;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

/**
 * @author Shuyang Zhou
 */
public class ObjectEntryInfoItemValuesProviderUtilTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	public void testGetInfoFieldValues() throws Exception {
		AtomicInteger atomicInteger = new AtomicInteger();

		ObjectRelationshipLocalService objectRelationshipLocalService =
			new ObjectRelationshipLocalServiceWrapper(null) {

				@Override
				public ObjectRelationship
					fetchObjectRelationshipByObjectFieldId2(
						long objectFieldId2) {

					atomicInteger.incrementAndGet();

					return new ObjectRelationshipWrapper(null) {

						@Override
						public String getName() {
							return RandomTestUtil.randomString();
						}

						@Override
						public long getObjectDefinitionId1() {
							return 2;
						}

					};
				}

			};

		try (AutoCloseable autoCloseable =
				ReflectionTestUtil.setFieldValueWithAutoCloseable(
					ObjectRelationshipLocalServiceUtil.class,
					"_serviceSnapshot",
					new Snapshot<ObjectRelationshipLocalService>(
						ObjectRelationshipLocalServiceUtil.class,
						ObjectRelationshipLocalService.class) {

						@Override
						public ObjectRelationshipLocalService get() {
							return objectRelationshipLocalService;
						}

					})) {

			ObjectDefinition objectDefinition = _createObjectDefinition(
				RandomTestUtil.randomString(), 1,
				Collections.singletonList(_objectField));

			for (int i = 0; i < 2; i++) {
				List<InfoFieldValue<Object>> infoFieldValues =
					ObjectEntryInfoItemValuesProviderUtil.getInfoFieldValues(
						null, null, null, null, null, null, objectDefinition,
						new ObjectDefinitionLocalServiceWrapper(null) {

							@Override
							public ObjectDefinition getObjectDefinition(
								long objectDefinitionId) {

								return _createObjectDefinition(
									RandomTestUtil.randomString(), 2,
									Collections.emptyList());
							}

						},
						null, null, null, _objectFieldInfoFieldConverter,
						Collections.singletonList(_objectField),
						objectRelationshipLocalService, null, null, null, null,
						Collections.emptyMap());

				InfoFieldValue<Object> infoFieldValue = infoFieldValues.get(0);

				InfoField<?> infoField = infoFieldValue.getInfoField();

				Assert.assertEquals("relationship", infoField.getName());

				Assert.assertEquals(
					infoFieldValues.toString(), 2, infoFieldValues.size());
			}

			Assert.assertEquals(1, atomicInteger.get());
		}
	}

	private ObjectDefinition _createObjectDefinition(
		String name, long objectDefinitionId, List<ObjectField> objectFields) {

		ObjectFieldBag objectFieldBag = new ObjectFieldBag(false, objectFields);

		return new ObjectDefinitionWrapper(null) {

			@Override
			public String getName() {
				return name;
			}

			@Override
			public long getObjectDefinitionId() {
				return objectDefinitionId;
			}

			@Override
			public ObjectFieldBag getObjectFieldBag() {
				return objectFieldBag;
			}

			@Override
			public boolean isDefaultStorageType() {
				return false;
			}

			@Override
			public boolean isEnableFriendlyURLCustomization() {
				return false;
			}

		};
	}

	private static final long _OBJECT_FIELD_ID = RandomTestUtil.randomLong();

	private static final ObjectField _objectField = new ObjectFieldWrapper(
		null) {

		@Override
		public boolean compareBusinessType(String businessType) {
			return Objects.equals(
				businessType, ObjectFieldConstants.BUSINESS_TYPE_RELATIONSHIP);
		}

		@Override
		public String getName() {
			return "relationship";
		}

		@Override
		public long getObjectFieldId() {
			return _OBJECT_FIELD_ID;
		}

		@Override
		public boolean isIndexed() {
			return false;
		}

		@Override
		public boolean isLocalized() {
			return false;
		}

		@Override
		public boolean isMetadata() {
			return false;
		}

	};

	private static final ObjectFieldInfoFieldConverter
		_objectFieldInfoFieldConverter = new ObjectFieldInfoFieldConverter(
			null, null, null, null, null, null, null, null, null, null, null,
			null, null) {

			@Override
			public InfoField<?> getInfoField(
				boolean editable, String namespace, ObjectField objectField,
				ObjectRelationship objectRelationship) {

				return InfoField.builder(
					namespace
				).infoFieldType(
					RelationshipInfoFieldType.INSTANCE
				).name(
					objectField.getName()
				).build();
			}

		};

}