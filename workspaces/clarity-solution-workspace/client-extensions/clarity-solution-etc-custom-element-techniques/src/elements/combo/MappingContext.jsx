import {createContext, useContext} from 'react';

export const MappingContext = createContext({
	description: '',
	name: '',
	setDescription: () => {},
	setName: () => {},
});

export const useMapping = () => useContext(MappingContext);
