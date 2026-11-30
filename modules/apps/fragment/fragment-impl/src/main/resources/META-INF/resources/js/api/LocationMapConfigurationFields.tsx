/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {ClayButtonWithIcon} from '@clayui/button';
import {ClayDropDownWithItems} from '@clayui/drop-down';
import ClayForm, {ClayInput, ClaySelectWithOption} from '@clayui/form';
import {useId} from 'frontend-js-components-web';
import {fetch, sub} from 'frontend-js-web';
import React, {useEffect, useState} from 'react';

import {
	LocationItem,
	LocationObjectDefinition,
	getTitle,
	openLocationItemSelectorModal,
} from './openLocationItemSelectorModal';

import type {ConfigurationCustomComponentProps} from '@liferay/layout-js-components-web';

const EDITOR_PORTLET_ID =
	'com_liferay_layout_content_page_editor_web_internal_portlet_ContentPageEditorPortlet';

const OBJECT_DEFINITIONS_RESOURCE_COMMAND =
	'/location_map_fragment/get_object_definitions';

const SOURCE_TYPES = {
	content: 'content',
	structure: 'structure',
};

type Values = {
	fieldName?: string;
	item?: Partial<LocationItem>;
};

function getResourceURL(resourceCommand: string) {
	const url = new URL(window.location.href);

	const params = new URLSearchParams();

	url.searchParams.forEach((paramValue, paramKey) => {
		if (!paramKey.startsWith('p_p_') && !paramKey.startsWith('_')) {
			params.append(paramKey, paramValue);
		}
	});

	params.set('p_p_id', EDITOR_PORTLET_ID);
	params.set('p_p_lifecycle', '2');
	params.set('p_p_resource_id', resourceCommand);
	params.set('p_p_state', 'normal');

	if (Liferay.authToken) {
		params.set('p_auth', Liferay.authToken);
	}

	url.search = params.toString();

	return url.toString();
}

export function LocationMapConfigurationFields({
	onValueSelect,
	values,
}: ConfigurationCustomComponentProps<Values>) {
	const fieldId = useId();
	const itemId = useId();
	const sourceId = useId();

	const [displayPageObjectDefinition, setDisplayPageObjectDefinition] =
		useState<LocationObjectDefinition | null>(null);
	const [objectDefinitions, setObjectDefinitions] = useState<
		LocationObjectDefinition[]
	>([]);
	const [sourceType, setSourceType] = useState(
		values.item?.className ? SOURCE_TYPES.content : SOURCE_TYPES.structure
	);

	useEffect(() => {
		const fetchObjectDefinitions = async () => {
			const response = await fetch(
				getResourceURL(OBJECT_DEFINITIONS_RESOURCE_COMMAND)
			);

			if (!response.ok) {
				return;
			}

			const responseJSON = (await response.json()) as {
				displayPageObjectDefinition: LocationObjectDefinition | null;
				objectDefinitions: LocationObjectDefinition[];
			};

			setDisplayPageObjectDefinition(
				responseJSON.displayPageObjectDefinition
			);
			setObjectDefinitions(responseJSON.objectDefinitions);
		};

		fetchObjectDefinitions();
	}, []);

	const item = values.item;

	const objectDefinition = objectDefinitions.find(
		(objectDefinition) => objectDefinition.className === item?.className
	);

	const [entryTitle, setEntryTitle] = useState('');

	useEffect(() => {
		if (item?.title || !item?.classPK || !objectDefinition) {
			return;
		}

		const fetchEntryTitle = async () => {
			const response = await fetch(
				`${objectDefinition.restContextPath}/${item.classPK}`
			);

			if (!response.ok) {
				return;
			}

			setEntryTitle(
				getTitle(
					await response.json(),
					objectDefinition.titleObjectFieldName
				)
			);
		};

		fetchEntryTitle();
	}, [item?.classPK, item?.title, objectDefinition]);

	const itemTitle = item?.title || (item?.classPK ? entryTitle : '');

	const itemLabel = Liferay.Language.get('item');

	const selectLabel = sub(
		item?.className
			? Liferay.Language.get('change-x')
			: Liferay.Language.get('select-x'),
		itemLabel
	);

	const structureSource =
		displayPageObjectDefinition && sourceType === SOURCE_TYPES.structure;

	const objectFields =
		(structureSource
			? displayPageObjectDefinition.objectFields
			: objectDefinition?.objectFields) ?? [];

	const fieldName = objectFields.some(
		(objectField) => objectField.name === values.fieldName
	)
		? values.fieldName
		: objectFields[0]?.name;

	return (
		<div className="w-100">
			{displayPageObjectDefinition && (
				<ClayForm.Group small>
					<label htmlFor={sourceId}>
						{Liferay.Language.get('source')}
					</label>

					<ClaySelectWithOption
						className="pr-4 text-truncate"
						id={sourceId}
						onChange={(event) => {
							setSourceType(event.target.value);

							if (item?.className) {
								onValueSelect('item', {});
							}
						}}
						options={[
							{
								label: sub(
									Liferay.Language.get('x-default'),
									displayPageObjectDefinition.label
								),
								value: SOURCE_TYPES.structure,
							},
							{
								label: Liferay.Language.get('specific-content'),
								value: SOURCE_TYPES.content,
							},
						]}
						sizing="sm"
						value={sourceType}
					/>
				</ClayForm.Group>
			)}

			{!structureSource && (
				<ClayForm.Group small>
					<label htmlFor={itemId}>{itemLabel}</label>

					<ClayInput.Group small>
						<ClayInput.GroupItem>
							<ClayInput
								id={itemId}
								placeholder={sub(
									Liferay.Language.get('no-x-selected'),
									itemLabel
								)}
								readOnly
								sizing="sm"
								value={itemTitle}
							/>
						</ClayInput.GroupItem>

						<ClayInput.GroupItem shrink>
							<ClayButtonWithIcon
								aria-label={selectLabel}
								disabled={!objectDefinitions.length}
								displayType="secondary"
								onClick={() =>
									openLocationItemSelectorModal({
										className: item?.className,
										objectDefinitions,
										onSelect: (newItem) =>
											onValueSelect('item', newItem),
									})
								}
								size="sm"
								symbol={item?.className ? 'change' : 'plus'}
								title={selectLabel}
							/>
						</ClayInput.GroupItem>

						{item?.className && (
							<ClayInput.GroupItem shrink>
								<ClayDropDownWithItems
									items={[
										{
											label: sub(
												Liferay.Language.get(
													'remove-x'
												),
												itemLabel
											),
											onClick: () =>
												onValueSelect('item', {}),
											symbolLeft: 'trash',
										},
									]}
									menuElementAttrs={{
										containerProps: {className: 'cadmin'},
									}}
									trigger={
										<ClayButtonWithIcon
											aria-label={sub(
												Liferay.Language.get(
													'view-x-options'
												),
												itemLabel
											)}
											displayType="secondary"
											size="sm"
											symbol="ellipsis-v"
											title={sub(
												Liferay.Language.get(
													'view-x-options'
												),
												itemLabel
											)}
										/>
									}
								/>
							</ClayInput.GroupItem>
						)}
					</ClayInput.Group>
				</ClayForm.Group>
			)}

			<ClayForm.Group small>
				<label htmlFor={fieldId}>{Liferay.Language.get('field')}</label>

				<ClaySelectWithOption
					disabled={!objectFields.length}
					id={fieldId}
					onChange={(event) =>
						onValueSelect('fieldName', event.target.value)
					}
					options={objectFields.map((objectField) => ({
						label: objectField.label,
						value: objectField.name,
					}))}
					sizing="sm"
					value={fieldName ?? ''}
				/>
			</ClayForm.Group>
		</div>
	);
}
