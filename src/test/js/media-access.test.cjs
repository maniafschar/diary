const assert = require('node:assert/strict');
const crypto = require('node:crypto');
const fs = require('node:fs');
const path = require('node:path');
const test = require('node:test');
const vm = require('node:vm');

function setup() {
	const requests = [];
	const revoked = [];
	const observers = [];
	class Xhr {
		constructor() {
			this.headers = {};
			requests.push(this);
		}
		open(method, url) { this.method = method; this.url = url; }
		setRequestHeader(name, value) { this.headers[name] = value; }
		send() {}
		respond(status, response) {
			this.status = status;
			this.response = response;
			this.readyState = 4;
			this.onreadystatechange();
		}
	}
	const source = fs.readFileSync(path.join(__dirname, '../../web/js/api.js'), 'utf8')
		.replace(/^import .*;\r?$/gm, '')
		.replace(/^export \{ .* \};\r?$/gm, '');
	const api = vm.runInNewContext(source + '\napi', {
		JSEncrypt: class {},
		XMLHttpRequest: Xhr,
		URL: { createObjectURL: blob => 'blob:' + blob, revokeObjectURL: url => revoked.push(url) },
		sha256: { str2rstr_utf8: value => value, rstr_sha256: value => value, rstr2hex: value => value },
		document: { dispatchEvent() {} },
		IntersectionObserver: class {
			constructor(callback) { this.callback = callback; observers.push(this); }
			observe(image) { this.image = image; }
			unobserve() {}
			disconnect() {}
		},
		CustomEvent: class {},
		console
	});
	return { api, requests, revoked, observers };
}

test('authenticated media uses the same contact, client and password headers as other requests', async () => {
	const { api, requests } = setup();
	api.user = { id: 1, password: 'secret', currentClient: { id: 2 } };
	const result = api.media.load(10, false);
	const request = requests[0];
	assert.equal(request.url, api.url + 'event/media/10/original');
	assert.equal(request.headers.contactId, 1);
	assert.equal(request.headers.clientId, 2);
	assert.ok(request.headers.salt);
	assert.equal(request.headers.password, crypto.createHash('sha256')
		.update('secret' + request.headers.salt + '1').digest('hex'));
	request.respond(200, 'video');
	assert.equal(await result, 'blob:video');
});

test('shared media uses only the existing share access token and surfaces failures', async () => {
	const { api, requests } = setup();
	api.user = { id: 0 };
	api.tempAccessToken = 'share';
	const result = api.media.load(10, true);
	assert.equal(requests[0].url, api.url + 'event/media/shared/10/thumbnail');
	assert.equal(requests[0].headers.accessToken, 'share');
	assert.equal(requests[0].headers.password, undefined);
	requests[0].respond(404, null);
	await assert.rejects(result, /404/);
	assert.equal(api.user.id, 0);
});

test('thumbnails load only when observed and stale results are revoked', async () => {
	const { api, requests, revoked, observers } = setup();
	api.user = { id: 1, password: 'secret', currentClient: { id: 2 } };
	const generation = ++api.media.generation;
	const pending = api.media.prepareThumbnails(generation);
	await pending;
	assert.equal(requests.length, 0);
	const image = {
		src: '',
		getAttribute: name => name === 'data-thumbnail-id' ? '10' : null
	};
	api.media.observeThumbnails({ querySelectorAll: () => [image] });
	assert.equal(requests.length, 0);
	observers[0].callback([{ target: image, isIntersecting: true }]);
	assert.equal(requests.length, 1);
	api.media.clear();
	requests[0].respond(200, 'thumbnail');
	await Promise.resolve();
	await Promise.resolve();
	assert.deepEqual(revoked, ['blob:thumbnail']);
	assert.equal(image.src, '');
});
