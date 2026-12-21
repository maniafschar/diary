import { api } from "../api";

export { ViewImage };

class ViewImage extends HTMLElement {
	loading = false;
	list = null;
	index = 0;
	speak = false;
	speakJob = null;
	imageLoad = null;
	imageProgressTimer = null;
	touchStartX;
	touchStartY;
	constructor() {
		super();
		this._root = this.attachShadow({ mode: 'open' });
	}
	connectedCallback() {
		this._root.appendChild(document.createElement('style')).textContent = `
:host(*) {
	transform: scale(0);
	position: absolute;
	left: 0;
	top: 0;
	width: 100dvw;
	height: 100dvh;
	padding: 1em;
	background: var(--background-app) 50% fixed;
	display: grid;
	z-index: 450;
	overflow: hidden;
}
label {
	position: relative;
	background: var(--background-content);
	padding: 0.5em 1em 0.5em 0;
	border-radius: 1em 1em 0 0;
	width: fit-content;
	box-sizing: border-box;
	grid-column: 1;
	grid-row: 1;
	font-weight: bold;
	max-width: 90%;
	text-align: left;
}
value {
	position: relative;
	width: 100%;
	overflow: auto;
	border-radius: 0 1em 1em 1em;
	background: var(--background-content);
	box-sizing: border-box;
	grid-column: 1;
	grid-row: 2;
	height: 100%;
	border: solid 0.5em transparent;
}
buttons {
	grid-column: 1;
	grid-row: 3;
	height: 3em;
	position: relative;
}
*::-webkit-scrollbar {
	display: none;
}
imageContainer {
	position: relative;
	display: block;
	width: 100%;
	transition: all .4s ease-out;
	overflow: hidden;
}
imageContainer.loading {
	background: linear-gradient(90deg, #e5e5e5 25%, #f5f5f5 50%, #e5e5e5 75%);
	background-size: 200% 100%;
	animation: skeleton-loading 1.5s ease-in-out infinite;
}
@keyframes skeleton-loading {
	to { background-position: -200% 0; }
}
imageContainer img {
	width: 100%;
	transition: all .4s ease-out;
	position: relative;
}
imageContainer video {
	width: 100%;
	transition: all .4s ease-out;
	position: relative;
}
imageContainer img.next,
imageContainer video.next {
	position: absolute;
	left: 0;
	top: 0;
	opacity: 0;
}
imageContainer progress-bar {
	position: absolute;
	inset: 0;
	pointer-events: none;
	z-index: 2;
}
imageContainer load-error {
	position: absolute;
	inset: 0;
	display: grid;
	place-items: center;
	pointer-events: none;
	color: #8b0000;
}
imageContainer load-error[hidden] {
	display: none;
}
hint {
	position: absolute;
	bottom: 0;
	right: 3.6em;
	color: var(--background-content);
}
button {
	background: var(--background-clickable);
	transition: var(--transition-clickable);
	padding: 0.5em 1em;
	border-radius: 1em;
	outline: none;
	cursor: pointer;
	margin: 1em 0.5em 0.5em 0.5em;
	font-size: 1em;
	font-family: var(--font-family);
	z-index: 2;
	color: white;
	border: none;
	z-index: 6;
}
button:hover {
	background: var(--background-clickable-highlight);
}
button.icon {
	font-size: 1.5em;
	width: 1.5em;
	height: 1.5em;
	position: absolute;
	bottom: 0;
	margin: 0;
	padding: 0;
	color: rgba(255, 255, 255, 0.9);
}
button img {
	width: 50%;
	height: 50%;
}
data {
	position: relative;
	display: inline-block;
	width: 100%;
}
data description {
	border: solid 2vw transparent;
	position: relative;
	display: block;
	overflow-x: hidden;
	transition: all 0.4s ease-out;
	width: 100%;
	box-sizing: border-box;
}
data description.next {
	position: absolute;
	left: 0;
	opacity: 0;
}
data>nav {
	position: fixed;
	left: 50%;
	top: 0;
	text-align: center;
	z-index: 1;
	white-space: nowrap;
	overflow-x: auto;
	overflow-y: hidden;
}
data>nav dot {
	position: relative;
	display: inline-block;
	background-color: var(--background-clickable);
	transition: var(--transition-clickable);
	border-radius: 1em;
	width: 2em;
	height: 2em;
	line-height: 2.1;
	color: rgba(255, 255, 255, 0.5);
	font-size: 0.8em;
	margin: 0.75em 0.5em 0 0.5em;
	cursor: pointer;
}
data>nav dot.selected {
	color: gold;
}
button.next {
	right: 0;
}
button.prev {
	left: 0;
	}
button.close {
	left: 50%;
	margin-left: -1em;
}
a {
	text-decoration: none;
	color: darkblue;
	cursor: pointer;
	position: relative;
	display: inline-block;
}

value label {
	position: relative;
	color: darkmagenta;
	font-size: 0.8em;
	background: var(--background-content);
	padding: 0.5em;
	border-radius: 0.5em 0.5em 0 0;
	clear: left;
	float: left;
}

value value {
	position: relative;
	min-width: 7em;
	max-height: 20em;
	max-width: 100%;
	margin-bottom: 1em;
	line-height: 1.5;
	overflow: auto;
	padding: 0.5em;
	border-radius: 0 0.5em 0.5em 0.5em;
	background: var(--background-content);
	float: left;
	clear: left;
	user-select: text;
	box-sizing: border-box;
}

field {
	position: relative;
	display: block;
	min-height: 1.5em;
	padding: 0.5em;
	border-radius: 0 0.5em 0.5em 0.5em;
	background: var(--background-content);
	margin-bottom: 1em;
	clear: left;
}

textarea,
input {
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
	box-sizing: border-box;
}

input[type="file"] {
	opacity: 0;
	cursor: pointer;
	position: absolute;
	top: 0;
	left: 0;
	bottom: 0;
	right: 0;
	display: block;
	height: 100%;
}

textarea {
	height: 5em;
	padding-top: 0.5em;
	overflow-y: auto;
	resize: none;
}

a {
	text-decoration: none;
	color: darkblue;
	cursor: pointer;
	position: relative;
	display: inline-block;
}`;
		this._root.appendChild(document.createElement('style')).classList.add('custom');
		this._root.appendChild(document.createElement('label'));
		var value = this._root.appendChild(document.createElement('value'));
		var data = value.appendChild(document.createElement('data'));
		data.appendChild(document.createElement('nav'));
		var imageContainer = data.appendChild(document.createElement('imageContainer'));
		imageContainer.appendChild(document.createElement('img'));
		var video = imageContainer.appendChild(document.createElement('video'));
		video.appendChild(document.createElement('source')).type = 'video/mp4';
		var progress = document.createElement('progress-bar');
		progress.setAttribute('inline', '');
		imageContainer.appendChild(progress);
		var error = imageContainer.appendChild(document.createElement('load-error'));
		error.hidden = true;
		data.appendChild(document.createElement('description'));
		var buttons = this._root.appendChild(document.createElement('buttons'));
		var next = buttons.appendChild(document.createElement('button'));
		next.innerText = '>';
		next.classList.add('next');
		next.classList.add('icon');
		next.onclick = () => this.navigate(true);
		var prev = buttons.appendChild(document.createElement('button'));
		prev.innerText = '<';
		prev.classList.add('prev');
		prev.classList.add('icon');
		prev.onclick = () => this.navigate(false);
		var close = buttons.appendChild(document.createElement('button'));
		close.onclick = () => this.close();
		close.classList.add('close');
		close.classList.add('icon');
		close.innerText = 'x';
		this._root.appendChild(document.createElement('hint'));
		this.addEventListener("touchstart", e => {
			this.touchStartX = e.touches[0].clientX;
			this.touchStartY = e.touches[0].clientY;
		}, { passive: true });
		document.querySelector('view-image').addEventListener("touchend", e => {
			if (Math.abs(e.changedTouches[0].clientY - this.touchStartY) < 20) {
				var diff = e.changedTouches[0].clientX - this.touchStartX;
				if (Math.abs(diff) > 50)
					this.navigate(diff < 0);
			}
		}, { passive: true });
	}

	toggleSpeak() {
		this.speak = !this.speak;
		if (this.speak)
			this.speakText();
		else
			window.speechSynthesis.cancel();
	}

	speakText() {
		clearTimeout(this.speakJob);
		var utterance = new SpeechSynthesisUtterance(this.list[this.index].text);
		utterance.lang = 'de-DE';
		this.speakJob = setTimeout(() => window.speechSynthesis.speak(utterance), 400);
	}

	close() {
		this.cancelImageLoad();
		this.clearMedia();
		this._root.host.addEventListener('transitionend',
			() => this._root.scrollTop = 0, { capture: false, passive: true, once: true });
		this._root.host.style.transform = '';
		window.speechSynthesis.cancel();
		this._root.querySelector('video').pause();
		document.body.style.overflow = '';
	}

	data() {
		return this._root.querySelector('data');
	}

	open(list, index, style) {
		this.cancelImageLoad();
		this.clearMedia();
		this.loading = false;
		var img = this._root.querySelector('imageContainer img');
		img.src = '';
		img.style.display = 'none';
		var video = this._root.querySelector('imageContainer video');
		video.querySelector('source').src = '';
		video.style.display = 'none';
		if (index) {
			for (var i = 0; i < list.length; i++) {
				if (index == list[i].index) {
					this.index = i;
					break;
				}
			}
		}
		if (style)
			this._root.querySelector('style.custom').textContent = style;
		this.list = list;
		this.update(true);
		this._root.host.style.transition = 'all ease-out .4s';
		this._root.host.style.transform = 'scale(1)';
		document.body.style.overflow = 'hidden';
	}

	cancelImageLoad() {
		this.mediaLoadId = (this.mediaLoadId || 0) + 1;
		clearTimeout(this.imageProgressTimer);
		if (this.pendingVideo) {
			this.pendingVideo.remove();
			this.pendingVideo = null;
		}
		if (this.imageLoad) {
			this.imageLoad.onload = null;
			this.imageLoad.onerror = null;
			this.imageLoad = null;
		}
		var container = this._root.querySelector('imageContainer');
		container.classList.remove('loading');
		container.querySelector('progress-bar').close();
		container.querySelector('load-error').hidden = true;
	}

	clearMedia() {
		(this.mediaUrls || []).forEach(url => URL.revokeObjectURL(url));
		this.mediaUrls = [];
	}

	navigate(forward) {
		if (this.loading)
			return;
		this.loading = true;
		if (this.list[this.index].src.length > 1) {
			if (forward) {
				var e = this._root.querySelector('nav dot.selected').nextElementSibling;
				if (e) {
					e.click();
					return;
				}
			} else {
				var e = this._root.querySelector('nav dot.selected').previousElementSibling;
				if (e) {
					e.click();
					return;
				}
			}
		}
		this.index = this.index + (forward ? 1 : -1);
		if (this.index >= this.list.length)
			this.index = 0;
		else if (this.index < 0)
			this.index = this.list.length - 1;
		this.update(forward);
	}

	update(forward) {
		var description = this._root.querySelector('description');
		var nav = this._root.querySelector('nav');
		description.addEventListener('transitionend', () => {
			window.speechSynthesis.cancel();
			description.previousSibling.classList.remove('next');
			description.remove();
			nav.textContent = '';
			if (this.list[this.index].src.length > 1) {
				for (var i = 0; i < this.list[this.index].src.length; i++) {
					var dot = nav.appendChild(document.createElement('dot'));
					dot.innerText = i + 1;
					dot.setAttribute('onclick', 'this.getRootNode().host.updateImage(' + i + ')');
				}
				nav.querySelector('dot').classList.add('selected');
				nav.style.width = (3 * this.list[this.index].src.length) + 'em';
				nav.style.marginLeft = (-1.5 * this.list[this.index].src.length) + 'em';
			}
			this.updateImage(forward ? 0 : this.list[this.index].src.length - 1);
		}, { once: true });
		var next = description.parentElement.insertBefore(document.createElement('description'), description);
		next.classList.add('next');
		next.innerHTML = this.list[this.index].description;
		api.media.observeThumbnails(next);
		setTimeout(() => { description.style.opacity = 0; next.style.opacity = 1; }, 50);
		var position = 0;
		for (var i = 0; i < this.list.length; i++) {
			if (this.index > i)
				position++;
		}
		this._root.querySelector('hint').innerText = (position + 1) + '/' + this.list.length;
		this._root.querySelector('label').innerText = this.list[this.index].label;
	}

	updateImage(index) {
		this.cancelImageLoad();
		var imageData = this.list[this.index].src[index];
		if (!imageData?.id) {
			this.loading = false;
			return;
		}
		var loadId = this.mediaLoadId;
		var imageContainer = this._root.querySelector('imageContainer');
		var progress = imageContainer.querySelector('progress-bar');
		this.imageProgressTimer = setTimeout(() => progress.open(), 400);
		api.media.load(imageData.id, false).then(src => {
			if (loadId !== this.mediaLoadId) {
				URL.revokeObjectURL(src);
				return;
			}
			this.mediaUrls.push(src);
			this.updateLoadedImage(index, imageData, src);
		}).catch(error => {
			if (loadId !== this.mediaLoadId)
				return;
			console.error(error);
			clearTimeout(this.imageProgressTimer);
			progress.close();
			imageContainer.querySelector('load-error').hidden = false;
			this.loading = false;
		});
	}

	updateLoadedImage(index, imageData, src) {
		var data = this._root.querySelector('data');
		var nav = data.querySelector('nav');
		var imageContainer = data.querySelector('imageContainer');
		imageContainer.querySelector('load-error').textContent = '';
		imageContainer.querySelector('load-error').hidden = true;
		var img = imageContainer.querySelector('img');
		var video = imageContainer.querySelector('video');
		video.pause();
		if (src) {
			var selectDot = () => {
				if (nav.querySelector('dot')) {
					nav.querySelector('dot.selected').classList.remove('selected');
					nav.querySelectorAll('dot')[index].classList.add('selected');
				}
			};
			var current = video.style.display == 'none' ? img : video;
			if (imageData.mediaType?.startsWith('video/')) {
				var loadId = this.mediaLoadId;
				var next = video.parentElement.insertBefore(document.createElement('video'), imageContainer.querySelector('progress-bar'));
				this.pendingVideo = next;
				next.controls = true;
				next.setAttribute('playsinline', true);
				next.classList.add('next');
				var source = next.appendChild(document.createElement('source'));
				var fail = () => {
					if (loadId !== this.mediaLoadId || this.pendingVideo !== next)
						return;
					clearTimeout(this.imageProgressTimer);
					imageContainer.querySelector('progress-bar').close();
					imageContainer.querySelector('load-error').textContent = 'Das Video konnte nicht geladen werden.';
					imageContainer.querySelector('load-error').hidden = false;
					this.pendingVideo = null;
					next.remove();
					this.loading = false;
				};
				next.addEventListener('error', fail);
				source.addEventListener('error', fail);
				next.addEventListener('loadedmetadata', () => {
					if (loadId !== this.mediaLoadId || this.pendingVideo !== next)
						return;
					clearTimeout(this.imageProgressTimer);
					imageContainer.querySelector('progress-bar').close();
					img.src = '';
					img.style.display = 'none';
					video.remove();
					next.classList.remove('next');
					this.pendingVideo = null;
					selectDot();
					this.loading = false;
					imageContainer.style.height = (next.videoHeight * data.offsetWidth / next.videoWidth) + 'px';
					if (this.speak && this.list[this.index].text)
						next.addEventListener('ended', () => this.speakText());
					next.play().catch(error => console.warn('Video konnte nicht automatisch gestartet werden:', error));
				}, { once: true });
				source.src = src;
				next.load();
			} else {
				if (imageData?.width > 0 && imageData?.height > 0) {
					imageContainer.style.height = (imageData.height * data.offsetWidth / imageData.width) + 'px';
					imageContainer.classList.add('loading');
				} else if (!imageContainer.offsetHeight)
					imageContainer.style.height = '12em';
				var progress = imageContainer.querySelector('progress-bar');
				if (current.src?.startsWith('blob:') || current.querySelector('source')?.src)
					setTimeout(() => current.style.opacity = 0, 50);
				var image = this.imageLoad = new Image();
				image.onload = () => {
					clearTimeout(this.imageProgressTimer);
					this.imageLoad = null;
					progress.close();
					imageContainer.style.height = (image.height * data.offsetWidth / image.width) + 'px';
					imageContainer.classList.remove('loading');
					var next = img.parentElement.insertBefore(image, video);
					next.classList.add('next');
					selectDot();
					if (!current.src?.startsWith('blob:') && !current.querySelector('source')?.src) {
						next.style.opacity = 0;
						setTimeout(() => next.style.opacity = 1, 50);
					}
					next.classList.remove('next');
					next.previousSibling.remove();
					video.querySelector('source').src = '';
					video.style.display = 'none';
					this.loading = false;
					if (this.speak)
						this.speakText();
				};
				image.onerror = () => {
					clearTimeout(this.imageProgressTimer);
					this.imageLoad = null;
					progress.close();
					imageContainer.classList.remove('loading');
					imageContainer.querySelector('load-error').textContent = 'Das Bild konnte nicht geladen werden.';
					imageContainer.querySelector('load-error').hidden = false;
					this.loading = false;
				};
				image.src = src;
			}
		} else {
			imageContainer.style.height = 0;
			this.loading = false;
		}
	}
}
