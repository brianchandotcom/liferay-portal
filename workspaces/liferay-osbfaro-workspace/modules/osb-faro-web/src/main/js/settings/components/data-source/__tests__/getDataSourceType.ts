import {DataSourceTypes} from 'shared/util/constants';
import {
	DataSourceIntegrationType,
	getDataSourceType,
	getDataSourceTypeLabel,
} from '../getDataSourceType';

describe('getDataSourceType', () => {
	it.each([
		[DataSourceTypes.Csv, DataSourceIntegrationType.Csv],
		[DataSourceTypes.Demandbase, DataSourceIntegrationType.Webhook],
		[DataSourceTypes.Hubspot, DataSourceIntegrationType.Webhook],
		[DataSourceTypes.Liferay, DataSourceIntegrationType.Native],
		[
			DataSourceTypes.MarketoCampaign,
			DataSourceIntegrationType.AppConnector,
		],
		[DataSourceTypes.MarketoEventStream, DataSourceIntegrationType.Webhook],
		[DataSourceTypes.Salesforce, DataSourceIntegrationType.AppConnector],
	])('maps %s to %s', (providerType, integrationType) => {
		expect(getDataSourceType(providerType)).toBe(integrationType);
	});

	it.each([[undefined], [''], ['NEW_TYPE']])(
		'returns null for %p',
		(providerType) => {
			expect(getDataSourceType(providerType)).toBeNull();
		}
	);
});

describe('getDataSourceTypeLabel', () => {
	it.each([
		[DataSourceTypes.Csv, 'CSV'],
		[DataSourceTypes.Demandbase, 'Webhook'],
		[DataSourceTypes.Hubspot, 'Webhook'],
		[DataSourceTypes.Liferay, 'Native'],
		[DataSourceTypes.MarketoCampaign, 'App Connector'],
		[DataSourceTypes.MarketoEventStream, 'Webhook'],
		[DataSourceTypes.Salesforce, 'App Connector'],
	])('renders the label of %s', (providerType, label) => {
		expect(getDataSourceTypeLabel(providerType)).toBe(label);
	});

	it('renders an empty string when there is no type', () => {
		expect(getDataSourceTypeLabel(undefined)).toBe('');
		expect(getDataSourceTypeLabel('NEW_TYPE')).toBe('');
	});
});
