import ClayCard from '@clayui/card';

const StoreCard = ({description, id, imageAlt, imageUrl, name}) => (
	<ClayCard className="store-card" key={id}>
		<div
			aria-label={imageAlt || name}
			className="store-card-img"
			role="img"
			style={{backgroundImage: `url(${imageUrl})`}}
		>
			<div className="store-card-overlay">
				<div className="store-card-name">{name}</div>

				<div className="store-card-description">{description}</div>
			</div>
		</div>
	</ClayCard>
);

export default StoreCard;
