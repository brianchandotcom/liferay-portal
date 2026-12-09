/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.commerce.notification.internal.upgrade.v3_1_1.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.commerce.constants.CommerceOrderConstants;
import com.liferay.commerce.notification.model.CommerceNotificationTemplate;
import com.liferay.commerce.notification.service.CommerceNotificationTemplateLocalService;
import com.liferay.commerce.notification.test.util.CommerceNotificationTestUtil;
import com.liferay.portal.kernel.dao.jdbc.DataAccess;
import com.liferay.portal.kernel.dao.orm.EntityCacheUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.upgrade.UpgradeProcess;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.upgrade.registry.UpgradeStepRegistrator;
import com.liferay.portal.upgrade.test.util.UpgradeTestUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Lianne Louie
 */
@RunWith(Arquillian.class)
public class CommerceNotificationExternalReferenceCodeUpgradeProcessTest {

	@ClassRule
	@Rule
	public static final LiferayIntegrationTestRule liferayIntegrationTestRule =
		new LiferayIntegrationTestRule();

	@Test
	public void testUpgrade() throws Exception {
		Group group = GroupTestUtil.addGroup();

		CommerceNotificationTemplate commerceNotificationTemplate =
			CommerceNotificationTestUtil.addNotificationTemplate(
				RandomTestUtil.randomString(),
				CommerceOrderConstants.ORDER_NOTIFICATION_PLACED,
				ServiceContextTestUtil.getServiceContext(
					group.getGroupId(), TestPropsValues.getUserId()));

		Assert.assertEquals(
			WorkflowConstants.STATUS_APPROVED,
			commerceNotificationTemplate.getStatus());

		long commerceNotificationTemplateId =
			commerceNotificationTemplate.getCommerceNotificationTemplateId();

		try (Connection connection = DataAccess.getConnection();

			PreparedStatement preparedStatement = connection.prepareStatement(
				"update CommerceNotificationTemplate set status = ? where " +
					"commerceNotificationTemplateId = ?")) {

			preparedStatement.setInt(1, WorkflowConstants.STATUS_DENIED);
			preparedStatement.setLong(2, commerceNotificationTemplateId);

			preparedStatement.executeUpdate();
		}

		UpgradeProcess upgradeProcess = UpgradeTestUtil.getUpgradeStep(
			_upgradeStepRegistrator,
			"com.liferay.commerce.notification.internal.upgrade.v3_1_1." +
				"CommerceNotificationExternalReferenceCodeUpgradeProcess");

		upgradeProcess.upgrade();

		EntityCacheUtil.clearCache();

		commerceNotificationTemplate =
			_commerceNotificationTemplateLocalService.
				getCommerceNotificationTemplate(commerceNotificationTemplateId);

		Assert.assertEquals(
			WorkflowConstants.STATUS_APPROVED,
			commerceNotificationTemplate.getStatus());
	}

	@Inject
	private CommerceNotificationTemplateLocalService
		_commerceNotificationTemplateLocalService;

	@Inject(
		filter = "(&(component.name=com.liferay.commerce.notification.internal.upgrade.registry.CommerceNotificationServiceUpgradeStepRegistrator))"
	)
	private UpgradeStepRegistrator _upgradeStepRegistrator;

}