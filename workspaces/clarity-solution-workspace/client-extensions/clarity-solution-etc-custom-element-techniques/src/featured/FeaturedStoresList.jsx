import ClayLayout from '@clayui/layout';
import {useEffect, useRef, useState} from 'react';

import StoreCard from './StoreCard.jsx';

const FeaturedStoresList = ({isEditMode}) => {
	const editMode =
		typeof isEditMode === 'string'
			? isEditMode.toLowerCase() === 'true'
			: !!isEditMode;

	const slotRef = useRef(null);
	const [stores, setStores] = useState([]);

	useEffect(() => {
		if (editMode || !slotRef.current) {
			return;
		}

		const slot = slotRef.current;

		const extractStores = () => {
			const elements = slot.assignedElements({flatten: true});

			const rows = elements[0]?.querySelectorAll('.row') || [];

			setStores(
				Array.from(rows).map((row) => {
					const paragraphs = row.querySelectorAll(
						'.component-paragraph[data-lfr-editable-type="rich-text"]'
					);
					const image = row.querySelector(
						'img[data-lfr-editable-type="image"]'
					);

					return {
						description: paragraphs[2]?.textContent.trim() || '',
						id: paragraphs[0]?.textContent.trim() || '',
						imageAlt: image?.alt || '',
						imageUrl: image?.src || '',
						name: paragraphs[1]?.textContent.trim() || '',
					};
				})
			);
		};

		const observer = new MutationObserver(extractStores);

		observer.observe(slot, {childList: true, subtree: true});

		extractStores();

		return () => observer.disconnect();
	}, [editMode]);

	return (
		<ClayLayout.ContainerFluid>
			<slot name="dropZoneSlot" ref={slotRef} />

			{!editMode && (
				<div className="d-flex flex-wrap gap-3 justify-content-center">
					{stores.length ? (
						stores.map((store) => (
							<StoreCard key={store.id} {...store} />
						))
					) : (
						<div className="placeholder-text">
							Featured stores will appear here.
						</div>
					)}
				</div>
			)}
		</ClayLayout.ContainerFluid>
	);
};

export default FeaturedStoresList;
