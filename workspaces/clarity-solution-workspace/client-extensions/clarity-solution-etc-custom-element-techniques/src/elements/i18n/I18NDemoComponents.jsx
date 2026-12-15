import Liferay from '../../util/Liferay.js';

const I18NDemoComponents = () => (
	<div style={{fontFamily: 'sans-serif', padding: 24}}>
		<h1>{Liferay.Language.get('welcome')}</h1>

		<p>{Liferay.Language.get('description')}</p>

		<div style={{margin: '16px 0'}}>
			<button>{Liferay.Language.get('save')}</button>{' '}
			<button>
				<span aria-hidden="true">✖️</span>{' '}
				{Liferay.Language.get('cancel')}
			</button>
		</div>

		<div
			style={{
				background: '#dff0d8',
				borderRadius: '4px',
				color: '#3c763d',
				padding: '12px',
			}}
		>
			{Liferay.Language.get('success')}
		</div>
	</div>
);

export default I18NDemoComponents;
