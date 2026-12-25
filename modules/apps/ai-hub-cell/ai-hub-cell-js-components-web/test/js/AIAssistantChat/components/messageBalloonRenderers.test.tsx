/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {render, screen} from '@testing-library/react';
import userEvent from '@testing-library/user-event';

import '@testing-library/jest-dom';

import {renderMessageBalloon} from '../../../../src/main/resources/META-INF/resources/js/AIAssistantChat/components/messageBalloonRenderers';
import {APPLY_FRAGMENT_CODE_EVENT} from '../../../../src/main/resources/META-INF/resources/js/AIAssistantChat/events';
import {Message} from '../../../../src/main/resources/META-INF/resources/js/AIAssistantChat/types';
import {AIChat} from '../../../../src/main/resources/META-INF/resources/js/AIAssistantChat/useAIChat';
import buildRestoredMessages from '../../../../src/main/resources/META-INF/resources/js/AIAssistantChat/utils/buildRestoredMessages';
import resolveMessage from '../../../../src/main/resources/META-INF/resources/js/AIAssistantChat/utils/resolveMessage';

jest.mock(
	'../../../../src/main/resources/META-INF/resources/js/AIAssistantChat/services/getUserAccount',
	() => ({getUserAccount: jest.fn(() => Promise.resolve(null))})
);

const MESSAGE: Message = {
	agentDefinitionExternalReferenceCodes: ['CMS_AGENT'],
	sender: 'assistant',
	text:
		'I created these contents for you:\n\n' +
		'- [Travelling around Japan](/cms/edit_content_item/1)',
};

function renderBalloon(type: 'assistant' | 'content-drafts', item: Message) {
	const chat = {
		feedbackGiven: {},
		giveThumbsUp: jest.fn(),
		setReportContext: jest.fn(),
	} as unknown as AIChat;

	render(renderMessageBalloon({chat, index: 3, item}, {type}));

	return chat;
}

describe('renderMessageBalloon', () => {
	it.each(['assistant', 'content-drafts'] as const)(
		'does not render the feedback actions on an error %s reply',
		(type) => {
			renderBalloon(type, {...MESSAGE, error: true});

			expect(
				screen.queryByRole('button', {name: 'give-positive-feedback'})
			).toBeNull();
		}
	);

	it.each(['assistant', 'content-drafts'] as const)(
		'reports a %s reply with its index and agent definitions',
		async (type) => {
			const chat = renderBalloon(type, MESSAGE);

			await userEvent.click(
				screen.getByRole('button', {
					name: 'send-negative-feedback-or-report-legal-concern',
				})
			);

			expect(chat.setReportContext).toHaveBeenCalledWith({
				agentDefinitionExternalReferenceCodes: ['CMS_AGENT'],
				index: 3,
			});
		}
	);

	describe('restored messages', () => {
		function renderRestored(
			item: Message,
			messages: Message[] = [item],
			chatProps: Partial<AIChat> = {}
		) {
			const chat = {
				contextRef: {current: {}},
				feedbackGiven: {},
				getContextRef: {current: undefined},
				giveThumbsUp: jest.fn(),
				isGenerating: false,
				messages,
				runtimeContextRef: {current: {}},
				sendMessage: jest.fn(),
				setMessages: jest.fn(),
				setReportContext: jest.fn(),
				...chatProps,
			} as unknown as AIChat;

			render(
				renderMessageBalloon(
					{chat, index: messages.indexOf(item), item},
					resolveMessage(item)
				)
			);

			return chat;
		}

		it('renders a restored reply without the feedback actions', () => {
			renderRestored({...MESSAGE, restored: true});

			expect(
				screen.queryByRole('button', {name: 'give-positive-feedback'})
			).toBeNull();
		});

		it('renders a restored field values reply with its buttons', () => {
			const [question, answer] = buildRestoredMessages([
				{
					agentDefinitionExternalReferenceCodes: [
						'L_GENERATE_FIELD_VALUE',
					],
					text: '{"title": "Hello"}',
					type: 'ai',
				},
				{text: 'Write a title', type: 'user'},
			]);

			renderRestored(answer, [question, answer]);

			expect(screen.getByText('Hello')).toBeInTheDocument();
			expect(
				screen.getByRole('button', {name: 'apply'})
			).toBeInTheDocument();
		});

		it('renders a restored fragment code reply without applying it', () => {
			const listener = jest.fn();

			Liferay.on(APPLY_FRAGMENT_CODE_EVENT, listener);

			const [message] = buildRestoredMessages([
				{
					agentDefinitionExternalReferenceCodes: ['L_EDIT_FRAGMENT'],
					text: JSON.stringify({
						html: '<div>Fragment</div>',
						summary: 'I changed the fragment.',
					}),
					type: 'ai',
				},
			]);

			renderRestored(message);

			expect(
				screen.getByText('I changed the fragment.')
			).toBeInTheDocument();
			expect(listener).not.toHaveBeenCalled();

			Liferay.detach(APPLY_FRAGMENT_CODE_EVENT, listener);
		});
	});
});
