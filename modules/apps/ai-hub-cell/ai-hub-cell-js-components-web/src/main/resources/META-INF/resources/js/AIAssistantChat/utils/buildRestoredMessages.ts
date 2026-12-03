/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {Message, StoredChatMessage} from '../types';
import buildAssistantMessage from './buildAssistantMessage';

export default function buildRestoredMessages(
	storedChatMessages: StoredChatMessage[]
): Message[] {
	const messages: Message[] = [];

	// AI Hub returns the newest message first

	for (const storedChatMessage of [...storedChatMessages].reverse()) {
		if (!storedChatMessage.text) {
			continue;
		}

		if (storedChatMessage.type === 'user') {
			messages.push({
				restored: true,
				sender: 'user',
				text: storedChatMessage.text,
			});
		}
		else {
			messages.push({
				...buildAssistantMessage({data: storedChatMessage.text}),
				restored: true,
			});
		}
	}

	return messages;
}
