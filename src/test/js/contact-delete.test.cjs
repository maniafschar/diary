const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const test = require('node:test');
const vm = require('node:vm');

function load(file, name, context) {
	const source = fs.readFileSync(path.join(__dirname, '../../web/js', file), 'utf8')
		.replace(/^import .*;\r?$/gm, '')
		.replace(/^export \{ .* \};\r?$/gm, '');
	return vm.runInNewContext(source + '\n' + name, context);
}

test('contact deletion sends DELETE to the contact endpoint', () => {
	const api = load('api.js', 'api', { JSEncrypt: class {} });
	let request;
	api.ajax = value => request = value;
	const success = () => {};
	api.contact.delete(success);
	assert.equal(request.url, 'contact');
	assert.equal(request.method, 'DELETE');
	assert.equal(request.success, success);
});

test('confirmed deletion clears the saved login and logs out only after success', () => {
	let confirmed = false;
	let callback;
	const calls = [];
	const button = { classList: {
		contains: () => confirmed,
		add: () => confirmed = true
	} };
	const api = { contact: { delete: success => callback = success } };
	const elements = Object.fromEntries([
		'DialogPopup', 'InputCheckbox', 'InputDate', 'InputImage', 'InputMap', 'InputPassword', 'InputRating',
		'InputSelection', 'InputTextarea', 'ProgressBar', 'ViewCalendar', 'ViewChat', 'ViewImage', 'ViewMap',
		'ViewSearch', 'ViewStatistics', 'ViewTable'
	].map(name => [name, class {}]));
	const action = load('action.js', 'action', {
		...elements,
		api,
		document: { querySelector: () => ({ content: () => ({ querySelector: () => button }) }) },
		window: { addEventListener() {}, localStorage: { removeItem: key => calls.push(key) } },
		customElements: { define() {} },
		listener: {}, dialog: {}, ui: {}
	});
	action.logoff = access => calls.push(access);
	action.contactDelete();
	assert.equal(callback, undefined);
	action.contactDelete();
	assert.deepEqual(calls, []);
	callback();
	assert.deepEqual(calls, ['login', true]);
});

test('removing a member requires confirmation and refreshes contacts only after success', () => {
	let confirmed = false;
	let request;
	const events = [];
	const button = { classList: {
		contains: () => confirmed,
		add: () => confirmed = true
	} };
	const popup = { querySelector: selector => selector === 'button.delete' ? button : { value: '42' } };
	const elements = Object.fromEntries([
		'DialogPopup', 'InputCheckbox', 'InputDate', 'InputImage', 'InputMap', 'InputPassword', 'InputRating',
		'InputSelection', 'InputTextarea', 'ProgressBar', 'ViewCalendar', 'ViewChat', 'ViewImage', 'ViewMap',
		'ViewSearch', 'ViewStatistics', 'ViewTable'
	].map(name => [name, class {}]));
	const action = load('action.js', 'action', {
		...elements,
		api: { contact: { remove: (id, success) => request = { id, success } } },
		document: {
			querySelector: () => ({ content: () => popup }),
			dispatchEvent: event => events.push(event.type)
		},
		CustomEvent: class { constructor(type) { this.type = type; } },
		window: { addEventListener() {} }, customElements: { define() {} },
		listener: {}, dialog: {}, ui: {}
	});
	action.contactRemove();
	assert.equal(request, undefined);
	action.contactRemove();
	assert.equal(request.id, '42');
	assert.deepEqual(events, []);
	request.success();
	assert.deepEqual(events, ['popup', 'contact']);
});

test('member removal targets the selected contact', () => {
	const api = load('api.js', 'api', { JSEncrypt: class {} });
	let request;
	api.ajax = value => request = value;
	api.contact.remove('42', () => {});
	assert.equal(request.url, 'contact/42');
	assert.equal(request.method, 'DELETE');
});

test('only administrators see the removal button for another contact', () => {
	let body;
	const createElement = tag => ({
		tag, children: [], style: {}, attributes: {}, classList: { add() {} },
		appendChild(child) { this.children.push(child); return child; },
		setAttribute(name, value) { this.attributes[name] = value; },
		querySelector(selector) { return selector === 'button' ? this.children.find(child => child.tag === 'button') : null; }
	});
	const contact = { id: 2, name: 'Kontakt', verified: true };
	const api = { user: { id: 1, admin: true } };
	const dialog = load('dialog.js', 'dialog', {
		api, ui: { parents: () => ({ getAttribute: () => '0' }) },
		document: {
			createElement,
			createTextNode: text => ({ text }),
			querySelector: () => ({ list: [contact] }),
			dispatchEvent: event => body = event.detail.body
		},
		CustomEvent: class { constructor(type, options) { this.detail = options.detail; } }
	});
	const buttons = () => body.children.flatMap(child => child.children || []).filter(child => child.tag === 'button');
	dialog.contact({ target: {} });
	assert.ok(buttons().some(button => button.innerText === 'Entfernen' && button.attributes.onclick === 'action.contactRemove()'));
	api.user.admin = false;
	dialog.contact({ target: {} });
	assert.ok(!buttons().some(button => button.innerText === 'Entfernen'));
});

test('a contact without a diary gets a clear login message', () => {
	const error = {};
	const removed = [];
	let progress = false;
	const elements = Object.fromEntries([
		'DialogPopup', 'InputCheckbox', 'InputDate', 'InputImage', 'InputMap', 'InputPassword', 'InputRating',
		'InputSelection', 'InputTextarea', 'ProgressBar', 'ViewCalendar', 'ViewChat', 'ViewImage', 'ViewMap',
		'ViewSearch', 'ViewStatistics', 'ViewTable'
	].map(name => [name, class {}]));
	const api = { user: { currentClient: null }, activateProgressbar: () => progress = true };
	const action = load('action.js', 'action', {
		...elements, api, document: { querySelector: () => error },
		window: { addEventListener() {}, localStorage: { removeItem: key => removed.push(key) } },
		customElements: { define() {} }, listener: {}, dialog: {}, ui: {}
	});
	action.loginPost();
	assert.equal(api.user, null);
	assert.match(error.innerText, /keinem Tagebuch/);
	assert.deepEqual(removed, ['login']);
	assert.equal(progress, true);
});

test('login and saved-token login do not refresh tokens without a diary', () => {
	const error = {};
	const api = load('api.js', 'api', {
		JSEncrypt: class {
			setPublicKey() {}
			encrypt(value) { return value; }
			decrypt(value) { return value; }
			getPublicKeyB64() { return 'key'; }
		},
		document: { querySelector: () => error },
		window: { localStorage: { getItem: () => 'saved' } }
	});
	let refreshed = false;
	let result;
	api.authentication.putToken = () => refreshed = true;
	api.ajax = request => request.success({ id: 2, clients: [], currentClient: null, password: 'password' });
	api.authentication.getLogin('test@example.com', 'password', true, value => result = value);
	assert.equal(result, true);
	assert.equal(refreshed, false);
	result = undefined;
	api.authentication.getToken(value => result = value);
	assert.equal(result, true);
	assert.equal(refreshed, false);
});
