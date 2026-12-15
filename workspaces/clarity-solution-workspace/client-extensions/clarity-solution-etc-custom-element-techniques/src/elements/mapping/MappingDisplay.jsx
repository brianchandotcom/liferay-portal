import {
	faCompass,
	faEarth,
	faGlobe,
	faLocationDot,
	faMap,
} from '@fortawesome/free-solid-svg-icons';
import {FontAwesomeIcon} from '@fortawesome/react-fontawesome';

const ICONS = [faCompass, faEarth, faGlobe, faLocationDot, faMap];

const MappingDisplay = ({id}) => {
	const icon = ICONS[Math.floor(Math.random() * ICONS.length)];

	return (
		<div key={id}>
			<table style={{borderCollapse: 'collapse', width: '100%'}}>
				<tbody>
					<tr>
						<td
							style={{
								padding: '1rem',
								textAlign: 'center',
								verticalAlign: 'middle',
								width: '20%',
							}}
						>
							<FontAwesomeIcon icon={icon} size="3x" />
						</td>

						<td style={{padding: '1rem', width: '80%'}}>
							<table style={{width: '100%'}}>
								<tbody>
									<tr>
										<td>
											<strong>Name: </strong>

											<slot name="mapNameSlot"></slot>
										</td>
									</tr>

									<tr>
										<td>
											<strong>Description: </strong>

											<slot name="mapDescSlot"></slot>
										</td>
									</tr>
								</tbody>
							</table>
						</td>
					</tr>
				</tbody>
			</table>
		</div>
	);
};

export default MappingDisplay;
