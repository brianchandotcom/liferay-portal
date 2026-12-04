import {Criterion} from './types';
import {CustomValue, Property} from 'shared/util/records';
import {EntityType, ReferencedEntities} from '../context/referencedObjects';
import {OCCURENCE_OPTIONS, PropertyTypes} from './constants';
import {
	getActivityKeysFromValue,
	getApplicationIdFromValue,
	getDateFilterLabels,
	getFilterCriterionIMap,
	getFilterCriterionIMapByPropertyName,
	getFilterCriterionIMapByPropertyNamePrefix,
	getFilterValueByPropertyName,
} from './custom-inputs';
import {getApplicationIdLabel} from './activity-keys';
import {getAttributeConditionLabels} from '../inputs/components/attribute-conjunction-input/utils';
import {
	getOperatorLabel,
	maybeFormatToKnownType,
	maybeFormatValue,
} from 'segment/components/criteria-card/utils';
import {
	getReferencedEntityName,
	isHiddenEvent,
	isOfKnownType,
	parseActivityKey,
} from './utils';
import {getSegmentCategoryLabel} from 'segment/utils/labels';
import {Map} from 'immutable';
import {SegmentCategories, SegmentTypes} from 'shared/util/constants';

/**
 * Types whose value is not a plain readable value (an entity id, or a nested
 * group of criteria), so the label stops at the operator.
 */
const TYPES_WITHOUT_VALUE_LABEL: string[] = [
	PropertyTypes.AccountSelectText,
	PropertyTypes.OrganizationSelectText,
	PropertyTypes.SelectText,
];

type Part = number | string | undefined;

interface ICriterionLabelOptions {
	referencedEntities?: ReferencedEntities;
	segmentCategory?: SegmentCategories;
	segmentType?: SegmentTypes;
}

const isPrimitive = (value: unknown): value is number | string =>
	typeof value === 'string' || typeof value === 'number';

const joinParts = (parts: Part[]): string =>
	parts.filter((part) => part !== undefined && part !== '').join(' ');

/**
 * The "on Asset Type Blogs 'Title'" part of a behavior, read the way its
 * page/asset selector shows it.
 */
function getBehaviorTargetParts(
	valueIMap: CustomValue,
	referencedEntities?: ReferencedEntities
): Part[] {
	const applicationId: unknown = getApplicationIdFromValue(valueIMap);

	// A legacy criterion can store several applicationIds, which the type picker
	// cannot show either, so it reads like a behavior with no type chosen.

	if (!applicationId || typeof applicationId !== 'string') {
		return [];
	}

	const parts: Part[] = [Liferay.Language.get('on').toLowerCase()];

	if (applicationId === 'Page') {
		parts.push(Liferay.Language.get('page'));
	}
	else {
		parts.push(Liferay.Language.get('asset-type'));

		if (applicationId === 'ObjectEntry') {
			parts.push(
				getFilterValueByPropertyName(valueIMap, 'objectDefinitionName')
			);
		}
		else {
			parts.push(getApplicationIdLabel(applicationId) ?? applicationId);
		}
	}

	const names = getActivityKeysFromValue(valueIMap).map((activityKey) => {
		const {id} = parseActivityKey(activityKey);

		return (
			(referencedEntities &&
				getReferencedEntityName(
					id,
					referencedEntities,
					EntityType.Assets
				)) ??
			id
		);
	});

	if (names.length) {
		parts.push(names.join(', '));
	}

	return parts;
}

/**
 * The "at least 1 time(s) since Last 24 hours" part of an event or a behavior.
 */
function getOccurrenceParts(
	valueIMap: CustomValue,
	dateFilterIMap?: Map<string, any>
): Part[] {
	const occurrenceCount = valueIMap.get('value');

	if (!isPrimitive(occurrenceCount)) {
		return [];
	}

	const {label: occurrenceLabel} =
		OCCURENCE_OPTIONS.find(
			({value}) => value === valueIMap.get('operator')
		) ?? {};

	const {conjunctionLabel, valueLabel} = getDateFilterLabels(
		(dateFilterIMap ?? Map({propertyName: 'day'})).toJS()
	);

	return [
		occurrenceLabel,
		occurrenceCount,
		Liferay.Language.get('times'),
		conjunctionLabel,
		valueLabel,
	];
}

/**
 * The "where event attribute fileName contains "report"" part of an event or a
 * behavior.
 */
function getAttributeFilterParts(
	valueIMap: CustomValue,
	referencedEntities: ReferencedEntities = Map()
): Part[] {
	const attributeCriterionIMap = getFilterCriterionIMapByPropertyNamePrefix(
		valueIMap,
		'attribute/'
	);

	const labels =
		attributeCriterionIMap &&
		getAttributeConditionLabels(
			attributeCriterionIMap.toJS(),
			referencedEntities
		);

	if (!labels) {
		return [];
	}

	return [
		Liferay.Language.get('where-event-attribute').toLowerCase(),
		labels.displayName,
		labels.operatorLabel,
		labels.displayValue,
	];
}

/**
 * Builds the sentence of an event or a behavior, which keeps everything but
 * its operator inside a nested value, such as `Individual has triggered View
 * on Asset Type Blogs 'Title' at least 1 time(s) since Last 24 hours`. The
 * occurrence and date parts are read only in a batch segment, the only one
 * whose editor shows them.
 */
function getActivityLabelParts(
	criterion: Criterion,
	property: Property,
	{referencedEntities, segmentCategory, segmentType}: ICriterionLabelOptions
): Part[] {
	const {operatorName, value} = criterion;
	const {label, type} = property;

	const parts: Part[] = [
		getSegmentCategoryLabel(segmentCategory),
		getOperatorLabel(operatorName ?? '', type),
		segmentCategory === SegmentCategories.Account
			? Liferay.Language.get('at-least-one-individual-who-triggered')
			: Liferay.Language.get('triggered').toLowerCase(),
		label,
	];

	if (!(value instanceof CustomValue) && !Map.isMap(value)) {
		return parts;
	}

	const valueIMap = value as CustomValue;

	const isBehavior = type === PropertyTypes.Behavior;

	if (isBehavior) {
		parts.push(...getBehaviorTargetParts(valueIMap, referencedEntities));
	}

	if (segmentType === SegmentTypes.Batch) {
		parts.push(
			...getOccurrenceParts(
				valueIMap,
				isBehavior
					? getFilterCriterionIMapByPropertyName(valueIMap, 'day')
					: getFilterCriterionIMap(valueIMap, 2)
			)
		);
	}

	return [
		...parts,
		...getAttributeFilterParts(valueIMap, referencedEntities),
	];
}

/**
 * Builds the full condition of a criterion as a single plain sentence, such as
 * `Individual Country is "Brazil"`. This is the one accessible name of a rule,
 * shared by its row, the keyboard pickup, the drag preview and the keyboard
 * movement announcements, so two rows with the same attribute can be told
 * apart by their operator and value.
 */
export function getCriterionLabel(
	criterion: Criterion,
	property?: Property,
	options: ICriterionLabelOptions = {}
): string {
	if (!property) {
		return criterion.propertyName ?? '';
	}

	const {type} = property;

	if (type === PropertyTypes.Event && isHiddenEvent(property)) {
		return Liferay.Language.get('custom-event-no-longer-exists');
	}

	if (type === PropertyTypes.Behavior || type === PropertyTypes.Event) {
		return joinParts(getActivityLabelParts(criterion, property, options));
	}

	const {operatorName, value} = criterion;
	const {entityName, label} = property;

	const operatorKey = maybeFormatToKnownType(operatorName ?? '', value);

	const parts: Part[] = [
		entityName,
		label,
		getOperatorLabel(operatorKey, type),
	];

	if (
		!isOfKnownType(operatorKey) &&
		!TYPES_WITHOUT_VALUE_LABEL.includes(type) &&
		isPrimitive(value) &&
		value !== ''
	) {
		parts.push(maybeFormatValue(value, type));
	}

	return joinParts(parts);
}
