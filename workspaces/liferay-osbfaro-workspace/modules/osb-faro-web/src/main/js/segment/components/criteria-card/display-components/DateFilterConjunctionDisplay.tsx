import React from 'react';
import {Criterion} from 'segment/segment-editor/dynamic/utils/types';
import {getDateFilterLabels} from 'segment/segment-editor/dynamic/utils/custom-inputs';
import {SINCE} from 'segment/segment-editor/dynamic/utils/constants';

const DateFilterConjunctionDisplay: React.FC<{
	conjunctionCriterion: Criterion;
}> = ({conjunctionCriterion}) => {
	const {conjunction, conjunctionLabel, valueLabel} =
		getDateFilterLabels(conjunctionCriterion);

	return (
		<>
			<span>{conjunctionLabel}</span>

			{valueLabel && (
				<span>
					{conjunction === SINCE ? (
						<strong>{valueLabel}</strong>
					) : (
						valueLabel
					)}
				</span>
			)}
		</>
	);
};

export default DateFilterConjunctionDisplay;
