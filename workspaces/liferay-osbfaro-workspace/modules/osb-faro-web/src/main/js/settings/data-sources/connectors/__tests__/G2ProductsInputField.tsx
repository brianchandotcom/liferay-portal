jest.mock('../mutations/createDataSource', () => ({
	createDataSource: jest.fn(() => Promise.resolve({id: '42'})),
}));

jest.mock('../queries/fetchConnector', () => ({
	fetchConnector: jest.fn(),
}));

jest.mock('../queries/fetchDataSource', () => ({
	fetchDataSource: jest.fn(),
}));

jest.mock('../queries/fetchDataSourceEntities', () => ({
	fetchDataSourceEntities: jest.fn(() => Promise.resolve([])),
}));

jest.mock('../queries/fetchDataSourceInputs', () => ({
	fetchDataSourceInputs: jest.fn(),
}));

jest.mock('../queries/fetchG2Products', () => ({
	fetchG2Products: jest.fn(),
}));

import ConnectorCreatePage from '../ConnectorCreatePage';
import ConnectorEditPage from '../ConnectorEditPage';
import React from 'react';
import {createDataSource} from '../mutations/createDataSource';
import {fetchConnector} from '../queries/fetchConnector';
import {fetchDataSourceInputs} from '../queries/fetchDataSourceInputs';
import {fetchG2Products} from '../queries/fetchG2Products';
import {fireEvent, render, screen, waitFor} from 'test/render';
import {
	EXPIRED_G2_DATA_SOURCE,
	G2,
	G2_DATA_SOURCE,
	G2_DATA_SOURCE_INPUTS,
} from '../__fixtures__/connectors';
import {WorkspacePage} from 'test/mock-page-context';

const G2_PRODUCTS = [
	{id: 'f24491ad', name: 'Analytics Cloud'},
	{id: 'a8c2e7f1', name: 'Liferay DXP'},
];

const enterAPIToken = async () => {
	fireEvent.change(await screen.findByLabelText(/API Token/), {
		target: {value: 'secret'},
	});
};

const renderConnectorCreatePage = () =>
	render(
		<ConnectorCreatePage groupId="23" providerType={G2.providerType} />,
		{wrapper: WorkspacePage}
	);

const pickProduct = async (name: string) => {
	fireEvent.focus(screen.getByRole('combobox', {name: 'Product IDs'}));
	fireEvent.click(await screen.findByRole('option', {name}));
};

const waitForProductsToLoad = () =>
	waitFor(() =>
		expect(
			screen.getByRole('combobox', {name: 'Product IDs'})
		).toBeEnabled()
	);

describe('G2ProductsInputField', () => {
	beforeEach(() => {
		(fetchConnector as jest.Mock).mockResolvedValue(G2);
	});

	afterEach(() => jest.clearAllMocks());

	it('the user cannot pick products before entering the API token', async () => {
		renderConnectorCreatePage();

		expect(
			await screen.findByRole('combobox', {name: 'Product IDs'})
		).toBeDisabled();
	});

	it('the user picks several products among the products of their API token', async () => {
		(fetchG2Products as jest.Mock).mockResolvedValue(G2_PRODUCTS);

		renderConnectorCreatePage();

		await enterAPIToken();
		await waitForProductsToLoad();

		await pickProduct('Liferay DXP');
		await pickProduct('Analytics Cloud');

		fireEvent.change(screen.getByLabelText(/Data Source Name/i), {
			target: {value: 'My G2'},
		});

		fireEvent.click(screen.getByRole('button', {name: /^connect$/i}));

		await waitFor(() =>
			expect(createDataSource).toHaveBeenCalledWith(
				expect.objectContaining({
					inputs: {
						APIToken: 'secret',
						ProductIds: 'a8c2e7f1,f24491ad',
					},
				})
			)
		);
	});

	it('the user cannot pick products after clearing the API token', async () => {
		(fetchG2Products as jest.Mock).mockResolvedValue(G2_PRODUCTS);

		renderConnectorCreatePage();

		await enterAPIToken();
		await waitForProductsToLoad();

		fireEvent.change(screen.getByLabelText(/API Token/), {
			target: {value: ''},
		});

		await waitFor(() =>
			expect(
				screen.getByRole('combobox', {name: 'Product IDs'})
			).toBeDisabled()
		);
	});

	it('the user enters the product IDs when G2 lists no products', async () => {
		(fetchG2Products as jest.Mock).mockResolvedValue([]);

		renderConnectorCreatePage();

		await enterAPIToken();

		expect(
			await screen.findByRole('textbox', {name: /Product IDs/})
		).toBeInTheDocument();
		expect(
			screen.getByText(
				/^g2 does not list the products of this api token\. enter the product ids separated by commas\.$/i
			)
		).toBeInTheDocument();
		expect(
			screen.queryByRole('combobox', {name: 'Product IDs'})
		).not.toBeInTheDocument();
	});

	it('the user enters the product IDs when listing the products fails', async () => {
		(fetchG2Products as jest.Mock).mockRejectedValue(
			new Error('Forbidden')
		);

		renderConnectorCreatePage();

		await enterAPIToken();

		expect(
			await screen.findByRole('textbox', {name: /Product IDs/})
		).toBeInTheDocument();
	});

	describe('while editing', () => {
		beforeEach(() => {
			(fetchDataSourceInputs as jest.Mock).mockResolvedValue(
				G2_DATA_SOURCE_INPUTS
			);
			(fetchG2Products as jest.Mock).mockResolvedValue(G2_PRODUCTS);
		});

		it('the user sees the saved products while the data source is connected', async () => {
			render(
				<ConnectorEditPage dataSource={G2_DATA_SOURCE} groupId="23" />,
				{wrapper: WorkspacePage}
			);

			expect(
				await screen.findByText('Analytics Cloud')
			).toBeInTheDocument();
			expect(screen.getByText('Liferay DXP')).toBeInTheDocument();
			expect(
				screen.getByRole('combobox', {name: 'Product IDs'})
			).toBeDisabled();
		});

		it('the user removes a product when the credentials are invalid', async () => {
			render(
				<ConnectorEditPage
					dataSource={EXPIRED_G2_DATA_SOURCE}
					groupId="23"
				/>,
				{wrapper: WorkspacePage}
			);

			await waitForProductsToLoad();

			fireEvent.click(
				await screen.findByRole('button', {
					name: 'Remove Analytics Cloud',
				})
			);

			expect(screen.queryByText('Analytics Cloud')).toBeNull();
			expect(screen.getByText('Liferay DXP')).toBeInTheDocument();
		});
	});
});
