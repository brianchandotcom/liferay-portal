/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {localStorage} from 'frontend-js-web';

const DEFAULT_CHATBOT_EXTERNAL_REFERENCE_CODE = 'L_AI_HUB_DEFAULT';

function getStorageKey(chatbotExternalReferenceCode?: string): string {
	return [
		'aihub.chat',
		Liferay.ThemeDisplay.getCompanyId(),
		Liferay.ThemeDisplay.getUserId(),
		chatbotExternalReferenceCode || DEFAULT_CHATBOT_EXTERNAL_REFERENCE_CODE,
	].join('.');
}

export function getStoredChatExternalReferenceCode(
	chatbotExternalReferenceCode?: string
): string | null {
	return (
		localStorage.getItem(
			getStorageKey(chatbotExternalReferenceCode),
			localStorage.TYPES.FUNCTIONAL
		) ?? null
	);
}

export function removeStoredChatExternalReferenceCode(
	chatbotExternalReferenceCode?: string
) {
	localStorage.removeItem(getStorageKey(chatbotExternalReferenceCode));
}

export function storeChatExternalReferenceCode(
	chatbotExternalReferenceCode: string | undefined,
	chatExternalReferenceCode: string
): boolean {
	return localStorage.setItem(
		getStorageKey(chatbotExternalReferenceCode),
		chatExternalReferenceCode,
		localStorage.TYPES.FUNCTIONAL
	);
}
