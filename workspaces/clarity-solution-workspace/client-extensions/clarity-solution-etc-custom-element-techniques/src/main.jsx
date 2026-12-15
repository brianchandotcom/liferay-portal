import {StrictMode} from 'react';
import {createRoot} from 'react-dom/client';

import MappingSlotsApp from './elements/combo/App.jsx';
import I18NDemoComponents from './elements/i18n/I18NDemoComponents.jsx';
import MappingDisplay from './elements/mapping/MappingDisplay.jsx';
import LiferayFire from './elements/messaging/LiferayFire.jsx';
import LiferayOn from './elements/messaging/LiferayOn.jsx';
import ModeDisplay from './elements/mode/Mode.jsx';
import IdProp from './elements/props/IdProp.jsx';
import SingleSlot from './elements/singleslot/SingleSlot.jsx';
import FeaturedStoresList from './featured/FeaturedStoresList.jsx';
import storeCardStyles from './featured/StoreCard.css?inline';
import {setupShadowRootStyles} from './util/setupShadowRootStyles.js';

const ELEMENT_ID_PREFIX = 'clarity-solution-etc-custom-element-techniques';

class ShadowRootReactElement extends HTMLElement {
	constructor(inlineStyles) {
		super();

		this._shadow = this.attachShadow({mode: 'open'});

		if (inlineStyles) {
			setupShadowRootStyles(this._shadow, inlineStyles);
		}
	}

	connectedCallback() {
		this._root = createRoot(this._shadow);

		this._root.render(<StrictMode>{this.renderComponent()}</StrictMode>);
	}

	disconnectedCallback() {
		if (this._root) {
			this._root.unmount();

			this._root = null;
		}
	}
}

class FeaturedStoresElement extends ShadowRootReactElement {
	constructor() {
		super([storeCardStyles]);
	}

	renderComponent() {
		return (
			<FeaturedStoresList isEditMode={this.getAttribute('isEditMode')} />
		);
	}
}

class I18NDemoElement extends ShadowRootReactElement {
	constructor() {
		super([]);
	}

	renderComponent() {
		return <I18NDemoComponents />;
	}
}

class IdPropsElement extends ShadowRootReactElement {
	renderComponent() {
		return <IdProp id={this.getAttribute('id')} />;
	}
}

class LiferayFireElement extends ShadowRootReactElement {
	renderComponent() {
		return <LiferayFire />;
	}
}

class LiferayOnElement extends ShadowRootReactElement {
	renderComponent() {
		return <LiferayOn />;
	}
}

class MappingDisplayElement extends ShadowRootReactElement {
	renderComponent() {
		return <MappingDisplay id={this.getAttribute('id')} />;
	}
}

class MappingSlotsElement extends ShadowRootReactElement {
	renderComponent() {
		return (
			<MappingSlotsApp
				id={this.getAttribute('id')}
				isEditMode={this.getAttribute('isEditMode')}
				key={this.getAttribute('id')}
			/>
		);
	}
}

class ModeDisplayElement extends ShadowRootReactElement {
	renderComponent() {
		return <ModeDisplay isEditMode={this.getAttribute('isEditMode')} />;
	}
}

class SingleSlotElement extends ShadowRootReactElement {
	renderComponent() {
		return <SingleSlot />;
	}
}

const ELEMENTS = {
	'featured-stores': FeaturedStoresElement,
	'i18n-demo': I18NDemoElement,
	'id-props': IdPropsElement,
	'liferay-fire': LiferayFireElement,
	'liferay-on': LiferayOnElement,
	'mapping-display': MappingDisplayElement,
	'mapping-slots': MappingSlotsElement,
	'mode-display': ModeDisplayElement,
	'single-slot': SingleSlotElement,
};

for (const [name, elementClass] of Object.entries(ELEMENTS)) {
	const elementId = `${ELEMENT_ID_PREFIX}-${name}`;

	if (!customElements.get(elementId)) {
		customElements.define(elementId, elementClass);
	}
}
