import JSEncrypt from 'jsencrypt';

export { api };

class api {
	static serverUrl = '{placeholderServer}';
	static url = api.serverUrl + '/rest/api/';
	static clients = {};
	static user;
	static tempAccessToken;
	static progressbar = false;

	static media = {
		generation: 0,
		thumbnails: [],
		thumbnailUrls: new Map(),
		thumbnailRequests: new Map(),
		thumbnailObserver: null,
		observedThumbnails: new WeakSet(),

		load(id, thumbnail) {
			return new Promise((resolve, reject) => {
				var shared = !!api.tempAccessToken;
				if (!shared && !api.user?.id) {
					reject(new Error('Für den Medienabruf ist eine Anmeldung erforderlich.'));
					return;
				}
				api.ajax({
					url: 'event/media/' + (shared ? 'shared/' : '') + id + '/' + (thumbnail ? 'thumbnail' : 'original'),
					responseType: 'blob',
					noProgressBar: true,
					noErrorTicket: true,
					accessToken: shared ? api.tempAccessToken : null,
					success: blob => resolve(URL.createObjectURL(blob)),
					error: xhr => reject(new Error('Medium ' + id + ' konnte nicht geladen werden: ' + xhr.status))
				});
			});
		},

		async prepareThumbnails(generation) {
			if (generation !== api.media.generation)
				return false;
			api.media.thumbnailObserver?.disconnect();
			api.media.thumbnails.forEach(url => URL.revokeObjectURL(url));
			api.media.thumbnails = [];
			api.media.thumbnailUrls.clear();
			api.media.thumbnailRequests.clear();
			api.media.thumbnailObserver = null;
			api.media.observedThumbnails = new WeakSet();
			return true;
		},

		observeThumbnails(root) {
			var images = root.querySelectorAll('img[data-thumbnail-id]');
			var load = image => {
				var id = image.getAttribute('data-thumbnail-id');
				var url = api.media.thumbnailUrls.get(id);
				if (url) {
					image.src = url;
					return;
				}
				var request = api.media.thumbnailRequests.get(id);
				if (!request) {
					var generation = api.media.generation;
					request = api.media.load(id, true).then(url => {
						if (generation !== api.media.generation) {
							URL.revokeObjectURL(url);
							return null;
						}
						api.media.thumbnails.push(url);
						api.media.thumbnailUrls.set(id, url);
						return url;
					}).catch(error => {
						console.error(error);
						return null;
					}).finally(() => {
						if (api.media.thumbnailRequests.get(id) === request)
							api.media.thumbnailRequests.delete(id);
					});
					api.media.thumbnailRequests.set(id, request);
				}
				request.then(url => {
					if (url)
						image.src = url;
				});
			};
			if (typeof IntersectionObserver == 'undefined') {
				images.forEach(load);
				return;
			}
			if (!api.media.thumbnailObserver)
				api.media.thumbnailObserver = new IntersectionObserver(entries => {
					entries.forEach(entry => {
						if (entry.isIntersecting) {
							api.media.thumbnailObserver.unobserve(entry.target);
							load(entry.target);
						}
					});
				});
			images.forEach(image => {
				if (!api.media.observedThumbnails.has(image) && !image.src) {
					api.media.observedThumbnails.add(image);
					api.media.thumbnailObserver.observe(image);
				}
			});
		},

		clear() {
			api.media.generation++;
			api.media.thumbnailObserver?.disconnect();
			api.media.thumbnails.forEach(url => URL.revokeObjectURL(url));
			api.media.thumbnails = [];
			api.media.thumbnailUrls.clear();
			api.media.thumbnailRequests.clear();
			api.media.thumbnailObserver = null;
			api.media.observedThumbnails = new WeakSet();
		}
	};

	static authentication = {
		getLogin(email, password, refreshToken, success) {
			api.user = { id: 0, password: password };
			document.querySelector('element.login error').innerText = '';
			api.ajax({
				url: 'authentication/login?email=' + encodeURIComponent(Encryption.encPUB(email)),
				error(response) {
					api.user = null;
					document.querySelector('element.login error').innerText = response.responseText;
				},
				success(contact) {
					if (contact) {
						api.user = contact;
						api.user.password = password;
						for (var i = 0; i < contact.clients.length; i++)
							api.clients[contact.clients[i].id] = contact.clients[i];
						if (refreshToken && contact.currentClient)
							api.authentication.putToken(() => success(true));
						else
							success(true);
					} else
						document.querySelector('element.login error').innerText = 'Login fehlgeschlagen';
				}
			});
		},

		getToken(success) {
			var token = window.localStorage && window.localStorage.getItem('login');
			if (token) {
				api.user = { id: 0 };
				api.ajax({
					url: 'authentication/token?token=' + encodeURIComponent(Encryption.encPUB(token)) + '&publicKey=' + encodeURIComponent(Encryption.jsEncrypt.getPublicKeyB64()),
					error: success,
					success(contact) {
						if (contact) {
							contact.password = Encryption.jsEncrypt.decrypt(contact.password);
							api.user = contact;
							for (var i = 0; i < api.user.clients.length; i++)
								api.clients[api.user.clients[i].id] = api.user.clients[i];
							if (contact.currentClient)
								api.authentication.putToken(success);
							else
								success(true);
						} else {
							window.localStorage.removeItem('login');
							success();
						}
					}
				});
			} else
				success();
		},

		putToken(success) {
			api.ajax({
				url: 'authentication/token?publicKey=' + encodeURIComponent(Encryption.jsEncrypt.getPublicKeyB64()),
				method: 'PUT',
				error: success,
				success: response => {
					if (response) {
						api.authentication.deleteToken();
						window.localStorage.setItem('login', Encryption.jsEncrypt.decrypt(response));
						success(true);
					} else
						success();
				}
			});
		},

		getClient(success) {
			api.ajax({
				url: 'authentication/client/' + api.tempAccessToken,
				success: success
			});
		},

		getEmail(success) {
			api.ajax({
				url: 'authentication/email/' + api.tempAccessToken,
				success: success
			});
		},

		getVerify(email, success) {
			if (!api.user)
				api.user = { id: 0 };
			api.ajax({
				url: 'authentication/verify?email=' + encodeURIComponent(Encryption.encPUB(email)),
				success: success
			});
		},

		postVerify(token, password, success, error) {
			api.user = { id: 0 };
			var x = 0;
			for (var i = 0; i < token.length; i++) {
				x += token.charCodeAt(i);
				if (x > 99999999)
					break;
			}
			var s2 = '' + x;
			s2 += token.substring(1, 11 - s2.length);
			api.ajax({
				url: 'authentication/verify?token=' + encodeURIComponent(Encryption.encPUB(token.substring(0, 10) + s2 + token.substring(10))) + '&password=' + encodeURIComponent(Encryption.encPUB(password)),
				method: 'POST',
				success: success,
				error: error,
				noErrorTicket: true
			});
		},

		postCreate(contact, success) {
			api.user = { id: 0 };
			api.ajax({
				url: 'authentication/create',
				method: 'POST',
				body: contact,
				success: success
			});
		},

		deleteToken() {
			var token = window.localStorage && window.localStorage.getItem('login');
			if (token)
				api.ajax({
					url: 'authentication/token?token=' + encodeURIComponent(Encryption.encPUB(token)),
					method: 'DELETE'
				});
		}
	}

	static event = {
		getHashtags(success) {
			api.ajax({ url: 'event/hashtags', success: success });
		},
		get(id, success) {
			api.ajax({
				url: 'event/' + id,
				success: success
			});
		},

		delete(id, success) {
			api.ajax({
				url: 'event/' + id,
				method: 'DELETE',
				success: success
			});
		},

		getContact(contactId, success) {
			api.ajax({
				url: 'event/contact/' + contactId,
				success: success
			});
		},

		getList(success) {
			if (api.tempAccessToken)
				api.user = { id: 0 };
			api.media.clear();
			var generation = api.media.generation;
			api.ajax({
				url: 'event/list' + (api.tempAccessToken ? '/' + api.tempAccessToken : ''),
				success: async events => {
					if (generation === api.media.generation && await api.media.prepareThumbnails(generation))
						success(events);
				}
			});
		},

		getLinkList(success) {
			api.ajax({
				url: 'event/link/list',
				success: success
			});
		},

		getEmailList(success) {
			api.ajax({
				url: 'event/email/list',
				success: success
			});
		},

		patch(event, success) {
			api.ajax({
				url: 'event',
				method: 'PATCH',
				body: event,
				success: success
			});
		},

		post(event, success) {
			api.ajax({
				url: 'event',
				method: 'POST',
				body: event,
				success: success,
				noProgressBar: true
			});
		},

		postExists(event, success) {
			api.ajax({
				url: 'event/exists',
				method: 'POST',
				body: event,
				success: success,
				noProgressBar: true
			});
		},

		deleteImage(eventImageId, success) {
			api.ajax({
				url: 'event/image/' + eventImageId,
				method: 'DELETE',
				success: success
			});
		},

		postImage(id, type, data, progressbar, success) {
			api.ajax({
				url: 'event/image/' + id + '/' + type,
				method: 'POST',
				body: data,
				success: success,
				noProgressBar: !progressbar
			});
		},

		putRating(id, rating, success) {
			api.ajax({
				url: 'event/rating/' + id + '/' + rating,
				method: 'PUT',
				success: success
			});
		},

		postFeedback(eventId, feedback, success) {
			api.ajax({
				url: 'event/feedback/' + eventId,
				method: 'POST',
				body: feedback,
				success: success
			});
		},

		putFeedback(eventFeedbackId, feedback, success) {
			api.ajax({
				url: 'event/feedback/' + eventFeedbackId,
				method: 'PUT',
				body: feedback,
				success: success
			});
		},

		deleteFeedback(eventFeedbackId, success) {
			api.ajax({
				url: 'event/feedback/' + eventFeedbackId,
				method: 'DELETE',
				success: success
			});
		},

		postEmail(eventIds, emails, success) {
			var formData = new FormData();
			formData.append('ids', eventIds);
			formData.append('emails', emails);
			api.ajax({
				url: 'event/email',
				method: 'POST',
				body: formData,
				success: success
			});
		},

		postPdf(eventIds, success) {
			api.ajax({
				url: 'event/pdf',
				method: 'POST',
				body: eventIds,
				success: success
			});
		},

		postPdfExport(eventIds, success) {
			api.ajax({
				url: 'event/pdf',
				method: 'POST',
				body: eventIds,
				responseType: 'blob',
				success(blob) {
					// Erstelle einen Download-Link und starte den Download
					const url = window.URL.createObjectURL(blob);
					const link = document.createElement('a');
					link.href = url;
					link.download = `diary-export-${new Date().toISOString().split('T')[0]}.pdf`;
					document.body.appendChild(link);
					link.click();
					document.body.removeChild(link);
					window.URL.revokeObjectURL(url);

					if (success) {
						success();
					}
				}
			});
		}
	}

	static chat = {
		getMessages(success) {
			api.ajax({
				url: 'chat/messages',
				success: success
			});
		},

		postMessage(text, success, error) {
			var formData = new FormData();
			formData.append('text', text);
			api.ajax({
				url: 'chat/messages',
				method: 'POST',
				body: formData,
				success: success,
				error: error
			});
		},

		deleteMessage(id, success, error) {
			api.ajax({
				url: 'chat/messages/' + id,
				method: 'DELETE',
				success: success,
				error: error
			});
		},

		postMessageStream(text, onChunk, success, error) {
			if (!api.user?.id && api.user?.id != 0)
				return;
			var formData = new FormData();
			formData.append('text', text);
			var xhr = new XMLHttpRequest();
			var pending = '';
			var received = 0;
			var completed = false;
			var finished = false;
			var dispatch = frame => {
				var eventName = 'message';
				var data = [];
				frame.split(/\r?\n/).forEach(line => {
					if (line.startsWith('event:'))
						eventName = line.substring(6).trim();
					else if (line.startsWith('data:'))
						data.push(line.substring(5));
				});
				if (eventName == 'done')
					completed = true;
				else if (data.length)
					onChunk(data.join('\n'));
			};
			var consume = final => {
				pending += xhr.responseText.substring(received);
				received = xhr.responseText.length;
				var separator;
				while ((separator = pending.search(/\r?\n\r?\n/)) >= 0) {
					var frame = pending.substring(0, separator);
					pending = pending.substring(separator).replace(/^\r?\n\r?\n/, '');
					dispatch(frame);
				}
				if (final && pending.trim()) {
					dispatch(pending);
					pending = '';
				}
			};
			var fail = message => {
				if (finished)
					return;
				finished = true;
				xhr.streamError = message;
				error(xhr);
			};
			xhr.open('POST', api.url + 'chat/messages/stream', true);
			xhr.setRequestHeader('Accept', 'text/event-stream');
			var d = new Date();
			var salt = ('' + (d.getTime() + d.getTimezoneOffset() * 60 * 1000) + Math.random()).replace(/[01]\./, '.');
			xhr.setRequestHeader('contactId', api.user.id);
			xhr.setRequestHeader('salt', salt);
			xhr.setRequestHeader('password', Encryption.hash(api.user.password + salt + api.user.id));
			xhr.setRequestHeader('clientId', api.user.currentClient?.id);
			xhr.onprogress = () => {
				if (xhr.status >= 200 && xhr.status < 300)
					consume(false);
			};
			xhr.onreadystatechange = () => {
				if (xhr.readyState != 4 || finished)
					return;
				if (xhr.status >= 200 && xhr.status < 300) {
					consume(true);
					if (completed) {
						finished = true;
						success();
					} else
						fail('Die Antwort wurde unterbrochen.');
				} else
					fail(xhr.responseText || 'Die Antwort konnte nicht erstellt werden.');
			};
			xhr.onerror = () => fail('Die Verbindung wurde unterbrochen.');
			xhr.send(formData);
		}
	}

	static push = {
		registerToken(token) {
			api.ajax({
				url: 'push/register',
				method: 'POST',
				body: { token: token }
			});
		},

		unregisterToken(token) {
			api.ajax({
				url: 'push/unregister',
				method: 'POST',
				body: { token: token }
			});
		}
	}

	static location = {
		getAddress(latitude, longitude, success) {
			api.ajax({
				url: 'location/address?longitude=' + longitude + '&latitude=' + latitude,
				success: success
			});
		},

		getList(success) {
			api.ajax({
				url: 'location/list',
				success: success
			});
		},

		put(location, success) {
			api.ajax({
				url: 'location/' + location.id,
				method: 'PUT',
				body: location,
				success: success
			});
		}
	}

	static contact = {
		get(id, success) {
			api.ajax({
				url: 'contact/' + id,
				success: success
			});
		},

		getList(success) {
			api.ajax({
				url: 'contact/list',
				success: success
			});
		},

		patch(contact, success) {
			api.ajax({
				url: 'contact',
				method: 'PATCH',
				body: contact,
				success: success
			});
		},

		postEvent(contactId, eventId, success) {
			api.ajax({
				url: 'contact/event/' + contactId + '/' + eventId,
				method: 'POST',
				success: success
			});
		},

		delete(success) {
			api.ajax({
				url: 'contact',
				method: 'DELETE',
				success: success
			});
		},

		remove(id, success) {
			api.ajax({
				url: 'contact/' + id,
				method: 'DELETE',
				success: success
			});
		},

		deleteEvent(id, success) {
			api.ajax({
				url: 'contact/event/' + id,
				method: 'DELETE',
				success: success
			});
		}
	}

	static activateProgressbar() {
		setTimeout(() => api.progressbar = true, 200);
	}

	static logoff() {
		api.media.clear();
		api.user = null;
		api.clients = {};
		api.tempAccessToken = null;
	}

	static ajax(param) {
		if (!api.user?.id && api.user?.id != 0)
			return;
		if (!param.method)
			param.method = 'GET';
		var xhr = new XMLHttpRequest();

		// Set responseType if specified (e.g., 'blob' for PDF downloads)
		if (param.responseType) {
			xhr.responseType = param.responseType;
		}

		xhr.onreadystatechange = function () {
			if (xhr.readyState == 4) {
				if (!param.noProgressBar && api.progressbar)
					document.dispatchEvent(new CustomEvent('progressbar'));
				if (xhr.status >= 200 && xhr.status < 300) {
					if (param.success) {
						var response = param.responseType === 'blob' ? xhr.response : xhr.responseText;
						if (!param.responseType || param.responseType !== 'blob') {
							if (response && (response.indexOf('{') === 0 || response.indexOf('[') === 0)) {
								try {
									response = JSON.parse(xhr.responseText)
								} catch (e) {
								}
							}
						}
						param.success(response);
					}
				} else {
					if (api.user?.id == 0 && !param.accessToken)
						api.user = null;
					if (xhr.status < 500 && !param.noErrorTicket) {
						var xhrError = new XMLHttpRequest();
						xhrError.open('POST', api.url + 'ticket', true);
						xhrError.setRequestHeader('Content-Type', 'application/json');
						xhrError.send(JSON.stringify({ note: param.method + ' ' + param.url + ' -> ' + xhr.status + ' ' + xhr.responseURL + '\n' + xhr.response }));
					}
					document.dispatchEvent(new CustomEvent('progressbar'));
					if (param.error) {
						xhr.param = param;
						param.error(xhr);
					} else {
						let errorMsg = (xhr.responseType === '' || xhr.responseType === 'text') && xhr.responseText ? xhr.responseText : 'Ein Fehler ist aufgetreten, versuche es bitte später nochmal.';
						document.dispatchEvent(new CustomEvent('popup', { detail: { body: errorMsg } }));
					}
				}
			}
		};
		xhr.open(param.method, api.url + param.url, true);
		if (param.accessToken)
			xhr.setRequestHeader('accessToken', param.accessToken);
		else if (api.user?.id || api.user?.id == 0) {
			var d = new Date();
			var salt = ('' + (d.getTime() + d.getTimezoneOffset() * 60 * 1000) + Math.random()).replace(/[01]\./, '.');
			xhr.setRequestHeader('contactId', api.user.id);
			xhr.setRequestHeader('salt', salt);
			xhr.setRequestHeader('password', Encryption.hash(api.user.password + salt + api.user.id));
			if (api.user.currentClient?.id)
				xhr.setRequestHeader('clientId', api.user.currentClient.id);
		}
		if (typeof param.body == 'string')
			xhr.setRequestHeader('Content-Type', 'application/x-www-form-urlencoded');
		else if (param.body && !(param.body instanceof FormData)) {
			xhr.setRequestHeader('Content-Type', 'application/json');
			param.body = JSON.stringify(param.body);
		}
		if (!param.noProgressBar && api.progressbar)
			setTimeout(function () { if (xhr.readyState != 4) document.dispatchEvent(new CustomEvent('progressbar', { detail: { type: 'open' } })) }, 100);
		xhr.send(param.body);
	}
}

class Encryption {
	static jsEncrypt = new JSEncrypt();
	static encPUB(s) {
		var enc = new JSEncrypt();
		enc.setPublicKey('MIICIjANBgkqhkiG9w0BAQEFAAOCAg8AMIICCgKCAgEAih4+Co9A7+3Hm6aUAHAG0LMjHgQ9ZxT+twg6aNtpg5fJvIApYAufImV5i/Tbv57M/Bmwj4kloONv4WaeUlbx4Vy0SVdPl2fpwTY/DhaS5DIiq3VYWQqjT/MHtMNBqX7tRHHZTBJzKEvKHig0sn2rdEMrZLcBErwbWPZpLz7RWFTbjkmAzxEbTKKGBSpqGO/l4xjZIVSrjKdBOtEdB8+Tw3lwNs2eGrx13rJCPY9VLocErw5CEgqdpgYXWmGOTsfqZjTODmavopTpupI7FMG3UG0Re8YE3Eju9aSsvTyjoBGoe9Gel/dTsZJeckTt5gTPiLr7khzFlZ7MVO75n4PnT4Gsc4YCBMQPlcJ4lv5JdfjwK+JTM/ZnSAezez3TzBz9SuSPck5vpEi6ug1LkUVOmjIXJBkwuGb7eYbRUG/1cj/7boCIZa8cNg2Ired2LKn2DVfurC1LH1U4p/oZGkGP3hd0aA6GD+2PJGZL9qhOSf1Bwuj+QFnHNhil2BV5Zou73KJ1ebCBmG77jkqtk02EMxFM6zPP4ViYmoMcxrSpG12fBWMJDdXaM9aEP0nkd62X7VOi3pHHEOaNnYe1AKV2u/IPApUyWnnrQJXzVag5wHcR1kDDd4G9nzccH1QyxBTJEuEoMYbsGQUyTYsOoSL0SvvOQAf/ukBCRAh90WgTkjsCAwEAAQ==');
		return enc.encrypt(s);
	}
	static hash(s) {
		return sha256.rstr2hex(sha256.rstr_sha256(sha256.str2rstr_utf8(s)))
	}
}

class sha256 {
	static str2rstr_utf8(input) {
		var output = '';
		var i = -1;
		var x, y;

		while (++i < input.length) {
			/* Decode utf-16 surrogate pairs */
			x = input.charCodeAt(i);
			y = i + 1 < input.length ? input.charCodeAt(i + 1) : 0;
			if (0xD800 <= x && x <= 0xDBFF && 0xDC00 <= y && y <= 0xDFFF) {
				x = 0x10000 + ((x & 0x03FF) << 10) + (y & 0x03FF);
				i++;
			}

			/* Encode output as utf-8 */
			if (x <= 0x7F)
				output += String.fromCharCode(x);
			else if (x <= 0x7FF)
				output += String.fromCharCode(0xC0 | ((x >>> 6) & 0x1F),
					0x80 | (x & 0x3F));
			else if (x <= 0xFFFF)
				output += String.fromCharCode(0xE0 | ((x >>> 12) & 0x0F),
					0x80 | ((x >>> 6) & 0x3F),
					0x80 | (x & 0x3F));
			else if (x <= 0x1FFFFF)
				output += String.fromCharCode(0xF0 | ((x >>> 18) & 0x07),
					0x80 | ((x >>> 12) & 0x3F),
					0x80 | ((x >>> 6) & 0x3F),
					0x80 | (x & 0x3F));
		}
		return output;
	}
	static rstr_sha256(s) {
		var output = '';
		var input = sha256.binb_sha256(sha256.rstr2binb(s), s.length * 8);
		for (var i = 0; i < input.length * 32; i += 8)
			output += String.fromCharCode((input[i >> 5] >>> (24 - i % 32)) & 0xFF);
		return output;
	}
	static rstr2hex(input) {
		var hex_tab = '0123456789abcdef';
		var output = '';
		var x;
		for (var i = 0; i < input.length; i++) {
			x = input.charCodeAt(i);
			output += hex_tab.charAt((x >>> 4) & 0x0F)
				+ hex_tab.charAt(x & 0x0F);
		}
		return output;
	}
	static rstr2binb(input) {
		var output = Array(input.length >> 2);
		for (var i = 0; i < output.length; i++)
			output[i] = 0;
		for (var i = 0; i < input.length * 8; i += 8)
			output[i >> 5] |= (input.charCodeAt(i / 8) & 0xFF) << (24 - i % 32);
		return output;
	}
	static binb_sha256(m, l) {
		var HASH = new Array(1779033703, -1150833019, 1013904242, -1521486534,
			1359893119, -1694144372, 528734635, 1541459225);
		var W = new Array(64);
		var a, b, c, d, e, f, g, h;
		var i, j, T1, T2;
		m[l >> 5] |= 0x80 << (24 - l % 32);
		m[((l + 64 >> 9) << 4) + 15] = l;
		for (i = 0; i < m.length; i += 16) {
			a = HASH[0];
			b = HASH[1];
			c = HASH[2];
			d = HASH[3];
			e = HASH[4];
			f = HASH[5];
			g = HASH[6];
			h = HASH[7];
			for (j = 0; j < 64; j++) {
				if (j < 16)
					W[j] = m[j + i];
				else
					W[j] = sha256.safe_add(sha256.safe_add(sha256.safe_add(sha256.sha256_Gamma1256(W[j - 2]), W[j - 7]), sha256.sha256_Gamma0256(W[j - 15])), W[j - 16]);
				T1 = sha256.safe_add(sha256.safe_add(sha256.safe_add(sha256.safe_add(h, sha256.sha256_Sigma1256(e)), sha256.sha256_Ch(e, f, g)), sha256.sha256_K[j]), W[j]);
				T2 = sha256.safe_add(sha256.sha256_Sigma0256(a), sha256.sha256_Maj(a, b, c));
				h = g;
				g = f;
				f = e;
				e = sha256.safe_add(d, T1);
				d = c;
				c = b;
				b = a;
				a = sha256.safe_add(T1, T2);
			}
			HASH[0] = sha256.safe_add(a, HASH[0]);
			HASH[1] = sha256.safe_add(b, HASH[1]);
			HASH[2] = sha256.safe_add(c, HASH[2]);
			HASH[3] = sha256.safe_add(d, HASH[3]);
			HASH[4] = sha256.safe_add(e, HASH[4]);
			HASH[5] = sha256.safe_add(f, HASH[5]);
			HASH[6] = sha256.safe_add(g, HASH[6]);
			HASH[7] = sha256.safe_add(h, HASH[7]);
		}
		return HASH;
	}
	static sha256_S(X, n) { return (X >>> n) | (X << (32 - n)); }
	static sha256_R(X, n) { return (X >>> n); }
	static sha256_Gamma0256(x) { return (sha256.sha256_S(x, 7) ^ sha256.sha256_S(x, 18) ^ sha256.sha256_R(x, 3)); }
	static sha256_Gamma1256(x) { return (sha256.sha256_S(x, 17) ^ sha256.sha256_S(x, 19) ^ sha256.sha256_R(x, 10)); }
	static sha256_Ch(x, y, z) { return ((x & y) ^ ((~x) & z)); }
	static sha256_Maj(x, y, z) { return ((x & y) ^ (x & z) ^ (y & z)); }
	static sha256_Sigma0256(x) { return (sha256.sha256_S(x, 2) ^ sha256.sha256_S(x, 13) ^ sha256.sha256_S(x, 22)); }
	static sha256_Sigma1256(x) { return (sha256.sha256_S(x, 6) ^ sha256.sha256_S(x, 11) ^ sha256.sha256_S(x, 25)); }
	static sha256_K = new Array(
		1116352408, 1899447441, -1245643825, -373957723, 961987163, 1508970993,
		-1841331548, -1424204075, -670586216, 310598401, 607225278, 1426881987,
		1925078388, -2132889090, -1680079193, -1046744716, -459576895, -272742522,
		264347078, 604807628, 770255983, 1249150122, 1555081692, 1996064986,
		-1740746414, -1473132947, -1341970488, -1084653625, -958395405, -710438585,
		113926993, 338241895, 666307205, 773529912, 1294757372, 1396182291,
		1695183700, 1986661051, -2117940946, -1838011259, -1564481375, -1474664885,
		-1035236496, -949202525, -778901479, -694614492, -200395387, 275423344,
		430227734, 506948616, 659060556, 883997877, 958139571, 1322822218,
		1537002063, 1747873779, 1955562222, 2024104815, -2067236844, -1933114872,
		-1866530822, -1538233109, -1090935817, -965641998
	);
	static safe_add(x, y) {
		var lsw = (x & 0xFFFF) + (y & 0xFFFF);
		var msw = (x >> 16) + (y >> 16) + (lsw >> 16);
		return (msw << 16) | (lsw & 0xFFFF);
	}
}
