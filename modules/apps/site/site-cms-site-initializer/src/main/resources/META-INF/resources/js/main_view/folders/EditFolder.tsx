/**
 * SPDX-FileCopyrightText: (c) 2025 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import ClayButton, {ClayButtonWithIcon} from '@clayui/button';
import ClayForm from '@clayui/form';
import ClayToolbar from '@clayui/toolbar';
import {useFormik} from 'formik';
import {FieldBase, InputLocalized, openToast} from 'frontend-js-components-web';
import {navigate, sub, uuidv4} from 'frontend-js-web';
import React, {useEffect, useState} from 'react';

import {SpaceInput} from '../../common/components/SpaceSelector';
import {FieldText} from '../../common/components/forms';
import FolderService, {TFolder} from '../../common/services/FolderService';
import SpaceService from '../../common/services/SpaceService';
import {Space} from '../../common/types/Space';
import {getFormattedLabel} from '../../common/utils/getFormattedText';

export type FolderData = Pick<
	TFolder,
	'description' | 'label_i18n' | 'title'
> & {
	space: Pick<Space, 'name' | 'settings'>;
};

export type FolderName = Liferay.Language.LocalizedValue<string>;

interface EditFolderGeneralFormProps {
	description: string;
	name: FolderName;
	nameErrorMessage?: string;
	onDescriptionChange: (description: string) => void;
	onNameChange: (name: FolderName) => void;
	space: FolderData['space'];
}

interface EditFolderProps {
	backURL: string;
	folderId: string;
}

export function EditFolderGeneralForm({
	description,
	name,
	nameErrorMessage,
	onDescriptionChange,
	onNameChange,
	space,
}: EditFolderGeneralFormProps) {
	const folderSpaceInputId = `${uuidv4()}folderSpace`;

	return (
		<>
			<h3 className="font-weight-semi-bold mb-4 text-6">
				{Liferay.Language.get('basic-info')}
			</h3>

			<InputLocalized
				error={nameErrorMessage}
				id="folderName"
				label={Liferay.Language.get('name')}
				name="folderName"
				onChange={onNameChange}
				required
				translations={name}
			/>

			<FieldBase
				id={folderSpaceInputId}
				label={Liferay.Language.get('space')}
				required
			>
				<SpaceInput
					aria-readonly
					id={folderSpaceInputId}
					readOnly
					spaceLogoColor={space.settings?.logoColor}
					spaceName={space.name}
					value={space.name}
				/>
			</FieldBase>

			<FieldText
				component="textarea"
				label={Liferay.Language.get('description')}
				name="folderDescription"
				onChange={(event) => onDescriptionChange(event.target.value)}
				value={description}
			/>
		</>
	);
}

export function useFolderData(folderId: string) {
	const [folderData, setFolderData] = useState<FolderData>({
		description: '',
		label_i18n: {},
		space: {
			name: 'Default',
			settings: {
				logoColor: 'outline-0',
			},
		},
		title: '',
	});
	const [isLoading, setIsLoading] = useState<boolean>(true);

	useEffect(() => {
		const fetchFolderData = async () => {
			setIsLoading(true);
			try {
				const response = await FolderService.getFolder(folderId);
				const space = await SpaceService.getSpace(
					response.scope?.externalReferenceCode!
				);

				setFolderData({...response, space});
			}
			catch (error: any) {
				throw new Error(
					error.message || Liferay.Language.get('an-error-occurred')
				);
			}
			finally {
				setIsLoading(false);
			}
		};

		fetchFolderData();
	}, [folderId]);

	return {folderData, isLoading};
}

const EditFolder: React.FC<EditFolderProps> = ({backURL, folderId}) => {
	const {folderData, isLoading} = useFolderData(folderId);

	const {
		errors,
		handleSubmit,
		isSubmitting,
		setFieldValue,
		setValues,
		values,
	} = useFormik({
		initialValues: getFormValues(folderData),
		onSubmit: async (formValues) => {
			const folderNameValues = getFolderNameValues(
				formValues.folderName,
				formValues.folderSpace
			);

			const {error} = await FolderService.updateFolder({
				description: formValues.folderDescription,
				id: parseInt(folderId, 10),
				...folderNameValues,
			});

			if (!error) {
				navigate(backURL);

				openToast({
					message: sub(
						Liferay.Language.get('x-was-updated-successfully'),
						getFormattedLabel(folderNameValues.title)
					),
					type: 'success',
				});
			}
			else {
				openToast({
					message: error,
					type: 'danger',
				});
			}
		},
		validate: (values) => {
			const folderNameError = validateFolderName(values.folderName);

			return folderNameError ? {folderName: folderNameError} : {};
		},
	});

	useEffect(() => {
		if (folderData) {
			setValues(getFormValues(folderData));
		}
	}, [folderData, setValues]);

	return (
		<div className="edit-folder">
			<ClayToolbar className="container-fluid" light>
				<ClayToolbar.Nav>
					<ClayToolbar.Item>
						<ClayButtonWithIcon
							aria-label={Liferay.Language.get('back')}
							borderless
							displayType="secondary"
							monospaced
							onClick={() => navigate(backURL)}
							size="sm"
							symbol="angle-left"
							title={Liferay.Language.get('back')}
						/>
					</ClayToolbar.Item>

					<ClayToolbar.Item className="text-left" expand>
						<h2 className="font-weight-semi-bold m-0 text-5">
							{isLoading ? (
								<span className="loading-animation"></span>
							) : (
								folderData?.title
							)}
						</h2>
					</ClayToolbar.Item>

					<ClayToolbar.Item>
						<ClayButton
							borderless
							displayType="secondary"
							onClick={() => navigate(backURL)}
							size="sm"
						>
							{Liferay.Language.get('cancel')}
						</ClayButton>
					</ClayToolbar.Item>

					<ClayToolbar.Item>
						<ClayButton
							disabled={isSubmitting}
							displayType="primary"
							form="formEditFolder"
							size="sm"
							type="submit"
						>
							{isSubmitting && (
								<span className="inline-item inline-item-before">
									<span
										aria-hidden="true"
										className="loading-animation"
									></span>
								</span>
							)}

							{Liferay.Language.get('save')}
						</ClayButton>
					</ClayToolbar.Item>
				</ClayToolbar.Nav>
			</ClayToolbar>

			<div className="container-fluid container-fluid-max-md mt-4">
				<ClayForm id="formEditFolder" onSubmit={handleSubmit}>
					<EditFolderGeneralForm
						description={values.folderDescription}
						name={values.folderName}
						nameErrorMessage={
							typeof errors.folderName === 'string'
								? errors.folderName
								: undefined
						}
						onDescriptionChange={(description) =>
							setFieldValue('folderDescription', description)
						}
						onNameChange={(name) =>
							setFieldValue('folderName', name)
						}
						space={values.folderSpace}
					/>
				</ClayForm>
			</div>
		</div>
	);
};

export function getFolderName({label_i18n, title}: FolderData): FolderName {
	return {
		[Liferay.ThemeDisplay.getDefaultLanguageId()]: title,
		...label_i18n,
	} as FolderName;
}

export function getFolderNameValues(
	name: FolderName,
	space: FolderData['space']
): Pick<TFolder, 'label' | 'label_i18n' | 'title'> {
	return {
		label: name[Liferay.ThemeDisplay.getLanguageId()] ?? '',
		label_i18n: name,
		title: getFolderTitle(name, space),
	};
}

export function getFolderTitle(name: FolderName, space: FolderData['space']) {
	return (
		name[getDefaultLanguageId(space)] ||
		name[Liferay.ThemeDisplay.getDefaultLanguageId()]!
	);
}

export function validateFolderName(name: FolderName) {
	if (!name[Liferay.ThemeDisplay.getDefaultLanguageId()]?.trim()) {
		return Liferay.Language.get('this-field-is-required');
	}
}

function getDefaultLanguageId(space: FolderData['space']) {
	if (
		space.settings?.useCustomLanguages &&
		space.settings.defaultLanguageId
	) {
		return space.settings.defaultLanguageId as Liferay.Language.Locale;
	}

	return Liferay.ThemeDisplay.getDefaultLanguageId();
}

function getFormValues(folderData: FolderData) {
	return {
		folderDescription: folderData.description,
		folderName: getFolderName(folderData),
		folderSpace: folderData.space,
	};
}

export default EditFolder;
