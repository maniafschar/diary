const assert = require('node:assert/strict');
const crypto = require('node:crypto');
const fs = require('node:fs');
const path = require('node:path');
const test = require('node:test');
const vm = require('node:vm');

function setup() {
	const requests = [];
	const revoked = [];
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
		CustomEvent: class {},
		console
	});
	return { api, requests, revoked };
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

test('clearing media revokes thumbnails and ignores in-flight results', async () => {
	const { api, requests, revoked } = setup();
	api.user = { id: 1, password: 'secret', currentClient: { id: 2 } };
	const generation = ++api.media.generation;
	const pending = api.media.prepareThumbnails([{ eventImages: [{ id: 10 }] }], generation);
	api.media.clear();
	requests[0].respond(200, 'thumbnail');
	assert.equal(await pending, false);
	assert.deepEqual(revoked, ['blob:thumbnail']);
});
