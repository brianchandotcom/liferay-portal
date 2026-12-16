import {DataSource} from 'shared/util/records';
import {DataSourceTypes} from 'shared/util/constants';
import {getDataSourceStatusDisplay} from './getDataSourceStatusDisplay';

const countTrue = (flags: boolean[]): number => flags.filter(Boolean).length;

const isEnabled = (dataSource: DataSource, path: string[]): boolean =>
	Boolean(dataSource.provider?.getIn(path, false));

function countConfiguredEntities(
	dataSource: DataSource,
	type: DataSourceTypes
): number {
	switch (type) {
		case DataSourceTypes.Demandbase:
		case DataSourceTypes.Hubspot:
		case DataSourceTypes.MarketoEventStream:
			return 1;

		case DataSourceTypes.Liferay:
			return countTrue([
				Boolean(dataSource.sitesSelected),
				Boolean(dataSource.contactsSelected),
			]);

		case DataSourceTypes.MarketoCampaign:
			return countTrue([
				isEnabled(dataSource, [
					'contactsConfiguration',
					'enableAllLeads',
				]),
			]);

		case DataSourceTypes.Salesforce: {
			const accounts = isEnabled(dataSource, [
				'accountsConfiguration',
				'enableAllAccounts',
			]);

			const individuals =
				isEnabled(dataSource, [
					'contactsConfiguration',
					'enableAllContacts',
				]) ||
				isEnabled(dataSource, [
					'contactsConfiguration',
					'enableAllLeads',
				]);

			const campaigns = true;

			return countTrue([accounts, individuals, campaigns]);
		}
		default:
			return 0;
	}
}

export function getConfiguredEntities(dataSource: DataSource): number | null {
	const type = dataSource.providerType as DataSourceTypes;

	if (
		!Object.values(DataSourceTypes).includes(type) ||
		type === DataSourceTypes.Csv
	) {
		return null;
	}

	if (!getDataSourceStatusDisplay(dataSource).active) {
		return 0;
	}

	return countConfiguredEntities(dataSource, type);
}
