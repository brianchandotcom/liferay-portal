import {DataSourceTypes} from 'shared/util/constants';

export enum DataSourceIntegrationType {
	AppConnector = 'APP_CONNECTOR',
	Csv = 'CSV',
	Native = 'NATIVE',
	Webhook = 'WEBHOOK',
}

const INTEGRATION_TYPES: Record<DataSourceTypes, DataSourceIntegrationType> = {
	[DataSourceTypes.Csv]: DataSourceIntegrationType.Csv,
	[DataSourceTypes.Demandbase]: DataSourceIntegrationType.Webhook,
	[DataSourceTypes.Hubspot]: DataSourceIntegrationType.Webhook,
	[DataSourceTypes.Liferay]: DataSourceIntegrationType.Native,
	[DataSourceTypes.MarketoCampaign]: DataSourceIntegrationType.AppConnector,
	[DataSourceTypes.MarketoEventStream]: DataSourceIntegrationType.Webhook,
	[DataSourceTypes.Salesforce]: DataSourceIntegrationType.AppConnector,
};

export function getDataSourceType(
	providerType?: string
): DataSourceIntegrationType | null {
	if (!providerType) {
		return null;
	}

	return INTEGRATION_TYPES[providerType as DataSourceTypes] ?? null;
}

export function getDataSourceTypeLabel(providerType?: string): string {
	switch (getDataSourceType(providerType)) {
		case DataSourceIntegrationType.AppConnector:
			return Liferay.Language.get('app-connector');

		case DataSourceIntegrationType.Csv:
			return Liferay.Language.get('csv');

		case DataSourceIntegrationType.Native:
			return Liferay.Language.get('native');

		case DataSourceIntegrationType.Webhook:
			return Liferay.Language.get('webhook');

		default:
			return '';
	}
}
