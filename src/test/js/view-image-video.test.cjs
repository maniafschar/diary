const assert = require('node:assert/strict');
const fs = require('node:fs');
const path = require('node:path');
const test = require('node:test');
const vm = require('node:vm');

class Element {
	constructor(tag) {
		this.tag = tag;
		this.style = {};
		this.children = [];
		this.handlers = {};
		this.classes = new Set();
		this.classList = {
			add: name => this.classes.add(name),
			remove: name => this.classes.delete(name)
		};
	}
	appendChild(child) { child.parentElement = this; this.children.push(child); return child; }
	insertBefore(child, reference) {
		child.parentElement = this;
		this.children.splice(this.children.indexOf(reference), 0, child);
		return child;
	}
	remove() {
		this.parentElement.children.splice(this.parentElement.children.indexOf(this), 1);
		this.parentElement = null;
	}
	querySelector(tag) { return this.children.find(child => child.tag === tag) || null; }
	addEventListener(type, handler) { this.handlers[type] = handler; }
	setAttribute() {}
	pause() {}
	load() {}
	play() { this.played = true; return Promise.resolve(); }
}

const source = fs.readFileSync(path.join(__dirname, '../../web/js/element/ViewImage.js'), 'utf8')
	.replace(/^import .*;\r?$/gm, '')
	.replace(/^export \{ .* \};\r?$/gm, '');
const ViewImage = vm.runInNewContext(source + '\nViewImage', {
	HTMLElement: class {},
	document: { createElement: tag => new Element(tag) },
	URL: { revokeObjectURL() {} },
	clearTimeout,
	setTimeout,
	console
});

function viewer() {
	const container = new Element('imageContainer');
	const image = container.appendChild(new Element('img'));
	const oldVideo = container.appendChild(new Element('video'));
	oldVideo.appendChild(new Element('source'));
	const progress = container.appendChild(new Element('progress-bar'));
	progress.close = () => { progress.closed = true; };
	const error = container.appendChild(new Element('load-error'));
	image.style.display = 'none';
	oldVideo.style.display = 'none';
	const nav = new Element('nav');
	const data = { offsetWidth: 400, querySelector: name => name === 'nav' ? nav : container };
	const view = Object.create(ViewImage.prototype);
	view._root = { querySelector: () => data };
	view.list = [{}];
	view.index = 0;
	view.loading = true;
	view.mediaLoadId = 1;
	return { view, container, image, oldVideo, progress, error };
}

test('shows and starts the first video after metadata loads without an image transition', () => {
	const { view, container, image, oldVideo, progress } = viewer();
	view.updateLoadedImage(0, false, { mediaType: 'video/mp4' }, 'blob:video');
	const next = view.pendingVideo;
	assert.ok(next.classes.has('next'));
	next.videoWidth = 800;
	next.videoHeight = 600;
	next.handlers.loadedmetadata();
	assert.equal(view.pendingVideo, null);
	assert.equal(view.loading, false);
	assert.equal(next.classes.has('next'), false);
	assert.equal(next.played, true);
	assert.equal(container.style.height, '300px');
	assert.equal(progress.closed, true);
	assert.equal(image.style.display, 'none');
	assert.equal(oldVideo.parentElement, null);
});

test('reports decoding errors and retains the previously displayed media', () => {
	const { view, oldVideo, error } = viewer();
	view.updateLoadedImage(0, false, { mediaType: 'video/quicktime' }, 'blob:video');
	const next = view.pendingVideo;
	next.querySelector('source').handlers.error();
	assert.equal(error.hidden, false);
	assert.match(error.textContent, /Video/);
	assert.equal(view.loading, false);
	assert.equal(view.pendingVideo, null);
	assert.equal(next.parentElement, null);
	assert.notEqual(oldVideo.parentElement, null);
});

test('ignores a stale metadata event after navigation', () => {
	const { view, oldVideo } = viewer();
	view.updateLoadedImage(0, false, { mediaType: 'video/mp4' }, 'blob:video');
	const next = view.pendingVideo;
	view.mediaLoadId++;
	next.handlers.loadedmetadata();
	assert.equal(view.pendingVideo, next);
	assert.notEqual(oldVideo.parentElement, null);
	assert.equal(next.played, undefined);
});
