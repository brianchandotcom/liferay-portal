import {useEffect, useState} from 'react';

import Liferay from '../../util/Liferay.js';

const LiferayOn = () => {
	const [count, setCount] = useState(0);

	useEffect(() => {
		const handleIncrementCounter = () => {
			setCount((previousCount) => previousCount + 1);
		};

		Liferay.on('incrementCounter', handleIncrementCounter);

		return () => {
			Liferay.detach('incrementCounter', handleIncrementCounter);
		};
	}, []);

	return <div>Current Count: {count}</div>;
};

export default LiferayOn;
