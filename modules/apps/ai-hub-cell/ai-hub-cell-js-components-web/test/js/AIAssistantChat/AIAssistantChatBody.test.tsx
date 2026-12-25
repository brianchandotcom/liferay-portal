/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import '@testing-library/jest-dom';
import {render, screen} from '@testing-library/react';
import React from 'react';

import AIAssistantChatBody from '../../../src/main/resources/META-INF/resources/js/AIAssistantChat/AIAssistantChatBody';
import {AIChat} from '../../../src/main/resources/META-INF/resources/js/AIAssistantChat/useAIChat';

jest.mock(
	'../../../src/main/resources/META-INF/resources/js/AIAssistantChat/services/getUserAccount',
	() => ({getUserAccount: jest.fn(() => Promise.resolve(null))})
);

const GREETING =
	'hi-i-can-help-you-generate-content-titles-tags-or-translate-your-work';

function renderBody(chatProps: Partial<AIChat> = {}) {
	const chat = {
		feedbackGiven: {},
		isGenerating: false,
		isRestoring: false,
		lastMessageRef: {current: null},
		message: 'question',
		messages: [],
		messagesContainerRef: {current: null},
		replyInProgressMessage: null,
		scrollToBottom: jest.fn(),
		sendMessage: jest.fn(),
		setMessage: jest.fn(),
		...chatProps,
	} as unknown as AIChat;

	render(<AIAssistantChatBody chat={chat} showGreeting />);
}

describe('AIAssistantChatBody', () => {
	it('makes the message read only while the chat is restoring', () => {
		renderBody({isRestoring: true});

		expect(screen.getByPlaceholderText('ask-me-anything')).toHaveAttribute(
			'readonly'
		);
	});

	it('lets the user type once the chat is restored', () => {
		renderBody();

		expect(
			screen.getByPlaceholderText('ask-me-anything')
		).not.toHaveAttribute('readonly');
	});

	it('shows the greeting when no message is restored', () => {
		renderBody();

		expect(screen.getByText(GREETING)).toBeInTheDocument();
	});

	it('hides the greeting when restored messages show', () => {
		renderBody({
			messages: [{restored: true, sender: 'user', text: 'question'}],
		});

		expect(screen.queryByText(GREETING)).not.toBeInTheDocument();
	});
});
