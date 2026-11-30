import * as data from 'test/data';
import LiferayOverview from '../LiferayOverview';
import mockStore from 'test/mock-store';
import React from 'react';
import {DataSource} from 'shared/util/records';
import {DataSourceStatuses} from 'shared/util/constants';
import {fetchToken} from 'shared/api/data-source';
import {MemoryRouter, Route, Routes as RouterRoutes} from 'react-router-dom';
import {MockedProvider} from '@apollo/client/testing';
import {Provider} from 'react-redux';
import {act, render, waitFor} from '@testing-library/react';

const mockUseCurrentUser = jest.fn();

jest.mock('shared/api/data-source');

jest.mock('shared/hooks/useCurrentUser', () => ({
	useCurrentUser: () => mockUseCurrentUser()
}));

jest.mock('shared/hooks/useRequest', () => ({
	useRequest: () => ({
		data: {
			channelsCount: 5,
			groupsCount: 10,
			individualsCount: 100
		},
		loading: false
	})
}));

const defaultProps = {
	dataSource: new DataSource(data.mockLiferayDataSource())
};

const WrappedComponent = ({store = mockStore(), ...props}) => (
	<Provider store={store}>
		<MemoryRouter
			initialEntries={['/workspace/23/settings/data-source/test']}
		>
			<RouterRoutes>
				<Route
					element={
						<MockedProvider>
							<LiferayOverview {...defaultProps} {...props} />
						</MockedProvider>
					}
					path='/workspace/:groupId/settings/data-source/:id/*'
				/>
			</RouterRoutes>
		</MemoryRouter>
	</Provider>
);

const getAlerts = store => Object.values(store.getState().get('alerts').toJS());

const disconnectedDataSource = new DataSource(
	data.mockLiferayDataSource(1, {status: DataSourceStatuses.Inactive})
);

describe('LiferayOverview', () => {
	beforeEach(() => {
		jest.clearAllMocks();

		mockUseCurrentUser.mockReturnValue({isAdmin: () => true});
	});

	it('should render', async () => {
		const {container} = render(<WrappedComponent />);

		expect(container).toMatchSnapshot();
	});

	it('should show the token of a disconnected data source to an admin', async () => {
		const {findByDisplayValue, getByText, queryByText} = render(
			<WrappedComponent dataSource={disconnectedDataSource} />
		);

		await findByDisplayValue('Test Token');

		expect(fetchToken).toHaveBeenCalledWith('23', 'test');
		expect(getByText(/you can reconnect to resume syncing/i)).toBeInTheDocument();
		expect(queryByText(/contact a workspace administrator/i)).toBeNull();
	});

	it('should show a single error and keep retrying silently when the token request fails', async () => {
		fetchToken
			.mockRejectedValueOnce(new Error())
			.mockRejectedValueOnce(new Error());

		const store = mockStore();

		const {findByDisplayValue, getByDisplayValue} = render(
			<WrappedComponent
				dataSource={disconnectedDataSource}
				store={store}
			/>
		);

		await waitFor(() =>
			expect(getAlerts(store)).toContainEqual(
				expect.objectContaining({
					message: expect.stringMatching(
						/there was an error processing your request/i
					)
				})
			)
		);

		expect(getByDisplayValue(/loading/i)).toBeInTheDocument();

		await act(async () => {
			jest.advanceTimersByTime(5000);
		});

		expect(fetchToken).toHaveBeenCalledTimes(2);
		expect(getAlerts(store)).toHaveLength(1);

		await act(async () => {
			jest.advanceTimersByTime(5000);
		});

		await findByDisplayValue('Test Token');

		expect(fetchToken).toHaveBeenCalledTimes(3);
		expect(getAlerts(store)).toHaveLength(1);
	});

	it('should ask a non admin to contact an admin instead of showing the token', () => {
		mockUseCurrentUser.mockReturnValue({isAdmin: () => false});

		const {getByText, queryByText} = render(
			<WrappedComponent dataSource={disconnectedDataSource} />
		);

		expect(
			getByText(/contact a workspace administrator/i)
		).toBeInTheDocument();
		expect(
			getByText(/data is no longer being synced from liferay dxp\.$/i)
		).toBeInTheDocument();
		expect(queryByText(/you can reconnect to resume syncing/i)).toBeNull();
		expect(fetchToken).not.toHaveBeenCalled();
		expect(queryByText(/analytics cloud token/i)).toBeNull();
	});
});
