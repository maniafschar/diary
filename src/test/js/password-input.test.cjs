const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const test = require('node:test');
const vm = require('node:vm');

function node() {
	return {
		style: {}, classList: { add() {} }, listeners: {}, children: [],
		appendChild(child) { this.children.push(child); return child; },
		addEventListener(event, callback) { this.listeners[event] = callback; },
		querySelectorAll() { return this.children.filter(child => child.type === 'password' || child.classList?.isDisplay); }
	};
}

function passwordInput() {
	class HTMLElement {
		attachShadow() { return node(); }
	}
	const source = fs.readFileSync(path.join(__dirname, '../../web/js/element/InputPassword.js'), 'utf8')
		.replace(/^export \{ .* \};\r?$/gm, '');
	const InputPassword = vm.runInNewContext(source + '\nInputPassword', {
		HTMLElement, document: { createElement: () => node() }
	});
	const input = new InputPassword();
	input.connectedCallback();
	return input;
}

test('password input reads paste, autofill, visibility changes and programmatic values', () => {
	const input = passwordInput();
	assert.equal(input.value, '');
	input._password.value = 'pasted password';
	input._password.listeners.input();
	assert.equal(input.value, 'pasted password');
	input._password.value = 'autofilled password';
	assert.equal(input.value, 'autofilled password');
	input._root.children[3].onclick();
	assert.equal(input.value, 'autofilled password');
	input._display.value = 'edited visibly';
	input._display.listeners.input();
	input._root.children[3].onclick();
	assert.equal(input.value, 'edited visibly');
	input.value = 'programmatic';
	assert.equal(input._password.value, 'programmatic');
	input.reset();
	assert.equal(input.value, '');
});

test('invalid reset does not log the password-bearing request as a ticket', () => {
	let requests = 0;
	let response;
	class XMLHttpRequest {
		constructor() { requests++; }
		open() {}
		setRequestHeader() {}
		send() {
			this.readyState = 4;
			this.status = 400;
			this.responseText = 'Link abgelaufen';
			this.onreadystatechange();
		}
	}
	const source = fs.readFileSync(path.join(__dirname, '../../web/js/api.js'), 'utf8')
		.replace(/^import .*;\r?$/gm, '')
		.replace(/^export \{ .* \};\r?$/gm, '');
	const api = vm.runInNewContext(source + '\napi', {
		JSEncrypt: class { setPublicKey() {} encrypt() { return 'encrypted'; } },
		XMLHttpRequest,
		FormData: class {},
		document: { dispatchEvent() {} },
		CustomEvent: class {}
	});
	api.authentication.postVerify('token', 'password', () => assert.fail('unexpected success'),
		xhr => response = xhr.responseText);
	assert.equal(response, 'Link abgelaufen');
	assert.equal(requests, 1);
});
