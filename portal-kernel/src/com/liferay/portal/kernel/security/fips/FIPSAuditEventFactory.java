/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.kernel.security.fips;

import com.liferay.portal.kernel.util.GetterUtil;

/**
 * @author Jorge García Jiménez
 */
public class FIPSAuditEventFactory {

	public static FIPSAuditEvent createAuthAttemptFailure(
		String attemptedUserId, String authenticationMethod, String clientIP,
		int consecutiveFailureCount, String failureReason) {

		FIPSAuditEvent fipsAuditEvent = new FIPSAuditEvent(
			"auth-attempt-failure", FIPSAuditEvent.Severity.WARNING);

		fipsAuditEvent.put(
			"attempted-user-id", GetterUtil.getString(attemptedUserId));
		fipsAuditEvent.put(
			"authentication-method",
			GetterUtil.getString(authenticationMethod));
		fipsAuditEvent.put("client-ip", GetterUtil.getString(clientIP));
		fipsAuditEvent.put(
			"consecutive-failure-count", consecutiveFailureCount);
		fipsAuditEvent.put(
			"failure-reason", GetterUtil.getString(failureReason));

		return fipsAuditEvent;
	}

	public static FIPSAuditEvent createFederationTokenRejected(
		String receivingEndpoint, String rejectedValue, String tokenIssuer,
		String tokenType) {

		FIPSAuditEvent fipsAuditEvent = new FIPSAuditEvent(
			"federation-token-rejected", FIPSAuditEvent.Severity.WARNING);

		fipsAuditEvent.put(
			"receiving-endpoint", GetterUtil.getString(receivingEndpoint));
		fipsAuditEvent.put(
			"rejected-value", GetterUtil.getString(rejectedValue));
		fipsAuditEvent.put("token-issuer", GetterUtil.getString(tokenIssuer));
		fipsAuditEvent.put("token-type", GetterUtil.getString(tokenType));

		return fipsAuditEvent;
	}

	public static FIPSAuditEvent createPasswordRehash(
		String fromAlgorithm, String toAlgorithm, String userId) {

		FIPSAuditEvent fipsAuditEvent = new FIPSAuditEvent(
			"password-rehash", FIPSAuditEvent.Severity.INFO);

		fipsAuditEvent.put(
			"from-algorithm", GetterUtil.getString(fromAlgorithm));
		fipsAuditEvent.put("to-algorithm", GetterUtil.getString(toAlgorithm));
		fipsAuditEvent.put("user-id", GetterUtil.getString(userId));

		return fipsAuditEvent;
	}

	public static FIPSAuditEvent createPasswordResetNotification(
		String userId) {

		FIPSAuditEvent fipsAuditEvent = new FIPSAuditEvent(
			"password-reset-notification", FIPSAuditEvent.Severity.WARNING);

		fipsAuditEvent.put("user-id", GetterUtil.getString(userId));

		return fipsAuditEvent;
	}

}