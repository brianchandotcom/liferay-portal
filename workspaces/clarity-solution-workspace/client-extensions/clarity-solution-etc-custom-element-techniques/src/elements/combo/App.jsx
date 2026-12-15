import {useState} from 'react';

import {MappingContext} from './MappingContext.jsx';
import MappingSlots from './MappingSlots.jsx';
import SlotParserComponent from './SlotParserComponent.jsx';

const toBoolean = (value) => {
	if (typeof value === 'boolean') {
		return value;
	}

	if (typeof value === 'string') {
		return value.toLowerCase() === 'true';
	}

	return false;
};

const App = ({id, isEditMode}) => {
	const [description, setDescription] = useState('');
	const [name, setName] = useState('');

	const editMode = toBoolean(isEditMode);

	return (
		<div key={id}>
			<MappingContext.Provider
				value={{description, name, setDescription, setName}}
			>
				<SlotParserComponent isEditMode={editMode} />

				{!editMode && <MappingSlots />}
			</MappingContext.Provider>
		</div>
	);
};

export default App;
