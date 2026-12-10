/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {liferayConfig} from '../../liferay.config';
import {ApiHelpers} from '../ApiHelpers';

type CommerceShippingMethod = {
	active: boolean;
	commerceShippingMethodId: number;
	engineKey: string;
	groupId: number;
};

export class JSONWebServicesCommerceShippingMethodApiHelper {
	readonly apiHelpers: ApiHelpers;
	readonly basePath: string;

	constructor(apiHelpers: ApiHelpers) {
		this.apiHelpers = apiHelpers;
		this.basePath = '/api/jsonws/commerce.commerceshippingmethod';
	}

	async addCommerceShippingMethod(
		engineKey: string,
		groupId: number,
		name: string
	): Promise<CommerceShippingMethod> {
		const urlSearchParams = new URLSearchParams();

		urlSearchParams.append('groupId', String(groupId));
		urlSearchParams.append('nameMap', JSON.stringify({en_US: name}));
		urlSearchParams.append('-descriptionMap', '');
		urlSearchParams.append('active', 'true');
		urlSearchParams.append('engineKey', engineKey);
		urlSearchParams.append('-imageFile', '');
		urlSearchParams.append('priority', '1');
		urlSearchParams.append('-trackingURL', '');

		return this.apiHelpers.post(
			`${liferayConfig.environment.baseUrl}${this.basePath}/add-commerce-shipping-method`,
			{
				data: urlSearchParams.toString(),
				failOnStatusCode: true,
				headers: await this.apiHelpers.getJSONWebServicesHeaders(),
			}
		);
	}
}
