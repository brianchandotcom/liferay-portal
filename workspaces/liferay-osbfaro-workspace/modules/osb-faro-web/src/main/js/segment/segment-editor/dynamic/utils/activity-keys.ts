import {EventNames} from 'shared/util/constants';

/**
 * eventId for each (applicationId, action), mirroring analytics-client-js
 * Analytics.EventId. Action keys are the WEB_BEHAVIORS names (EventNames).
 */
const EVENT_ID_MAP: {
	[applicationId: string]: {[action: string]: string};
} = {
	Blog: {
		click: 'blogClicked',
		comment: 'commentPosted',
		download: 'blogDownloaded',
		impression: 'blogImpressionMade',
		submit: 'blogSubmitted',
		view: 'blogViewed',
	},
	Document: {
		click: 'documentClicked',
		comment: 'commentPosted',
		download: 'documentDownloaded',
		impression: 'documentImpressionMade',
		submit: 'documentSubmitted',
		view: 'documentPreviewed',
	},
	Form: {
		click: 'formClicked',
		comment: 'commentPosted',
		download: 'formDownloaded',
		impression: 'formImpressionMade',
		submit: 'formSubmitted',
		view: 'formViewed',
	},
	ObjectEntry: {
		click: 'objectEntryClicked',
		comment: 'commentPosted',
		download: 'objectEntryDownloaded',
		impression: 'objectEntryImpressionMade',
		submit: 'objectEntrySubmitted',
		view: 'objectEntryViewed',
	},
	WebContent: {
		click: 'webContentClicked',
		comment: 'commentPosted',
		download: 'webContentDownloaded',
		impression: 'webContentImpressionMade',
		submit: 'webContentSubmitted',
		view: 'webContentViewed',
	},
};

/**
 * The analytics eventId for a given (applicationId, action). Pages are always
 * tracked as pageViewed.
 */
export const getEventId = (
	applicationId: string,
	action: string | undefined
): string =>
	(action && EVENT_ID_MAP[applicationId]?.[action]) ||
	(applicationId === 'Page' ? 'pageViewed' : '');

/**
 * Inverse of EVENT_ID_MAP (plus pageViewed): maps a stored, application-specific
 * eventId back to its generic WEB_BEHAVIORS action. Every "viewed" variant
 * collapses to `view`, "downloaded" to `download`, and so on.
 */
const EVENT_ID_TO_ACTION: {[eventId: string]: string} = {
	pageViewed: EventNames.View,
	...Object.values(EVENT_ID_MAP).reduce(
		(acc, actionMap) => {
			Object.entries(actionMap).forEach(([action, eventId]) => {
				acc[eventId] = action;
			});

			return acc;
		},
		{} as {[eventId: string]: string}
	),
};

/**
 * Resolves a stored activityKey eventId back to the generic action used as the
 * WEB_BEHAVIORS name. Falls back to the eventId itself so legacy activityKeys
 * whose eventId already equals the action still resolve.
 */
export const getActionFromEventId = (
	eventId: string | undefined
): string | undefined =>
	eventId ? EVENT_ID_TO_ACTION[eventId] ?? eventId : eventId;

export type AssetSummaryType = {id: string; name: string};

// The canonical asset-summary type slug and localized label for each known DXP
// applicationId. Labels use literal Liferay.Language.get keys because it is a
// build-time macro — it cannot take a variable key.

export const DXP_ASSET_TYPES: {
	[applicationId: string]: AssetSummaryType & {label: string};
} = {
	Blog: {id: 'blogs', label: Liferay.Language.get('blogs'), name: 'blogs'},
	Document: {
		id: 'document',
		label: Liferay.Language.get('documents-and-media'),
		name: 'document',
	},
	Form: {id: 'forms', label: Liferay.Language.get('forms'), name: 'forms'},
	WebContent: {
		id: 'webContent',
		label: Liferay.Language.get('web-content'),
		name: 'webContent',
	},
};

/**
 * The localized label of a DXP applicationId, such as "Blogs".
 */
export const getApplicationIdLabel = (
	applicationId: string
): string | undefined => DXP_ASSET_TYPES[applicationId]?.label;
