/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {act, renderHook} from '@testing-library/react';

import {
	createEventSource,
	getChatByExternalReferenceCodeMessagesPage,
	postChat,
	postChatByExternalReferenceCodeMessage,
} from '../../../src/main/resources/META-INF/resources/js/AIAssistantChat/api';
import useAIChat from '../../../src/main/resources/META-INF/resources/js/AIAssistantChat/useAIChat';
import postAgentInstance from '../../../src/main/resources/META-INF/resources/js/utils/postAgentInstance';

jest.mock(
	'../../../src/main/resources/META-INF/resources/js/AIAssistantChat/api',
	() => ({
		createEventSource: jest.fn(() => Promise.resolve(null)),
		getChatByExternalReferenceCodeMessagesPage: jest.fn(() =>
			Promise.resolve([])
		),
		postChat: jest.fn(() => Promise.resolve('chat-1')),
		postChatByExternalReferenceCodeMessage: jest.fn(() =>
			Promise.resolve()
		),
	})
);

jest.mock(
	'../../../src/main/resources/META-INF/resources/js/utils/postAgentInstance',
	() => jest.fn(() => Promise.resolve())
);

const mockCreateEventSource = createEventSource as jest.MockedFunction<
	typeof createEventSource
>;
const mockPostAgentInstance = postAgentInstance as jest.MockedFunction<
	typeof postAgentInstance
>;
const mockPostChat =
	postChatByExternalReferenceCodeMessage as jest.MockedFunction<
		typeof postChatByExternalReferenceCodeMessage
	>;

describe('useAIChat', () => {
	beforeEach(() => {
		mockCreateEventSource.mockReset();
		mockCreateEventSource.mockResolvedValue(null as never);
		mockPostAgentInstance.mockReset();
		mockPostAgentInstance.mockResolvedValue(undefined as never);
		mockPostChat.mockReset();
		mockPostChat.mockResolvedValue(undefined as never);
	});

	function getLiferayHandler(name: string) {
		return (Liferay.on as jest.Mock).mock.calls
			.filter(([eventName]) => eventName === name)
			.at(-1)?.[1];
	}

	async function renderSubscribed() {
		const listeners: Record<string, (event: {data: string}) => void> = {};

		const fakeEventSource = {
			addEventListener: jest.fn(
				(type: string, handler: (event: {data: string}) => void) => {
					listeners[type] = handler;
				}
			),
			close: jest.fn(),
			emit(type: string, data: string) {
				listeners[type]?.({data});
			},
		};

		mockCreateEventSource.mockResolvedValue(fakeEventSource as never);

		const {result} = renderHook(() =>
			useAIChat({instructionDefinitionScope: ''})
		);

		await act(async () => {});

		await act(async () => {
			fakeEventSource.emit('Subscribe', 'reference-1');
		});

		return {fakeEventSource, result};
	}

	it('answers a message with an error when the request fails', async () => {
		mockPostChat.mockRejectedValue(new Error('Request failed'));

		const {result} = await renderSubscribed();

		let sent;

		await act(async () => {
			sent = await result.current.sendMessage('Tag this article');
		});

		expect(sent).toBe(false);
		expect(result.current.messages).toEqual([
			{sender: 'user', text: 'Tag this article'},
			expect.objectContaining({error: true, sender: 'assistant'}),
		]);
		expect(result.current.isGenerating).toBe(false);
	});

	it('reports success when the request is accepted', async () => {
		const {result} = await renderSubscribed();

		let sent;

		await act(async () => {
			sent = await result.current.sendMessage('Tag this article');
		});

		expect(sent).toBe(true);
		expect(result.current.messages).toEqual([
			{sender: 'user', text: 'Tag this article'},
		]);
	});

	it('answers a message sent with no connection with an error', async () => {
		const {result} = renderHook(() =>
			useAIChat({instructionDefinitionScope: ''})
		);

		await act(async () => {});

		let sent;

		await act(async () => {
			sent = await result.current.sendMessage('Tag this article');
		});

		expect(sent).toBe(false);
		expect(result.current.messages).toEqual([
			{sender: 'user', text: 'Tag this article'},
			expect.objectContaining({error: true, sender: 'assistant'}),
		]);
		expect(result.current.isGenerating).toBe(false);
		expect(Liferay.Util.openToast).toHaveBeenCalledWith(
			expect.objectContaining({type: 'danger'})
		);
		expect(mockPostChat).not.toHaveBeenCalled();
	});

	it('answers an open request with no connection with an error', async () => {
		const {result} = renderHook(() =>
			useAIChat({instructionDefinitionScope: ''})
		);

		await act(async () => {});

		const handleOpen = getLiferayHandler('openAIAssistantChat');

		await act(async () => {
			handleOpen({
				agentContext: {count: 3, entries: '[{"id": 30}]'},
				agentDefinitionExternalReferenceCode: 'L_CATEGORIZE_CONTENT',
				message: 'add-categories',
			});
		});

		expect(result.current.messages).toEqual([
			{sender: 'user', text: 'add-categories'},
			expect.objectContaining({error: true, sender: 'assistant'}),
		]);
		expect(result.current.isGenerating).toBe(false);
		expect(mockPostAgentInstance).not.toHaveBeenCalled();
	});

	it('starts the agent of an open request on the chat subscription', async () => {
		const {result} = await renderSubscribed();

		const handleOpen = getLiferayHandler('openAIAssistantChat');

		await act(async () => {
			handleOpen({
				agentContext: {count: 3, entries: '[{"id": 30}]'},
				agentDefinitionExternalReferenceCode: 'L_CATEGORIZE_CONTENT',
				message: 'add-categories',
			});
		});

		expect(mockPostAgentInstance).toHaveBeenCalledWith({
			agent: 'L_CATEGORIZE_CONTENT',
			context: {count: 3, entries: '[{"id": 30}]'},
			sseEventSinkKey: 'reference-1',
		});
		expect(mockPostChat).not.toHaveBeenCalled();
		expect(result.current.isGenerating).toBe(true);
		expect(result.current.messages).toEqual([
			{sender: 'user', text: 'add-categories'},
		]);
	});

	it('starts the agent of an open request without a message and adds no user message', async () => {
		const {result} = await renderSubscribed();

		const handleOpen = getLiferayHandler('openAIAssistantChat');

		await act(async () => {
			handleOpen({
				agentContext: {count: 5, entries: '[{"id": 30}]'},
				agentDefinitionExternalReferenceCode: 'L_CATEGORIZE_CONTENT',
			});
		});

		expect(mockPostAgentInstance).toHaveBeenCalledWith({
			agent: 'L_CATEGORIZE_CONTENT',
			context: {count: 5, entries: '[{"id": 30}]'},
			sseEventSinkKey: 'reference-1',
		});
		expect(result.current.isGenerating).toBe(true);
		expect(result.current.messages).toEqual([]);
	});

	function createFakeEventSource() {
		const listeners: Record<string, (event: {data: string}) => void> = {};

		return {
			addEventListener: jest.fn(
				(type: string, handler: (event: {data: string}) => void) => {
					listeners[type] = handler;
				}
			),
			close: jest.fn(),
			emit(type: string, data: string) {
				listeners[type]?.({data});
			},
		};
	}

	function renderWithChatbot(chatbotExternalReferenceCode?: string) {
		return renderHook(
			(props: {chatbotExternalReferenceCode?: string}) =>
				useAIChat({
					chatbotExternalReferenceCode:
						props.chatbotExternalReferenceCode,
					instructionDefinitionScope: '',
				}),
			{initialProps: {chatbotExternalReferenceCode}}
		);
	}

	it('subscribes with the chatbot', async () => {
		renderWithChatbot('chatbot-1');

		await act(async () => {});

		expect(mockCreateEventSource).toHaveBeenCalledTimes(1);
		expect(mockCreateEventSource).toHaveBeenCalledWith('chatbot-1');
	});

	it('subscribes again when the chatbot changes before a message is sent', async () => {
		const fakeEventSource1 = createFakeEventSource();
		const fakeEventSource2 = createFakeEventSource();

		mockCreateEventSource
			.mockResolvedValueOnce(fakeEventSource1 as never)
			.mockResolvedValueOnce(fakeEventSource2 as never);

		const {rerender, result} = renderWithChatbot();

		await act(async () => {});

		await act(async () => {
			fakeEventSource1.emit('Subscribe', 'reference-1');
		});

		rerender({chatbotExternalReferenceCode: 'chatbot-1'});

		await act(async () => {});

		expect(mockCreateEventSource).toHaveBeenLastCalledWith('chatbot-1');
		expect(fakeEventSource1.close).toHaveBeenCalled();

		await act(async () => {
			fakeEventSource2.emit('Subscribe', 'reference-2');
		});

		await act(async () => {
			await result.current.sendMessage('Hello');
		});

		expect(mockPostChat).toHaveBeenCalledWith(
			expect.objectContaining({
				chatbotExternalReferenceCode: 'chatbot-1',
				eventSourceReference: 'reference-2',
			})
		);
	});

	it('keeps the subscription when the chatbot changes after a message is sent', async () => {
		const fakeEventSource = createFakeEventSource();

		mockCreateEventSource.mockResolvedValue(fakeEventSource as never);

		const {rerender, result} = renderWithChatbot('chatbot-1');

		await act(async () => {});

		await act(async () => {
			fakeEventSource.emit('Subscribe', 'reference-1');
		});

		await act(async () => {
			await result.current.sendMessage('Hello');
		});

		rerender({chatbotExternalReferenceCode: 'chatbot-2'});

		await act(async () => {});

		expect(mockCreateEventSource).toHaveBeenCalledTimes(1);
		expect(fakeEventSource.close).not.toHaveBeenCalled();
	});

	it('keeps the subscription when the chatbot is cleared', async () => {
		const fakeEventSource = createFakeEventSource();

		mockCreateEventSource.mockResolvedValue(fakeEventSource as never);

		const {rerender} = renderWithChatbot('chatbot-1');

		await act(async () => {});

		rerender({chatbotExternalReferenceCode: undefined});

		await act(async () => {});

		expect(mockCreateEventSource).toHaveBeenCalledTimes(1);
		expect(fakeEventSource.close).not.toHaveBeenCalled();
	});

	it('closes a subscription that opens after it was replaced', async () => {
		const fakeEventSource1 = createFakeEventSource();
		const fakeEventSource2 = createFakeEventSource();

		let resolveEventSource1: (value: never) => void = () => {};

		mockCreateEventSource
			.mockReturnValueOnce(
				new Promise((resolve) => {
					resolveEventSource1 = resolve;
				})
			)
			.mockResolvedValueOnce(fakeEventSource2 as never);

		const {rerender} = renderWithChatbot();

		rerender({chatbotExternalReferenceCode: 'chatbot-1'});

		await act(async () => {});

		await act(async () => {
			resolveEventSource1(fakeEventSource1 as never);
		});

		expect(fakeEventSource1.close).toHaveBeenCalled();
		expect(fakeEventSource1.addEventListener).not.toHaveBeenCalled();
		expect(fakeEventSource2.close).not.toHaveBeenCalled();
	});

	it('keeps the generating indicator until every balloon has finished', async () => {
		const {result} = renderHook(() =>
			useAIChat({instructionDefinitionScope: ''})
		);

		await act(async () => {});

		act(() => {
			result.current.setBalloonGenerating('balloon-1', true);
			result.current.setBalloonGenerating('balloon-2', true);
		});

		expect(result.current.isGenerating).toBe(true);

		act(() => {
			result.current.setBalloonGenerating('balloon-1', false);
		});

		expect(result.current.isGenerating).toBe(true);

		act(() => {
			result.current.setBalloonGenerating('balloon-2', false);
		});

		expect(result.current.isGenerating).toBe(false);
	});

	it('shows no progress message when the event cannot be read', async () => {
		const {fakeEventSource, result} = await renderSubscribed();

		await act(async () => {
			await result.current.sendMessage('Generate two blogs');
		});

		await act(async () => {
			fakeEventSource.emit('Progress Updated', 'invalid');
		});

		expect(result.current.isGenerating).toBe(true);
		expect(result.current.progressMessage).toBeNull();
	});

	it('shows the progress message of the running node until the answer arrives', async () => {
		const {fakeEventSource, result} = await renderSubscribed();

		await act(async () => {
			await result.current.sendMessage('Generate two blogs');
		});

		await act(async () => {
			fakeEventSource.emit(
				'Progress Updated',
				JSON.stringify({data: 'Get Taxonomy Categories'})
			);
		});

		expect(result.current.progressMessage).toBe('Get Taxonomy Categories');

		await act(async () => {
			fakeEventSource.emit(
				'Chat Message Sent',
				JSON.stringify({data: 'Here are your blogs'})
			);
		});

		expect(result.current.progressMessage).toBeNull();
	});
});

describe('useAIChat with saved chats', () => {
	const STORAGE_KEY = 'aihub.chat.1.2.L_AI_HUB_DEFAULT';

	const {getCompanyId, getUserId} = Liferay.ThemeDisplay;

	const mockCreateChat = postChat as jest.MockedFunction<typeof postChat>;
	const mockGetMessagesPage =
		getChatByExternalReferenceCodeMessagesPage as jest.MockedFunction<
			typeof getChatByExternalReferenceCodeMessagesPage
		>;
	const mockSendMessage =
		postChatByExternalReferenceCodeMessage as jest.MockedFunction<
			typeof postChatByExternalReferenceCodeMessage
		>;

	beforeEach(() => {
		Liferay.FeatureFlags['LPD-114111'] = true;
		Liferay.ThemeDisplay.getCompanyId = () => '1';
		Liferay.ThemeDisplay.getUserId = () => '2';

		mockCreateChat.mockReset();
		mockCreateChat.mockResolvedValue('chat-1');
		mockGetMessagesPage.mockReset();
		mockGetMessagesPage.mockResolvedValue([]);
		mockSendMessage.mockReset();
		mockSendMessage.mockResolvedValue(undefined as never);
	});

	afterEach(() => {
		Liferay.FeatureFlags['LPD-114111'] = false;
		Liferay.ThemeDisplay.getCompanyId = getCompanyId;
		Liferay.ThemeDisplay.getUserId = getUserId;

		document.cookie = 'CONSENT_TYPE_FUNCTIONAL=; max-age=0; path=/';

		jest.useRealTimers();

		window.localStorage.clear();
	});

	async function renderSubscribed(initialProps = {sessionKey: 0}) {
		const listeners: Record<string, (event: {data: string}) => void> = {};

		(createEventSource as jest.Mock).mockResolvedValue({
			addEventListener: jest.fn(
				(type: string, handler: (event: {data: string}) => void) => {
					listeners[type] = handler;
				}
			),
			close: jest.fn(),
		});

		const hook = renderHook(
			({sessionKey}) =>
				useAIChat({instructionDefinitionScope: '', sessionKey}),
			{initialProps}
		);

		await act(async () => {});

		await act(async () => {
			listeners['Subscribe']({data: 'sse-key-1'});
		});

		return hook;
	}

	it('creates the chat on the first message, keeps its id and sends every message to it', async () => {
		const {result} = await renderSubscribed();

		await act(async () => {
			await result.current.sendMessage('first');
		});

		await act(async () => {
			await result.current.sendMessage('second');
		});

		expect(mockCreateChat).toHaveBeenCalledTimes(1);
		expect(window.localStorage.getItem(STORAGE_KEY)).toBe('chat-1');
		expect(mockSendMessage).toHaveBeenCalledTimes(2);
		expect(mockSendMessage).toHaveBeenLastCalledWith(
			expect.objectContaining({
				chatExternalReferenceCode: 'chat-1',
				eventSourceReference: 'sse-key-1',
				message: 'second',
			})
		);
	});

	it('sends the old way and stores nothing when AI Hub refuses the chat', async () => {
		mockCreateChat.mockRejectedValue(new Error('400'));

		const {result} = await renderSubscribed();

		await act(async () => {
			await result.current.sendMessage('first');
		});

		await act(async () => {
			await result.current.sendMessage('second');
		});

		expect(mockCreateChat).toHaveBeenCalledTimes(1);
		expect(window.localStorage.length).toBe(0);
		expect(mockSendMessage).toHaveBeenLastCalledWith(
			expect.objectContaining({chatExternalReferenceCode: null})
		);
	});

	it('creates and stores nothing when functional cookies are declined', async () => {
		document.cookie = 'CONSENT_TYPE_FUNCTIONAL=false; path=/';

		const {result} = await renderSubscribed();

		await act(async () => {
			await result.current.sendMessage('first');
		});

		expect(mockCreateChat).not.toHaveBeenCalled();
		expect(window.localStorage.length).toBe(0);
		expect(mockSendMessage).toHaveBeenCalledWith(
			expect.objectContaining({chatExternalReferenceCode: null})
		);
	});

	it('works as before when the feature flag is disabled', async () => {
		Liferay.FeatureFlags['LPD-114111'] = false;

		window.localStorage.setItem(STORAGE_KEY, 'chat-1');

		const {result} = await renderSubscribed();

		await act(async () => {
			await result.current.sendMessage('first');
		});

		expect(mockGetMessagesPage).not.toHaveBeenCalled();
		expect(mockCreateChat).not.toHaveBeenCalled();
		expect(mockSendMessage).toHaveBeenCalledWith(
			expect.objectContaining({chatExternalReferenceCode: null})
		);
	});

	it('restores the stored chat when the panel opens', async () => {
		window.localStorage.setItem(STORAGE_KEY, 'chat-1');

		mockGetMessagesPage.mockResolvedValue([
			{text: 'answer', type: 'ai'},
			{text: 'question', type: 'user'},
		]);

		const {result} = await renderSubscribed();

		expect(mockGetMessagesPage).toHaveBeenCalledWith({
			chatExternalReferenceCode: 'chat-1',
			pageSize: 30,
		});
		expect(result.current.messages).toEqual([
			{restored: true, sender: 'user', text: 'question'},
			expect.objectContaining({
				restored: true,
				sender: 'assistant',
				text: 'answer',
			}),
		]);

		await act(async () => {
			await result.current.sendMessage('next');
		});

		expect(mockCreateChat).not.toHaveBeenCalled();
		expect(mockSendMessage).toHaveBeenCalledWith(
			expect.objectContaining({chatExternalReferenceCode: 'chat-1'})
		);
	});

	it('starts empty without an error when the stored chat is not found', async () => {
		window.localStorage.setItem(STORAGE_KEY, 'chat-1');

		mockGetMessagesPage.mockResolvedValue(null);

		const {result} = await renderSubscribed();

		expect(result.current.messages).toEqual([]);
		expect(window.localStorage.getItem(STORAGE_KEY)).toBeNull();
	});

	it('shows and logs an unexpected error and keeps the chat on other errors', async () => {
		const consoleWarn = jest
			.spyOn(console, 'warn')
			.mockImplementation(() => {});

		window.localStorage.setItem(STORAGE_KEY, 'chat-1');

		mockGetMessagesPage.mockRejectedValue(new Error('500'));

		const {result} = await renderSubscribed();

		expect(consoleWarn).toHaveBeenCalledWith('500');
		expect(result.current.isRestoring).toBe(false);
		expect(result.current.messages).toEqual([
			{
				error: true,
				sender: 'assistant',
				text: 'an-unexpected-error-occurred',
			},
		]);
		expect(window.localStorage.getItem(STORAGE_KEY)).toBe('chat-1');

		consoleWarn.mockRestore();
	});

	it('starts an empty chat and drops the stored one on a new session', async () => {
		window.localStorage.setItem(STORAGE_KEY, 'chat-1');

		mockGetMessagesPage.mockResolvedValue([
			{text: 'question', type: 'user'},
		]);

		const {rerender, result} = await renderSubscribed();

		expect(result.current.messages).toHaveLength(1);

		await act(async () => {
			rerender({sessionKey: 1});
		});

		expect(result.current.messages).toEqual([]);
		expect(window.localStorage.getItem(STORAGE_KEY)).toBeNull();
		expect(mockGetMessagesPage).toHaveBeenCalledTimes(1);
	});

	it('keeps sending to its own chat after another tab stores a new one', async () => {
		window.localStorage.setItem(STORAGE_KEY, 'chat-1');

		const {result} = await renderSubscribed();

		window.localStorage.setItem(STORAGE_KEY, 'chat-2');

		await act(async () => {
			await result.current.sendMessage('next');
		});

		expect(mockSendMessage).toHaveBeenLastCalledWith(
			expect.objectContaining({chatExternalReferenceCode: 'chat-1'})
		);
	});

	it('sends a message started during the restore to the restored chat, after its messages', async () => {
		window.localStorage.setItem(STORAGE_KEY, 'chat-1');

		let resolveRestore: (value: never) => void = () => {};

		mockGetMessagesPage.mockReturnValueOnce(
			new Promise((resolve) => {
				resolveRestore = resolve;
			})
		);

		const {result} = await renderSubscribed();

		let sendPromise: Promise<unknown> = Promise.resolve();

		await act(async () => {
			sendPromise = result.current.sendMessage('next');
		});

		expect(mockSendMessage).not.toHaveBeenCalled();

		await act(async () => {
			resolveRestore([{text: 'question', type: 'user'}] as never);

			await sendPromise;
		});

		expect(mockCreateChat).not.toHaveBeenCalled();
		expect(mockSendMessage).toHaveBeenCalledWith(
			expect.objectContaining({
				chatExternalReferenceCode: 'chat-1',
				message: 'next',
			})
		);
		expect(result.current.messages[0]).toEqual({
			restored: true,
			sender: 'user',
			text: 'question',
		});
	});

	it('drops a restore that ends after a new chat started', async () => {
		window.localStorage.setItem(STORAGE_KEY, 'chat-1');

		let resolveRestore: (value: never) => void = () => {};

		mockGetMessagesPage.mockReturnValueOnce(
			new Promise((resolve) => {
				resolveRestore = resolve;
			})
		);

		const {rerender, result} = await renderSubscribed();

		expect(result.current.isRestoring).toBe(true);

		await act(async () => {
			rerender({sessionKey: 1});
		});

		await act(async () => {
			resolveRestore([{text: 'old question', type: 'user'}] as never);
		});

		expect(result.current.isRestoring).toBe(false);
		expect(result.current.messages).toEqual([]);
	});
});
