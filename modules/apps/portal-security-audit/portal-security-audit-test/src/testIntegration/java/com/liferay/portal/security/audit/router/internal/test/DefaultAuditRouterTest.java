/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.security.audit.router.internal.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.reflect.ReflectionUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.configuration.test.util.ConfigurationTemporarySwapper;
import com.liferay.portal.kernel.audit.AuditException;
import com.liferay.portal.kernel.audit.AuditMessage;
import com.liferay.portal.kernel.audit.AuditRouter;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Organization;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.UserGroup;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.service.UserGroupGroupRoleLocalService;
import com.liferay.portal.kernel.service.UserGroupRoleLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.AssertUtils;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.OrganizationTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserGroupTestUtil;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.HashMapDictionaryBuilder;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.security.audit.AuditMessageProcessor;
import com.liferay.portal.security.audit.configuration.AuditConfiguration;
import com.liferay.portal.security.audit.constants.AuditEventConstants;
import com.liferay.portal.security.audit.context.AuditMessageContext;
import com.liferay.portal.security.audit.context.AuditMessageFieldDataType;
import com.liferay.portal.security.audit.event.generators.constants.EventTypes;
import com.liferay.portal.test.log.LogCapture;
import com.liferay.portal.test.log.LogEntry;
import com.liferay.portal.test.log.LoggerTestUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeSet;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.osgi.framework.Bundle;
import org.osgi.framework.BundleContext;
import org.osgi.framework.FrameworkUtil;
import org.osgi.framework.ServiceRegistration;

/**
 * @author Christian Moura
 */
@RunWith(Arquillian.class)
public class DefaultAuditRouterTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		Bundle bundle = FrameworkUtil.getBundle(getClass());

		BundleContext bundleContext = bundle.getBundleContext();

		_auditMessageContextServiceRegistration = bundleContext.registerService(
			AuditMessageContext.class,
			new AuditMessageContext() {

				@Override
				public Map<String, AuditMessageFieldDataType>
					getAdditionalInfoAuditMessageFieldDataTypes() {

					return HashMapBuilder.put(
						"array", AuditMessageFieldDataType.ARRAY
					).put(
						"boolean", AuditMessageFieldDataType.BOOLEAN
					).put(
						"number", AuditMessageFieldDataType.NUMBER
					).put(
						"object", AuditMessageFieldDataType.OBJECT
					).put(
						"string", AuditMessageFieldDataType.STRING
					).build();
				}

			},
			HashMapDictionaryBuilder.<String, Object>put(
				"audit.message.context.name", _AUDIT_MESSAGE_CONTEXT_NAME
			).build());

		_auditMessageProcessorServiceRegistration =
			bundleContext.registerService(
				AuditMessageProcessor.class, _auditMessages::add,
				HashMapDictionaryBuilder.<String, Object>put(
					"eventTypes", "*"
				).build());
	}

	@After
	public void tearDown() throws Exception {
		_auditMessageContextServiceRegistration.unregister();
		_auditMessageProcessorServiceRegistration.unregister();
	}

	@Test
	public void testRoute() throws Exception {
		_testRoute(
			Map.Entry.class.getName(), null, "ADD", "add",
			AuditEventConstants.CONTEXT_NAME_INSTANCE, "instance.map_entry.add",
			"map_entry", "Resource type Map$Entry was normalized to map_entry");
		_testRoute(
			User.class.getName(), "AI Hub", "ADD", "add", "AI Hub",
			"ai_hub.user.add", "user",
			"Context name AI Hub was normalized to ai_hub");
		_testRoute(
			User.class.getName(), "AI_HUB", "ADD", "add", "AI_HUB",
			"ai_hub.user.add", "user", null);
		_testRoute(
			User.class.getName(), null, "LOGIN", "login",
			AuditEventConstants.CONTEXT_NAME_INSTANCE, "instance.user.login",
			"user", null);
		_testRoute(
			User.class.getName(), null, "LOGIN-FAILURE", "login_failure",
			AuditEventConstants.CONTEXT_NAME_INSTANCE,
			"instance.user.login_failure", "user",
			"Action LOGIN-FAILURE was normalized to login_failure");
		_testRoute(
			User.class.getName(), null, StringPool.BLANK, "unknown",
			AuditEventConstants.CONTEXT_NAME_INSTANCE, "instance.user.unknown",
			"user", null);
		_testRoute(
			null, null, "ADD", "add", AuditEventConstants.CONTEXT_NAME_INSTANCE,
			"instance.unknown.add", "unknown", null);

		AuditMessage auditMessage = _getAuditMessage(
			RandomTestUtil.randomString(), null, "ASSIGN",
			RandomTestUtil.randomLong());

		auditMessage.setResourceType("organization");

		_auditRouter.route(auditMessage);

		Assert.assertEquals("assign", auditMessage.getAction());
		Assert.assertEquals(
			"instance.organization.assign", auditMessage.getResourceAction());
		Assert.assertEquals("organization", auditMessage.getResourceType());

		auditMessage = _getAuditMessage(
			User.class.getName(), "AI_HUB", RandomTestUtil.randomString(),
			RandomTestUtil.randomLong());

		auditMessage.setAction("submit");

		_auditRouter.route(auditMessage);

		Assert.assertEquals(
			"ai_hub.user.submit", auditMessage.getResourceAction());
		Assert.assertEquals("user", auditMessage.getResourceType());

		auditMessage = _getAuditMessage(
			RandomTestUtil.randomString(), "AI_HUB",
			RandomTestUtil.randomString(), RandomTestUtil.randomLong());

		auditMessage.setAction("submit");
		auditMessage.setResourceType("prompt");

		_auditRouter.route(auditMessage);

		Assert.assertEquals(
			"ai_hub.prompt.submit", auditMessage.getResourceAction());
		Assert.assertEquals("prompt", auditMessage.getResourceType());

		auditMessage = _getAuditMessage(
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), RandomTestUtil.randomLong());

		auditMessage.setResourceAction("ai_hub.prompt.submit");

		_auditRouter.route(auditMessage);

		Assert.assertEquals("submit", auditMessage.getAction());
		Assert.assertEquals(
			"ai_hub.prompt.submit", auditMessage.getResourceAction());
		Assert.assertEquals("prompt", auditMessage.getResourceType());

		auditMessage = _getAuditMessage(
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), RandomTestUtil.randomLong());

		auditMessage.setAction("submit");
		auditMessage.setResourceAction("ai_hub.prompt.submit");
		auditMessage.setResourceType("prompt");

		_auditRouter.route(auditMessage);

		Assert.assertTrue(_auditMessages.contains(auditMessage));

		_regularRole = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);
		_userGroup = UserGroupTestUtil.addUserGroup();

		_roleLocalService.addGroupRole(
			_userGroup.getGroupId(), _regularRole.getRoleId());

		_group = GroupTestUtil.addGroup();
		_siteRole = RoleTestUtil.addRole(RoleConstants.TYPE_SITE);
		_user = UserTestUtil.addUser();

		_userGroupRoleLocalService.addUserGroupRoles(
			_user.getUserId(), _group.getGroupId(),
			new long[] {_siteRole.getRoleId()});

		_inheritedSiteRole = RoleTestUtil.addRole(RoleConstants.TYPE_SITE);

		_userGroupGroupRoleLocalService.addUserGroupGroupRoles(
			_userGroup.getUserGroupId(), _group.getGroupId(),
			new long[] {_inheritedSiteRole.getRoleId()});

		_organization = OrganizationTestUtil.addOrganization();
		_organizationRole = RoleTestUtil.addRole(
			RoleConstants.TYPE_ORGANIZATION);

		_userGroupRoleLocalService.addUserGroupRoles(
			_user.getUserId(), _organization.getGroupId(),
			new long[] {_organizationRole.getRoleId()});

		_userLocalService.addRoleUser(
			_regularRole.getRoleId(), _user.getUserId());
		_userLocalService.addUserGroupUser(
			_userGroup.getUserGroupId(), _user.getUserId());

		auditMessage = _getAuditMessage(
			RandomTestUtil.randomString(), null, RandomTestUtil.randomString(),
			_user.getUserId());

		_auditRouter.route(auditMessage);

		List<String> roleNames = JSONUtil.toStringList(
			JSONFactoryUtil.createJSONArray(auditMessage.getRoles()));

		Assert.assertEquals(
			new ArrayList<>(
				new TreeSet<>(
					TransformUtil.transform(
						_user.getAllRoles(), Role::getName))),
			roleNames);
		Assert.assertTrue(roleNames.contains(_inheritedSiteRole.getName()));
		Assert.assertTrue(roleNames.contains(_organizationRole.getName()));
		Assert.assertTrue(roleNames.contains(_regularRole.getName()));
		Assert.assertTrue(roleNames.contains(_siteRole.getName()));

		auditMessage = _getAuditMessage(
			RandomTestUtil.randomString(), null, RandomTestUtil.randomString(),
			_user.getUserId());

		String roles = RandomTestUtil.randomString();

		auditMessage.setRoles(roles);

		_auditRouter.route(auditMessage);

		Assert.assertEquals(roles, auditMessage.getRoles());

		auditMessage = _getAuditMessage(
			RandomTestUtil.randomString(), null, RandomTestUtil.randomString(),
			_userLocalService.getGuestUserId(TestPropsValues.getCompanyId()));

		_auditRouter.route(auditMessage);

		roleNames = JSONUtil.toStringList(
			JSONFactoryUtil.createJSONArray(auditMessage.getRoles()));

		Assert.assertTrue(roleNames.contains(RoleConstants.GUEST));

		auditMessage = _getAuditMessage(
			RandomTestUtil.randomString(), null, RandomTestUtil.randomString(),
			0);

		_auditRouter.route(auditMessage);

		Assert.assertNull(auditMessage.getRoles());

		auditMessage = _getAuditMessage(
			RandomTestUtil.randomString(), null, RandomTestUtil.randomString(),
			RandomTestUtil.randomLong());

		_auditRouter.route(auditMessage);

		Assert.assertNull(auditMessage.getRoles());

		auditMessage = _getAuditMessage(
			RandomTestUtil.randomString(), _AUDIT_MESSAGE_CONTEXT_NAME,
			RandomTestUtil.randomString(), RandomTestUtil.randomLong());

		auditMessage.setAdditionalInfo(
			JSONUtil.put(
				"array", JSONUtil.putAll(RandomTestUtil.randomString())
			).put(
				"boolean", RandomTestUtil.randomBoolean()
			).put(
				"number", RandomTestUtil.randomLong()
			).put(
				"object", JSONUtil.put("userId", RandomTestUtil.randomLong())
			).put(
				"string", RandomTestUtil.randomString()
			).put(
				RandomTestUtil.randomString(), RandomTestUtil.randomLong()
			));

		_auditRouter.route(auditMessage);

		Assert.assertTrue(_auditMessages.contains(auditMessage));

		auditMessage = _getAuditMessage(
			RandomTestUtil.randomString(), _AUDIT_MESSAGE_CONTEXT_NAME,
			RandomTestUtil.randomString(), RandomTestUtil.randomLong());

		auditMessage.setAdditionalInfo(
			JSONUtil.put("number", RandomTestUtil.randomLong()));

		_auditRouter.route(auditMessage);

		Assert.assertTrue(_auditMessages.contains(auditMessage));

		auditMessage = _getAuditMessage(
			RandomTestUtil.randomString(), _AUDIT_MESSAGE_CONTEXT_NAME,
			RandomTestUtil.randomString(), RandomTestUtil.randomLong());

		auditMessage.setAdditionalInfo(
			JSONFactoryUtil.createJSONObject("{\"number\": null}"));

		_auditRouter.route(auditMessage);

		Assert.assertTrue(_auditMessages.contains(auditMessage));

		auditMessage = _getAuditMessage(
			RandomTestUtil.randomString(), null, RandomTestUtil.randomString(),
			RandomTestUtil.randomLong());

		auditMessage.setAdditionalInfo(
			JSONUtil.put("userId", RandomTestUtil.randomLong()));

		_auditRouter.route(auditMessage);

		Assert.assertTrue(_auditMessages.contains(auditMessage));

		auditMessage = _getAuditMessage(
			RandomTestUtil.randomString(),
			StringUtil.toUpperCase(RandomTestUtil.randomString()),
			RandomTestUtil.randomString(), RandomTestUtil.randomLong());

		auditMessage.setAdditionalInfo(
			JSONUtil.put("message", RandomTestUtil.randomString()));

		_auditRouter.route(auditMessage);

		Assert.assertTrue(_auditMessages.contains(auditMessage));

		_testRouteWhenAuditIsDisabled();

		_testRouteWithInvalidAuditMessage(
			"Submit", null, null,
			"Resource action instance.organization.Submit does not match " +
				"format \"<contextName>.<resourceType>.<action>\"",
			null, "organization");
		_testRouteWithInvalidAuditMessage(
			"assign", null, null,
			"Resource action instance.Organization.assign does not match " +
				"format \"<contextName>.<resourceType>.<action>\"",
			null, "Organization");

		String action = RandomTestUtil.randomString();

		_testRouteWithInvalidAuditMessage(
			action, null, null,
			"Action " + action +
				" does not match resource action ai_hub.prompt.submit",
			"ai_hub.prompt.submit", null);

		_testRouteWithInvalidAuditMessage(
			null, JSONUtil.put("UserId", RandomTestUtil.randomLong()),
			_AUDIT_MESSAGE_CONTEXT_NAME,
			"Additional info field UserId is reserved", null, null);
		_testRouteWithInvalidAuditMessage(
			null, JSONUtil.put("array", RandomTestUtil.randomString()),
			_AUDIT_MESSAGE_CONTEXT_NAME,
			"Additional info field array is not of type ARRAY", null, null);
		_testRouteWithInvalidAuditMessage(
			null, JSONUtil.put("boolean", RandomTestUtil.randomString()),
			_AUDIT_MESSAGE_CONTEXT_NAME,
			"Additional info field boolean is not of type BOOLEAN", null, null);
		_testRouteWithInvalidAuditMessage(
			null, JSONUtil.put("number", RandomTestUtil.randomString()),
			_AUDIT_MESSAGE_CONTEXT_NAME,
			"Additional info field number is not of type NUMBER", null, null);
		_testRouteWithInvalidAuditMessage(
			null, JSONUtil.put("object", RandomTestUtil.randomString()),
			_AUDIT_MESSAGE_CONTEXT_NAME,
			"Additional info field object is not of type OBJECT", null, null);
		_testRouteWithInvalidAuditMessage(
			null, JSONUtil.put("string", RandomTestUtil.randomInt()),
			_AUDIT_MESSAGE_CONTEXT_NAME,
			"Additional info field string is not of type STRING", null, null);

		String resourceType = RandomTestUtil.randomString();

		_testRouteWithInvalidAuditMessage(
			null, null, null,
			"Resource type " + resourceType +
				" does not match resource action ai_hub.prompt.submit",
			"ai_hub.prompt.submit", resourceType);

		String resourceAction = RandomTestUtil.randomString();

		_testRouteWithInvalidAuditMessage(
			null, null, null,
			StringBundler.concat(
				"Resource action ", resourceAction, " does not match format ",
				"\"<contextName>.<resourceType>.<action>\""),
			resourceAction, null);

		_testRouteWithReservedFieldNames();
	}

	private AuditMessage _getAuditMessage(
			String className, String contextName, String eventType, long userId)
		throws Exception {

		return new AuditMessage(
			RandomTestUtil.randomLong(), TestPropsValues.getCompanyId(), userId,
			RandomTestUtil.randomString(), null, RandomTestUtil.randomLong(),
			null, className, RandomTestUtil.randomString(), contextName,
			eventType, null);
	}

	private void _testRoute(
			String className, String contextName, String eventType,
			String expectedAction, String expectedContextName,
			String expectedResourceAction, String expectedResourceType,
			String expectedWarningMessage)
		throws Exception {

		AuditMessage auditMessage = _getAuditMessage(
			className, contextName, eventType, RandomTestUtil.randomLong());

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				"com.liferay.portal.security.audit.router.internal." +
					"DefaultAuditRouter",
				LoggerTestUtil.WARN)) {

			_auditRouter.route(auditMessage);

			List<LogEntry> logEntries = logCapture.getLogEntries();

			if (expectedWarningMessage == null) {
				Assert.assertEquals(
					logEntries.toString(), 0, logEntries.size());
			}
			else {
				LogEntry logEntry = logEntries.get(0);

				Assert.assertEquals(
					expectedWarningMessage, logEntry.getMessage());

				Assert.assertEquals(
					logEntries.toString(), 1, logEntries.size());
			}
		}

		Assert.assertTrue(_auditMessages.contains(auditMessage));
		Assert.assertEquals(expectedAction, auditMessage.getAction());
		Assert.assertEquals(expectedContextName, auditMessage.getContextName());
		Assert.assertEquals(
			expectedResourceAction, auditMessage.getResourceAction());
		Assert.assertEquals(
			expectedResourceType, auditMessage.getResourceType());
	}

	private void _testRouteWhenAuditIsDisabled() throws Exception {
		try (ConfigurationTemporarySwapper configurationTemporarySwapper =
				new ConfigurationTemporarySwapper(
					AuditConfiguration.class.getName(),
					HashMapDictionaryBuilder.<String, Object>put(
						"enabled", false
					).build())) {

			AuditMessage auditMessage = _getAuditMessage(
				RandomTestUtil.randomString(), null, EventTypes.ADD,
				RandomTestUtil.randomLong());

			_auditRouter.route(auditMessage);

			Assert.assertFalse(_auditMessages.contains(auditMessage));

			auditMessage = _getAuditMessage(
				RandomTestUtil.randomString(), null,
				EventTypes.AUDIT_CONFIG_CHANGE, RandomTestUtil.randomLong());

			_auditRouter.route(auditMessage);

			Assert.assertTrue(_auditMessages.contains(auditMessage));
		}
	}

	private void _testRouteWithInvalidAuditMessage(
			String action, JSONObject additionalInfoJSONObject,
			String contextName, String expectedMessage, String resourceAction,
			String resourceType)
		throws Exception {

		AuditMessage auditMessage = _getAuditMessage(
			RandomTestUtil.randomString(), contextName,
			RandomTestUtil.randomString(), RandomTestUtil.randomLong());

		auditMessage.setAction(action);
		auditMessage.setAdditionalInfo(additionalInfoJSONObject);
		auditMessage.setResourceAction(resourceAction);
		auditMessage.setResourceType(resourceType);

		AssertUtils.assertFailure(
			AuditException.class, expectedMessage,
			() -> _auditRouter.route(auditMessage));

		Assert.assertFalse(_auditMessages.contains(auditMessage));
	}

	private void _testRouteWithReservedFieldNames() throws Exception {
		for (Field field :
				ReflectionUtil.getDeclaredFields(AuditMessage.class)) {

			if (!Modifier.isStatic(field.getModifiers()) ||
				(field.getType() != String.class) ||
				Objects.equals(field.getName(), "_DATE_FORMAT")) {

				continue;
			}

			String fieldName = (String)field.get(null);

			_testRouteWithInvalidAuditMessage(
				null, JSONUtil.put(fieldName, RandomTestUtil.randomString()),
				_AUDIT_MESSAGE_CONTEXT_NAME,
				"Additional info field " + fieldName + " is reserved", null,
				null);
		}
	}

	private static final String _AUDIT_MESSAGE_CONTEXT_NAME =
		StringUtil.toUpperCase(RandomTestUtil.randomString());

	private ServiceRegistration<AuditMessageContext>
		_auditMessageContextServiceRegistration;
	private ServiceRegistration<AuditMessageProcessor>
		_auditMessageProcessorServiceRegistration;
	private final List<AuditMessage> _auditMessages = new ArrayList<>();

	@Inject
	private AuditRouter _auditRouter;

	@DeleteAfterTestRun
	private Group _group;

	@DeleteAfterTestRun
	private Role _inheritedSiteRole;

	@DeleteAfterTestRun
	private Organization _organization;

	@DeleteAfterTestRun
	private Role _organizationRole;

	@DeleteAfterTestRun
	private Role _regularRole;

	@Inject
	private RoleLocalService _roleLocalService;

	@DeleteAfterTestRun
	private Role _siteRole;

	@DeleteAfterTestRun
	private User _user;

	@DeleteAfterTestRun
	private UserGroup _userGroup;

	@Inject
	private UserGroupGroupRoleLocalService _userGroupGroupRoleLocalService;

	@Inject
	private UserGroupRoleLocalService _userGroupRoleLocalService;

	@Inject
	private UserLocalService _userLocalService;

}