const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const test = require('node:test');
const vm = require('node:vm');

function setup(values) {
	const inputs = {
		clientName: { value: values.clientName, style: {} },
		contactName: { value: values.contactName, style: {} },
		contactEmail: { value: values.contactEmail, style: {} }
	};
	const legal = { style: {}, getAttribute: () => values.legal ? 'true' : 'false' };
	const error = {};
	let request;
	const elements = Object.fromEntries([
		'DialogPopup', 'InputCheckbox', 'InputDate', 'InputImage', 'InputMap', 'InputPassword', 'InputRating',
		'InputSelection', 'InputTextarea', 'ProgressBar', 'ViewCalendar', 'ViewChat', 'ViewImage', 'ViewMap',
		'ViewSearch', 'ViewStatistics', 'ViewTable'
	].map(name => [name, class {}]));
	const source = fs.readFileSync(path.join(__dirname, '../../web/js/action.js'), 'utf8')
		.replace(/^import .*;\r?$/gm, '')
		.replace(/^export \{ .* \};\r?$/gm, '');
	const action = vm.runInNewContext(source + '\naction', {
		...elements,
		api: { authentication: { postCreate: contact => request = contact } },
		document: { querySelector(selector) {
			if (selector.includes('input-checkbox')) return legal;
			if (selector.includes('error.createClient')) return error;
			const match = selector.match(/input\[name="(.+)"\]/);
			return match && inputs[match[1]];
		} },
		window: { addEventListener() {} },
		customElements: { define() {} },
		listener: {}, dialog: {}, ui: {}
	});
	return { action, inputs, legal, error, request: () => request };
}

test('registration sends a contact containing the new client', () => {
	const form = setup({ clientName: 'Privat', contactName: 'Nicole', contactEmail: 'nicole@example.com', legal: true });
	form.action.createClient();
	assert.deepEqual(JSON.parse(JSON.stringify(form.request())), {
		name: 'Nicole',
		email: 'nicole@example.com',
		clients: [{ name: 'Privat' }]
	});
});

test('registration blocks missing fields and unaccepted terms', () => {
	const form = setup({ clientName: '', contactName: '', contactEmail: '', legal: false });
	form.action.createClient();
	assert.equal(form.request(), undefined);
	assert.match(form.error.innerHTML, /Namen Deines Tagebuchs/);
	assert.match(form.error.innerHTML, /Deinen Namen/);
	assert.match(form.error.innerHTML, /Deine Email/);
	assert.match(form.error.innerHTML, /ABGs/);
});

test('reset validates empty passwords and shows a failed reset without closing the form', () => {
	const password = {};
	const error = {};
	const popup = { querySelector(selector) {
		if (selector === 'input-password') return password;
		if (selector === 'error') return error;
		return { value: 'reset-token' };
	} };
	let failure;
	let closed = false;
	const elements = Object.fromEntries([
		'DialogPopup', 'InputCheckbox', 'InputDate', 'InputImage', 'InputMap', 'InputPassword', 'InputRating',
		'InputSelection', 'InputTextarea', 'ProgressBar', 'ViewCalendar', 'ViewChat', 'ViewImage', 'ViewMap',
		'ViewSearch', 'ViewStatistics', 'ViewTable'
	].map(name => [name, class {}]));
	const source = fs.readFileSync(path.join(__dirname, '../../web/js/action.js'), 'utf8')
		.replace(/^import .*;\r?$/gm, '')
		.replace(/^export \{ .* \};\r?$/gm, '');
	const action = vm.runInNewContext(source + '\naction', {
		...elements,
		api: { authentication: { postVerify: (token, value, success, onError) => failure = onError } },
		document: {
			querySelector: () => ({ content: () => popup }),
			dispatchEvent: () => closed = true
		},
		CustomEvent: class {},
		window: { addEventListener() {} },
		customElements: { define() {} },
		listener: {}, dialog: {}, ui: {}
	});
	action.loginResetPasswordPost();
	assert.match(error.innerText, /mindestens 6/);
	assert.equal(failure, undefined);
	password.value = 'valid password';
	action.loginResetPasswordPost();
	failure({ responseText: 'Der Link ist ungültig oder abgelaufen.' });
	assert.match(error.innerText, /ungültig/);
	assert.equal(closed, false);
});
