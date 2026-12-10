/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {liferayConfig} from '../../liferay.config';
import getRandomString from '../../utils/getRandomString';
import {ApiHelpers} from '../ApiHelpers';

type CommerceShippingFixedOption = {
	commerceShippingFixedOptionId: number;
	commerceShippingMethodId: number;
	groupId: number;
	key: string;
};

export class JSONWebServicesCommerceShippingFixedOptionApiHelper {
	readonly apiHelpers: ApiHelpers;
	readonly basePath: string;

	constructor(apiHelpers: ApiHelpers) {
		this.apiHelpers = apiHelpers;
		this.basePath = '/api/jsonws/commerce.commerceshippingfixedoption';
	}

	async addCommerceShippingFixedOption(
		commerceShippingMethodId: number,
		groupId: number,
		name: string
	): Promise<CommerceShippingFixedOption> {
		const urlSearchParams = new URLSearchParams();

		urlSearchParams.append('groupId', String(groupId));
		urlSearchParams.append(
			'commerceShippingMethodId',
			String(commerceShippingMethodId)
		);
		urlSearchParams.append('amount', '1');
		urlSearchParams.append('-descriptionMap', '');
		urlSearchParams.append('key', getRandomString());
		urlSearchParams.append('nameMap', JSON.stringify({en_US: name}));
		urlSearchParams.append('priority', '1');

		return this.apiHelpers.post(
			`${liferayConfig.environment.baseUrl}${this.basePath}/add-commerce-shipping-fixed-option`,
			{
				data: urlSearchParams.toString(),
				failOnStatusCode: true,
				headers: await this.apiHelpers.getJSONWebServicesHeaders(),
			}
		);
	}
}
