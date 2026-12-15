import {useEffect, useRef} from 'react';

import {useMapping} from './MappingContext.jsx';

const getAssignedElements = (slot) =>
	slot?.assignedElements({flatten: true}) || [];

const getSlotText = (slot) =>
	getAssignedElements(slot)
		.map((element) => element.textContent || '')
		.join(' ')
		.trim();

const SlotParserComponent = ({isEditMode}) => {
	const descriptionSlotRef = useRef(null);
	const nameSlotRef = useRef(null);

	const {setDescription, setName} = useMapping();

	useEffect(() => {
		const update = () => {
			setDescription(getSlotText(descriptionSlotRef.current));
			setName(getSlotText(nameSlotRef.current));
		};

		const observer = new MutationObserver(update);

		const observeSlot = (slot) => {
			getAssignedElements(slot).forEach((element) =>
				observer.observe(element, {
					characterData: true,
					childList: true,
					subtree: true,
				})
			);
		};

		update();

		observeSlot(descriptionSlotRef.current);
		observeSlot(nameSlotRef.current);

		return () => observer.disconnect();
	}, [setDescription, setName]);

	return (
		<div style={isEditMode ? undefined : {visibility: 'hidden'}}>
			<slot name="nameSlot" ref={nameSlotRef}></slot>

			<br />

			<slot name="descSlot" ref={descriptionSlotRef}></slot>
		</div>
	);
};

export default SlotParserComponent;
