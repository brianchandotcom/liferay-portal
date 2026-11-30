/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {useModal} from '@clayui/modal';
import {ClayVerticalNav} from '@clayui/nav';
import {EConfigInURLBehavior} from '@liferay/frontend-data-set-web';
import {ItemSelectorModal} from '@liferay/frontend-js-item-selector-web';
import {render} from '@liferay/frontend-js-react-web';
import {useId} from 'frontend-js-components-web';
import {dateUtils, sub} from 'frontend-js-web';
import React, {useEffect, useMemo, useRef, useState} from 'react';

export type LocationItem = {
	className: string;
	classPK: string;
	externalReferenceCode: string;
	title: string;
};

export type LocationObjectDefinition = {
	className: string;
	label: string;
	objectFields: {
		label: string;
		name: string;
	}[];
	restContextPath: string;
	scope: string;
	titleObjectFieldName: string;
};

type Entry = Record<string, any>;

type Props = {
	className?: string;
	objectDefinitions: LocationObjectDefinition[];
	onSelect: (item: LocationItem) => void;
};

function getAPIURL(objectDefinition: LocationObjectDefinition) {
	if (objectDefinition.scope === 'company') {
		return objectDefinition.restContextPath;
	}

	return `${objectDefinition.restContextPath}/scopes/${Liferay.ThemeDisplay.getScopeGroupId()}`;
}

export function getTitle(entry: Entry, titleObjectFieldName: string) {
	return String(entry[titleObjectFieldName] ?? entry.id);
}

function LocationItemSelectorModal({
	className,
	objectDefinitions,
	onSelect,
}: Props) {
	const {observer, onOpenChange, open} = useModal();

	const id = useId();

	const [objectDefinition, setObjectDefinition] = useState(
		() =>
			objectDefinitions.find(
				(objectDefinition) => objectDefinition.className === className
			) ?? objectDefinitions[0]
	);

	const titleFieldNameRef = useRef(objectDefinition.titleObjectFieldName);

	useEffect(() => {
		titleFieldNameRef.current = objectDefinition.titleObjectFieldName;
	}, [objectDefinition]);

	useEffect(() => {
		onOpenChange(true);
	}, [onOpenChange]);

	const fdsProps = useMemo(
		() => ({
			configInURLBehavior: EConfigInURLBehavior.OFF,
			id,
			views: [
				{
					contentRenderer: 'list',
					name: 'list',
					schema: {
						description: 'description',
						sticker: 'sticker',
						symbol: 'symbol',
						title: 'title',
					},
					setItemComponentProps: ({
						item,
						props,
					}: {
						item: Entry;
						props: Record<string, any>;
					}) => ({
						...props,
						item: {
							...item,
							description: sub(
								Liferay.Language.get('x-modified-x'),
								item.creator?.name ?? '',
								dateUtils.fromNow(new Date(item.dateModified))
							),
							sticker: {
								displayType: 'secondary',
								shape: 'user-icon',
							},
							symbol: 'user',
							title: getTitle(item, titleFieldNameRef.current),
						},
					}),
				},
			],
		}),
		[id]
	);

	if (!open) {
		return null;
	}

	return (
		<ItemSelectorModal<Entry>
			apiURL={getAPIURL(objectDefinition)}
			fdsProps={fdsProps}
			itemTypeLabel={Liferay.Language.get('item')}
			items={[]}
			locator={{
				id: 'id',
				label: objectDefinition.titleObjectFieldName,
				value: 'id',
			}}
			observer={observer}
			onItemsChange={(entries) => {
				const [entry] = entries;

				if (!entry) {
					return;
				}

				const pathname = entry.actions?.get?.href
					? new URL(entry.actions.get.href).pathname
					: '';

				const entryObjectDefinition =
					objectDefinitions.find((objectDefinition) =>
						pathname.startsWith(
							`${objectDefinition.restContextPath}/`
						)
					) ?? objectDefinition;

				onSelect({
					className: entryObjectDefinition.className,
					classPK: String(entry.id),
					externalReferenceCode: entry.externalReferenceCode,
					title: getTitle(
						entry,
						entryObjectDefinition.titleObjectFieldName
					),
				});
			}}
			onOpenChange={onOpenChange}
			open={open}
			sidebar={
				<ClayVerticalNav
					aria-label={Liferay.Language.get('objects')}
					displayType="primary"
					items={objectDefinitions.map((item) => ({
						active: item.className === objectDefinition.className,
						label: item.label,
						onClick: () => setObjectDefinition(item),
						textValue: item.label,
					}))}
					stacked
				/>
			}
		/>
	);
}

export function openLocationItemSelectorModal(props: Props) {
	return render(
		LocationItemSelectorModal,
		props,
		document.createElement('div')
	);
}
