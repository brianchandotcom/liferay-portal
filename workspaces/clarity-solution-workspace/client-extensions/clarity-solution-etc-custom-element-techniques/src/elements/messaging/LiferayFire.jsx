import Liferay from '../../util/Liferay.js';

const LiferayFire = () => (
	<button onClick={() => Liferay.fire('incrementCounter', {})}>
		Increment Counter
	</button>
);

export default LiferayFire;
