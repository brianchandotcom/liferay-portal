/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {EventSource} from 'eventsource';
import {fetch} from 'frontend-js-web';

import postAuthorizationToken from '../utils/postAuthorizationToken';
import throwIfRequestTooLarge from '../utils/throwIfRequestTooLarge';
import {HttpRequestAction, StoredChatMessage} from './types';
import {ChatNotFoundError} from './utils/chatErrors';

const AI_HUB_ENDPOINT = '/o/ai-hub/v1.0';

export interface AIAssistantActionOutcome {
	response?: Response;
	success: boolean;
}

export interface ChatContext {
	fileUploadSelector?: string;
	groupId?: number | string;
	objectEntryFolderExternalReferenceCode?: string;
	[key: string]: unknown;
}

export async function createEventSource(chatbotExternalReferenceCode?: string) {
	const authorizationToken = await postAuthorizationToken();

	if (!authorizationToken) {
		return null;
	}

	let url = `${authorizationToken.serviceURL}${AI_HUB_ENDPOINT}/chats/subscribe`;

	if (chatbotExternalReferenceCode) {
		url += `?chatbotExternalReferenceCode=${encodeURIComponent(
			chatbotExternalReferenceCode
		)}`;
	}

	return new EventSource(url, {
		fetch: (input, init) =>
			fetch(input as RequestInfo, {
				...init,
				headers: new Headers({
					Accept: 'text/event-stream',
					Authorization: `Bearer ${authorizationToken.accessToken}`,
				}),
			}),
		withCredentials: true,
	});
}

async function executeHttpRequestAction({
	body,
	href,
	method,
}: HttpRequestAction) {
	const authorizationToken = await postAuthorizationToken();

	if (!authorizationToken) {
		return;
	}

	return await fetch(href, {
		body: JSON.stringify(body),
		headers: new Headers({
			'Accept': 'application/json',
			'Authorization': `Bearer ${authorizationToken.accessToken}`,
			'Content-Type': 'application/json',
			'Liferay-AI-Hub-Cell-On-Behalf-Of': authorizationToken.userToken,
		}),
		method,
	});
}

export async function getChatByExternalReferenceCodeMessagesPage({
	chatExternalReferenceCode,
	pageSize,
}: {
	chatExternalReferenceCode: string;
	pageSize: number;
}): Promise<StoredChatMessage[]> {
	const authorizationToken = await postAuthorizationToken();

	if (!authorizationToken) {
		throw new Error('Unable to authorize the chat messages request');
	}

	const response = await fetch(
		`${authorizationToken.serviceURL}${AI_HUB_ENDPOINT}/chats/by-external-reference-code/${encodeURIComponent(chatExternalReferenceCode)}/messages?page=1&pageSize=${pageSize}`,
		{
			headers: new Headers({
				'Accept': 'application/json',
				'Authorization': `Bearer ${authorizationToken.accessToken}`,
				'Liferay-AI-Hub-Cell-On-Behalf-Of':
					authorizationToken.userToken,
			}),
		}
	);

	if (response.status === 400 || response.status === 404) {
		throw new ChatNotFoundError(
			`Unable to find the chat: ${response.status}`
		);
	}

	if (!response.ok) {
		throw new Error(`Unable to get the chat messages: ${response.status}`);
	}

	const {items} = await response.json();

	return items ?? [];
}

export async function postChat({
	chatbotExternalReferenceCode,
}: {
	chatbotExternalReferenceCode?: string;
}): Promise<string> {
	const authorizationToken = await postAuthorizationToken();

	if (!authorizationToken) {
		throw new Error('Unable to authorize the chat request');
	}

	const response = await fetch(
		`${authorizationToken.serviceURL}${AI_HUB_ENDPOINT}/chats`,
		{
			body: JSON.stringify({chatbotExternalReferenceCode}),
			headers: new Headers({
				'Accept': 'application/json',
				'Authorization': `Bearer ${authorizationToken.accessToken}`,
				'Content-Type': 'application/json',
				'Liferay-AI-Hub-Cell-On-Behalf-Of':
					authorizationToken.userToken,
			}),
			method: 'POST',
		}
	);

	if (!response.ok) {
		throw new Error(`Unable to create the chat: ${response.status}`);
	}

	const {externalReferenceCode} = await response.json();

	if (!externalReferenceCode) {
		throw new Error('Unable to create the chat');
	}

	return externalReferenceCode;
}

export async function postChatByExternalReferenceCodeMessage({
	chatContext,
	chatExternalReferenceCode,
	chatbotExternalReferenceCode,
	eventSourceReference,
	instructionDefinitionScope,
	message,
}: {
	chatContext: ChatContext;
	chatExternalReferenceCode?: string | null;
	chatbotExternalReferenceCode?: string;
	eventSourceReference: string;
	instructionDefinitionScope: string;
	message: string;
}) {
	const authorizationToken = await postAuthorizationToken();

	if (!authorizationToken) {
		throw new Error('Unable to authorize the chat message request');
	}

	// With a chat, the path names the chat and the SSE key travels in the
	// body. Without one, the path is the SSE key, as before chats were kept.

	const response = await fetch(
		`${authorizationToken.serviceURL}${AI_HUB_ENDPOINT}/chats/by-external-reference-code/${chatExternalReferenceCode ? encodeURIComponent(chatExternalReferenceCode) : eventSourceReference}/messages`,
		{
			body: JSON.stringify({
				chatbotExternalReferenceCode,
				context: chatContext,
				instructionDefinitionScope,
				...(chatExternalReferenceCode && {
					sseEventSinkKey: eventSourceReference,
				}),
				text: message,
			}),
			headers: new Headers({
				'Accept': 'application/json',
				'Authorization': `Bearer ${authorizationToken.accessToken}`,
				'Content-Type': 'application/json',
				'Liferay-AI-Hub-Cell-On-Behalf-Of':
					authorizationToken.userToken,
			}),
			method: 'POST',
		}
	);

	if (!response.ok) {
		throwIfRequestTooLarge(
			response,
			Liferay.Language.get(
				'the-message-is-too-long-shorten-it-and-try-again'
			)
		);

		throw new Error(`Unable to send the chat message: ${response.status}`);
	}

	return response;
}

export async function requestActionOutcome(
	httpRequestAction: HttpRequestAction
): Promise<AIAssistantActionOutcome> {
	try {
		const response = await executeHttpRequestAction(httpRequestAction);

		return {response, success: response?.ok ?? false};
	}
	catch {
		return {success: false};
	}
}
