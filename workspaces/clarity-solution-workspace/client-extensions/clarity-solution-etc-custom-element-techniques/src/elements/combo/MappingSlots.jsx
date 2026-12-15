import {useMapping} from './MappingContext.jsx';

const MappingSlots = () => {
	const {description, name} = useMapping();

	return (
		<div className="mapping-slots">
			<h1>{name}</h1>

			<p>{description}</p>
		</div>
	);
};

export default MappingSlots;
