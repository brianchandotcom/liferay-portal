/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import buildRestoredMessages from '../../../../src/main/resources/META-INF/resources/js/AIAssistantChat/utils/buildRestoredMessages';

describe('buildRestoredMessages', () => {
	it('shows the messages oldest first, like live ones', () => {
		expect(
			buildRestoredMessages([
				{
					agentDefinitionExternalReferenceCodes: ['agent-1'],
					text: 'answer',
					type: 'ai',
				},
				{text: 'question', type: 'user'},
			])
		).toEqual([
			{restored: true, sender: 'user', text: 'question'},
			{
				agentDefinitionExternalReferenceCodes: ['agent-1'],
				restored: true,
				sender: 'assistant',
				text: 'answer',
			},
		]);
	});

	it('skips a message without text', () => {
		expect(
			buildRestoredMessages([
				{text: 'answer', type: 'ai'},
				{type: 'user'},
				{text: 'question', type: 'user'},
			])
		).toEqual([
			{restored: true, sender: 'user', text: 'question'},
			{
				agentDefinitionExternalReferenceCodes: [],
				restored: true,
				sender: 'assistant',
				text: 'answer',
			},
		]);
	});

	it('shows a refused reply as text', () => {
		expect(
			buildRestoredMessages([
				{text: 'I cannot fulfill this request.', type: 'system'},
				{text: 'question', type: 'user'},
			]).at(-1)
		).toEqual({
			agentDefinitionExternalReferenceCodes: [],
			restored: true,
			sender: 'assistant',
			text: 'I cannot fulfill this request.',
		});
	});
});
