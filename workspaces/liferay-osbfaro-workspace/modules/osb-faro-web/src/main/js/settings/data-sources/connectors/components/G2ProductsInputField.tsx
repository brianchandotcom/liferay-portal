import ClayMultiSelect from '@clayui/multi-select';
import ConnectorInputField from './ConnectorInputField';
import React, {useState} from 'react';
import {ConnectorInput} from '../utils/types';
import {IConnectorFormValues} from '../utils/connectorForm';
import {Item} from '@clayui/multi-select/lib/types';
import {NetworkStatus} from '@clayui/data-provider';
import {useFormikContext} from 'formik';
import {useG2Products} from '../hooks/useG2Products';
import {usePageConfig} from 'shared/context/pageConfig';

interface IG2ProductsInputFieldProps {
	authSchemeKey: string;
	dataSourceId?: string;
	disabled: boolean;
	input: ConnectorInput;
}

export const G2ProductsInputField: React.FC<IG2ProductsInputFieldProps> = ({
	authSchemeKey,
	dataSourceId,
	disabled,
	input,
}) => {
	const {groupId} = usePageConfig();
	const {setFieldValue, values} = useFormikContext<IConnectorFormValues>();
	const [searchValue, setSearchValue] = useState('');

	const {g2Products, hasG2ProductsError, isLoadingG2Products} = useG2Products(
		{
			apiToken: values.inputs[authSchemeKey]?.APIToken ?? '',
			dataSourceId,
			groupId,
		}
	);

	if (
		!isLoadingG2Products &&
		(hasG2ProductsError || (g2Products && !g2Products.length))
	) {
		return (
			<ConnectorInputField
				authSchemeKey={authSchemeKey}
				disabled={disabled}
				input={{
					...input,
					helpText: Liferay.Language.get(
						'g2-does-not-list-the-products-of-this-api-token.-enter-the-product-ids-separated-by-commas'
					),
				}}
			/>
		);
	}

	const productIds = (values.inputs[authSchemeKey]?.[input.key] ?? '').split(
		','
	);

	const productItems = (g2Products ?? []).map(({id, name}) => ({
		label: name,
		value: id,
	}));

	return (
		<div className="form-group">
			<label id="g2ProductsLabel">{input.label}</label>

			<ClayMultiSelect
				allowsCustomLabel={false}
				aria-labelledby="g2ProductsLabel"
				clearAllTitle={Liferay.Language.get('clear-all')}
				closeButtonAriaLabel={Liferay.Language.get('remove-x')}
				disabled={disabled || isLoadingG2Products || !g2Products}
				items={productItems.filter(({value}) =>
					productIds.includes(value)
				)}
				loadingState={
					isLoadingG2Products
						? NetworkStatus.Loading
						: NetworkStatus.Unused
				}
				onChange={setSearchValue}
				onItemsChange={(items: Item[]) =>
					setFieldValue(
						`inputs.${authSchemeKey}.${input.key}`,
						items.map(({value}) => String(value)).join(',')
					)
				}
				placeholder={Liferay.Language.get('select-products')}
				sourceItems={productItems.filter(({label}) =>
					label.toLowerCase().includes(searchValue.toLowerCase())
				)}
				value={searchValue}
			/>
		</div>
	);
};

export default G2ProductsInputField;
