export { InputPassword };

class InputPassword extends HTMLElement {
	constructor() {
		super();
		this._root = this.attachShadow({ mode: 'open' });
		this._value = '';
		this._visible = false;
	}
	get value() {
		const input = this._visible ? this._display : this._password;
		return input ? input.value : this._value;
	}
	set value(value) {
		this._value = value || '';
		if (this._display)
			this._display.value = this._value;
		if (this._password)
			this._password.value = this._value;
	}
	connectedCallback() {
		this._root.appendChild(document.createElement('style')).textContent = `
:host(*) {
	display: block;
	position: relative;
}

*::-webkit-scrollbar {
	display: none;
}

input {
	display: block;
	appearance: none;
	position: relative;
	font-size: 1em;
	font-weight: normal;
	outline: none !important;
	font-family: var(--font-family) !important;
	height: 2em;
	padding: 0em 0.75em;
	border-radius: 0.5em;
	background: var(--background-input);
	vertical-align: top;
	border: none;
	width: 100%;
	color: black;
	user-select: text;
	opacity: 0.5;
	transition: all .4s ease-out;
	box-sizing: border-box;
}
input.display {
	position: absolute;
	top: 0;
}
button {
	border: none;
	background: var(--background-clickable);
	outline: none;
	cursor: pointer;
	font-family: var(--font-family);
	color: white;
	transition: var(--transition-clickable);
	position: absolute;
	right: 0;
	top: 0;
	border-radius: 0 0.4em 0.4em 0;
	width: 2em;
	height: 1.53em;
	font-size: 1.3em;
	text-align: center;
	box-sizing: border-box;
	z-index: 4;
}
button:hover {
	background: var(--background-clickable-highlight);
}
button>img {
	box-sizing: border-box;
	padding: 0.1em;
	width: 100%;
	height: 100%;
}`;
		var display = this._root.appendChild(document.createElement('input'));
		this._display = display;
		display.classList.add('display');
		display.style.opacity = 0;
		display.addEventListener('input', e => this.value = display.value);
		var password = this._root.appendChild(document.createElement('input'));
		this._password = password;
		password.type = 'password';
		password.addEventListener('input', e => this.value = password.value);
		this.value = this._value;
		var button = this._root.appendChild(document.createElement('button'));
		button.appendChild(document.createElement('img')).src = 'image/eye.svg';
		button.onclick = () => {
			if (parseInt(password.style.opacity) == 0) {
				password.value = this.value || '';
				this._visible = false;
				password.style.zIndex = 3;
				password.addEventListener('transitionend', () => {
					display.style.zIndex = 1;
					password.style.zIndex = 2;
				}, { capture: false, passive: true, once: true });
				password.style.opacity = 1;
				display.style.opacity = 0;
			} else {
				display.value = this.value || '';
				this._visible = true;
				password.addEventListener('transitionend', () => {
					display.style.zIndex = 2;
					password.style.zIndex = 1;
				}, { capture: false, passive: true, once: true });
				password.style.opacity = 0;
				display.style.opacity = 1;
			}
		};
	}
	reset() {
		this._root.querySelectorAll('input').forEach(e => e.value = '');
		this.value = '';
	}
}
