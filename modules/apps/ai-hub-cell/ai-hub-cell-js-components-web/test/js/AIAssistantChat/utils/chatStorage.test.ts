/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {
	getStoredChatExternalReferenceCode,
	isChatStorageEnabled,
	removeStoredChatExternalReferenceCode,
	storeChatExternalReferenceCode,
} from '../../../../src/main/resources/META-INF/resources/js/AIAssistantChat/utils/chatStorage';

const DEFAULT_STORAGE_KEY = 'aihub.chat.1.2.L_AI_HUB_DEFAULT';

describe('chatStorage', () => {
	const {getCompanyId, getUserId} = Liferay.ThemeDisplay;

	beforeEach(() => {
		Liferay.FeatureFlags['LPD-114111'] = true;
		Liferay.ThemeDisplay.getCompanyId = () => '1';
		Liferay.ThemeDisplay.getUserId = () => '2';
	});

	afterEach(() => {
		Liferay.FeatureFlags['LPD-114111'] = false;
		Liferay.ThemeDisplay.getCompanyId = getCompanyId;
		Liferay.ThemeDisplay.getUserId = getUserId;

		document.cookie = 'CONSENT_TYPE_FUNCTIONAL=; max-age=0; path=/';

		window.localStorage.clear();
	});

	it('keeps only the chat external reference code, per company, user and chatbot', () => {
		expect(storeChatExternalReferenceCode(undefined, 'chat-1')).toBe(true);
		expect(storeChatExternalReferenceCode('chatbot-1', 'chat-2')).toBe(
			true
		);

		expect(window.localStorage.getItem(DEFAULT_STORAGE_KEY)).toBe('chat-1');
		expect(window.localStorage.getItem('aihub.chat.1.2.chatbot-1')).toBe(
			'chat-2'
		);
		expect(getStoredChatExternalReferenceCode()).toBe('chat-1');
		expect(getStoredChatExternalReferenceCode('chatbot-1')).toBe('chat-2');

		removeStoredChatExternalReferenceCode();

		expect(getStoredChatExternalReferenceCode()).toBeNull();
		expect(getStoredChatExternalReferenceCode('chatbot-1')).toBe('chat-2');
	});

	it('keeps another user apart on the same browser', () => {
		storeChatExternalReferenceCode(undefined, 'chat-1');

		Liferay.ThemeDisplay.getUserId = () => '3';

		expect(getStoredChatExternalReferenceCode()).toBeNull();
	});

	it('stores nothing when functional cookies are declined', () => {
		document.cookie = 'CONSENT_TYPE_FUNCTIONAL=false; path=/';

		expect(isChatStorageEnabled()).toBe(false);
		expect(storeChatExternalReferenceCode(undefined, 'chat-1')).toBe(false);
		expect(window.localStorage.length).toBe(0);
		expect(getStoredChatExternalReferenceCode()).toBeNull();
	});

	it('does nothing when the feature flag is disabled', () => {
		window.localStorage.setItem(DEFAULT_STORAGE_KEY, 'chat-1');

		Liferay.FeatureFlags['LPD-114111'] = false;

		expect(isChatStorageEnabled()).toBe(false);
		expect(getStoredChatExternalReferenceCode()).toBeNull();

		removeStoredChatExternalReferenceCode();

		expect(window.localStorage.getItem(DEFAULT_STORAGE_KEY)).toBe('chat-1');
	});
});
