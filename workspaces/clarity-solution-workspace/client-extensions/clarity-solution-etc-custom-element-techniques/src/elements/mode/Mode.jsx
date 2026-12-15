const ModeDisplay = ({isEditMode = false}) => (
	<div>
		{isEditMode === true || isEditMode === 'true'
			? 'Mode: Edit'
			: 'Mode: View'}
	</div>
);

export default ModeDisplay;
