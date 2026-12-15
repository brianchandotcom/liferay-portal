/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

export function setupShadowRootStyles(shadowRoot, inlineStyles = []) {
	shadowRoot.host.style.visibility = 'hidden';

	inlineStyles.forEach((cssText) => {
		const styleElement = document.createElement('style');

		styleElement.textContent = cssText;

		shadowRoot.appendChild(styleElement);
	});

	document.querySelectorAll('link[rel="stylesheet"]').forEach((link) => {
		shadowRoot.appendChild(link.cloneNode(true));
	});

	requestAnimationFrame(() => {
		shadowRoot.host.style.visibility = '';
	});
}
