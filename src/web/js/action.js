import { api } from './api';
import { dialog } from './dialog';
import { DialogPopup } from './element/DialogPopup';
import { InputCheckbox } from './element/InputCheckbox';
import { InputDate } from './element/InputDate';
import { InputImage } from './element/InputImage';
import { InputMap } from './element/InputMap';
import { InputPassword } from './element/InputPassword';
import { InputRating } from './element/InputRating';
import { InputSelection } from './element/InputSelection';
import { InputTextarea } from './element/InputTextarea';
import { ProgressBar } from './element/ProgressBar';
import { ViewCalendar } from './element/ViewCalendar';
import { ViewChat } from './element/ViewChat';
import { ViewImage } from './element/ViewImage';
import { ViewMap } from './element/ViewMap';
import { ViewSearch } from './element/ViewSearch';
import { ViewStatistics } from './element/ViewStatistics';
import { ViewTable } from './element/ViewTable';
import { listener } from './listener';
import { ui } from './ui';

export { action };

class action {
	static resizeTimeout;
	static pushDeviceReady = false;
	static pushRegistrationStarted = false;
	static pushToken;
	static init() {
		action.logoff(true);
		action.resize();
		listener.init();
		document.addEventListener('deviceready', () => {
			action.pushDeviceReady = true;
			action.registerPushDevice();
		}, { once: true });
		if (document.location.search) {
			api.tempAccessToken = new URL(window.location.href).searchParams?.get('access');
			if (api.tempAccessToken)
				document.dispatchEvent(new CustomEvent('event'));
			else {
				var popup = document.createElement('div');
				popup.appendChild(document.createElement('label')).innerText = 'Neues Passwort';
				var field = popup.appendChild(document.createElement('field'));
				var input = field.appendChild(document.createElement('input-password'));
				popup.appendChild(document.createElement('error'));
				input = field.appendChild(document.createElement('input'));
				input.setAttribute('type', 'hidden');
				input.setAttribute('value', document.location.search.substring(1));
				var div = popup.appendChild(document.createElement('div'));
				div.style.textAlign = 'center';
				var button = div.appendChild(document.createElement('button'));
				button.innerText = 'Passwort setzen!';
				button.onclick = action.loginResetPasswordPost;
				document.dispatchEvent(new CustomEvent('popup', { detail: { body: popup } }));
				api.activateProgressbar();
			}
			history.pushState(null, null, window.location.origin);
		} else
			api.authentication.getToken(success => {
				if (success)
					action.loginPost();
				else
					api.activateProgressbar();
			});
		setTimeout(function () { document.querySelector('body>main>container').style.opacity = 1; }, 400);
	}

	static loginPost() {
		if (!api.user.currentClient) {
			api.user = null;
			window.localStorage?.removeItem('login');
			document.querySelector('element.login error').innerText = 'Du bist derzeit keinem Tagebuch zugeordnet.';
			api.activateProgressbar();
			return;
		}
		action.registerPushDevice();
		document.dispatchEvent(new CustomEvent('event'));
		setTimeout(() => {
			if (window.scrollY == 0) {
				window.addEventListener('scrollend', () => document.querySelector('html').classList.add('loggedIn'), { passive: true, once: true });
				document.querySelector('html').scrollTo({ top: document.querySelector('main').getBoundingClientRect().top + document.querySelector('html').scrollTop, behavior: 'smooth' });
			} else
				document.querySelector('html').classList.add('loggedIn');
		}, 50);
	}

	static registerPushDevice() {
		if (!action.pushDeviceReady || window.cordova?.platformId != 'ios' || !api.user?.id || !window.DiaryApns?.register)
			return;
		if (action.pushToken) {
			api.push.registerToken(action.pushToken);
			return;
		}
		if (action.pushRegistrationStarted)
			return;
		action.pushRegistrationStarted = true;
		window.DiaryApns.register(token => {
			action.pushRegistrationStarted = false;
			action.pushToken = token;
			if (api.user?.id)
				api.push.registerToken(token);
		}, error => {
			action.pushRegistrationStarted = false;
			console.warn('APNs registration failed', error);
		});
	}

	static addFeedback(eventId) {
		var note = document.querySelector('view-image').data().querySelector('textarea[name="feedback"]').value;
		if (note)
			api.event.postFeedback(eventId, { note: note }, () => {
				document.querySelector('view-image').data().querySelector('textarea[name="feedback"]').value = '';
				document.dispatchEvent(new CustomEvent('event'));
				var div = document.createElement('div');
				div.innerHTML = listener.listFeedbacks({ eventFeedbacks: [{ createdAt: new Date().toISOString(), note: note, contact: { id: api.user.id } }] });
				document.querySelector('view-image').data().querySelector('description').insertBefore(div.firstChild, document.querySelector('view-image').data().querySelector('separator'));
			});
	}

	static feedbackPut() {
		var note = document.querySelector('dialog-popup').content().querySelector('textarea[name="note"]').value;
		if (note)
			api.event.putFeedback(document.querySelector('dialog-popup').content().querySelector('input[name="id"]').value, { note: note }, () => {
				document.dispatchEvent(new CustomEvent('popup'));
				document.dispatchEvent(new CustomEvent('event'));
			});
	}

	static feedbackDelete() {
		api.event.deleteFeedback(document.querySelector('dialog-popup').content().querySelector('input[name="id"]').value, () => {
			document.dispatchEvent(new CustomEvent('popup'));
			document.dispatchEvent(new CustomEvent('event'));
		});
	}

	static addImage(event) {
		var chooseFile = () => {
			event.contactEvents.push({ contact: { id: api.user.id } });
			var image = document.querySelector('view-image').data().querySelector('input-image');
			image.setSuccess(file => {
				var formData = new FormData();
				formData.append('file', file.file);
				api.event.postImage(event.id, file.type, formData, true,
					() => {
						document.dispatchEvent(new CustomEvent('event'));
						document.dispatchEvent(new CustomEvent('popup'));
					})
			});
			image.click();
		};
		action.addWithParticipation(event, chooseFile, 'Du kannst nur Bilder zu Events hochladen, an denen Du teilgenommen hast.');
	}

	static addRating(event, value) {
		action.addWithParticipation(event, () => api.event.putRating(event.id, value, () => {
			document.dispatchEvent(new CustomEvent('event'));
			document.dispatchEvent(new CustomEvent('popup'));
		}), 'Du kannst nur Events bewerten, an denen Du teilgenommen hast.');
	}

	static addWithParticipation(event, exec, text) {
		if (event.contactEvents) {
			for (var i = 0; i < event.contactEvents.length; i++) {
				if (event.contactEvents[i].contact.id == api.user.id) {
					exec();
					return;
				}
			}
		}
		var popup = document.createElement('div');
		popup.style.textAlign = 'center';
		popup.appendChild(document.createTextNode(text + ' Hast Du an dem Event teilgenommen?'));
		popup.appendChild(document.createElement('br'));
		popup.appendChild(document.createElement('br'));
		var button = popup.appendChild(document.createElement('button'));
		button.innerText = 'Ja';
		button.onclick = () => api.contact.postEvent(api.user.id, event.id, exec);
		button = popup.appendChild(document.createElement('button'));
		button.innerText = 'Nein';
		button.onclick = () => document.dispatchEvent(new CustomEvent('popup'));
		document.dispatchEvent(new CustomEvent('popup', { detail: { body: popup } }));
	}

	static login() {
		var email = document.querySelector('element.login input');
		var password = document.querySelector('element.login input-password');
		if (email.value?.indexOf('@') < 1)
			document.querySelector('element.login error').innerText = 'Gib bitte Deine Email ein.';
		else if (!password.value)
			document.querySelector('element.login error').innerText = 'Ein Passwort wird benötigt.';
		else
			api.authentication.getLogin(email.value, password.value, document.querySelector('element.login input-checkbox[name="login"]').getAttribute('checked') == 'true', success => {
				if (success)
					action.loginPost();
			});
	}

	static loginResetPassword() {
		var email = document.querySelector('element.login input[name="email"]').value;
		if (email.indexOf('@') < 1)
			document.querySelector('element.login error').innerText = 'Gib bitte Deine Email ein.';
		else
			api.authentication.getVerify(email, e => {
				if (e == 'ok') {
					document.querySelector('element.login input').value = '';
					document.querySelector('element.login input-password').reset();
					document.dispatchEvent(new CustomEvent('popup', { detail: { body: 'Eine Email wurde Dir zugesendet. Klicke auf den Link in der Email, um Dein Passwort neu zu setzen.' } }));
				} else
					document.querySelector('element.login error').innerText = e;
			});
	}

	static loginResetPasswordPost() {
		var popup = document.querySelector('dialog-popup').content();
		var password = popup.querySelector('input-password').value || '';
		if (password.length > 5)
			api.authentication.postVerify(popup.querySelector('input[type="hidden"]').value,
				password, contact => {
					api.user = contact;
					api.user.password = password;
					api.clients = {};
					for (var i = 0; i < contact.clients.length; i++)
						api.clients[contact.clients[i].id] = contact.clients[i];
					document.dispatchEvent(new CustomEvent('popup'));
					action.loginPost();
				},
				xhr => popup.querySelector('error').innerText = xhr.responseText || 'Das Passwort konnte nicht gesetzt werden.');
		else
			popup.querySelector('error').innerText = 'Das Passwort muss mindestens 6 Zeichen lang sein.';
	}

	static loginVerify(contact) {
		api.contact.patch(contact, () => {
			api.authentication.getVerify(contact.email, e => {
				if (e == 'ok') {
					document.querySelector('user view-table').table().querySelector('td[contact*="\\"id\\":' + contact.id + ',"]').innerText = '...';
					document.dispatchEvent(new CustomEvent('popup', { detail: { body: 'Eine Email wurde gesendet. Nach dem Klick auf den Link in der Email ist der Benutzer verifiziert.' } }));
				} else
					document.querySelector('element.login error').innerText = e;
			});
		});

	}

	static loginDemo() {
		document.querySelector('element.login input').value = 'aaron@diary.cafe';
		document.querySelector('element.login input-password').value = 'Test1234';
		document.querySelector('element.login input-checkbox').setAttribute('checked', 'false');
		setTimeout(action.login, 500);
	}

	static createClient() {
		var blogname = document.querySelector('element.login input[name="clientName"]');
		var name = document.querySelector('element.login input[name="contactName"]');
		var email = document.querySelector('element.login input[name="contactEmail"]');
		var legalCheck = document.querySelector('element.login input-checkbox[name="legal"]');
		var colorError = 'rgba(255, 0, 0, 0.4)';
		blogname.style.backgroundColor = '';
		name.style.backgroundColor = '';
		email.style.backgroundColor = '';
		legalCheck.style.color = '';
		var contact = {
			name: name.value,
			email: email.value,
			clients: [
				{
					name: blogname.value
				}
			]
		};
		var error = '';
		if (!contact.clients[0].name) {
			blogname.style.backgroundColor = colorError;
			error += '<li>Gib den Namen Deines Tagebuchs ein.</li>';
		}
		if (!contact.name) {
			name.style.backgroundColor = colorError;
			error += '<li>Gib bitte Deinen Namen ein.</li>';
		}
		if (contact.email?.indexOf('@') < 1) {
			email.style.backgroundColor = colorError;
			error += '<li>Gib bitte Deine Email ein.</li>';
		}
		if (legalCheck.getAttribute('checked') != 'true') {
			legalCheck.style.color = 'red';
			error += '<li>Akzeptiere unsere ABGs.</li>';
		}
		if (error)
			document.querySelector('element.login error.createClient').innerHTML = '<ul>' + error + '</ul>';
		else
			api.authentication.postCreate(contact, () => {
				document.querySelectorAll('element.login [i="create"]').forEach(e => e.value = '');
				document.querySelector('element.login input-checkbox[name="legal"]').setAttribute('checked', 'false');
				document.dispatchEvent(new CustomEvent('popup', { detail: { body: 'Lieben Dank für Deine Registrierung, eine Email wurde Dir zugesendet. Bestätige diese, um in Deine neue Gruppe zu gelangen.' } }));
			});
	}

	static logoff(preserveLogin) {
		if (api.tempAccessToken) {
			api.authentication.getEmail(email => {
				document.dispatchEvent(new CustomEvent('popup', {
					detail: {
						body: '<div style="text-align: center;">Möchtest Du Dein eigenes Tagebuch erstellen?<br/><br/><button onclick="action.prefillRegistraation(&quot;' + email + '&quot;)">Ja</button></div>'
					}
				}));
				api.tempAccessToken = null;
				action.logoff(true);
			});
			return;
		}
		if (!preserveLogin) {
			api.authentication.deleteToken();
			if (window.localStorage)
				window.localStorage.removeItem('login');
		}
		api.logoff();
		document.querySelectorAll('event view-table, user view-table').forEach(e => {
			if (e.table().querySelector('tbody'))
				e.table().querySelector('tbody').textContent = '';
		});
		document.querySelector('body navigation').classList.remove('loggedIn');
		document.querySelector('element view-map').setLocations(null);
		document.querySelector('element.event').style.opacity = '';
		document.querySelector('element.login').style.display = '';
		document.querySelector('body navigation [name="clientName"]').innerText = '';
		document.querySelectorAll('body navigation button[data-type="loggedIn"]').forEach(e => e.classList.remove('visible'));
		document.querySelectorAll('body navigation button[data-type="loggedInAuthor"]').forEach(e => e.classList.remove('visible'));
		document.querySelectorAll('body navigation button[data-type="loggedOut"]').forEach(e => e.classList.add('visible'));
		document.dispatchEvent(new CustomEvent('popup'));
		ui.navigate();
		document.querySelector('html').classList.remove('loggedIn');
	}

	static prefillRegistraation(email) {
		if (email) {
			var s = email.substring(0, email.indexOf('@')).replace(/[.\-_]/g, ' ').split(' '), name = '';
			for (var i = 0; i < s.length; i++)
				if (s[i])
					name += s[i][0].toUpperCase() + s[i].slice(1) + ' ';
			name = name.trim();
			document.querySelector('element.login input[name="clientName"]').value = name + 's Tagebuch';
			document.querySelector('element.login input[name="contactName"]').value = name;
			document.querySelector('element.login input[name="contactEmail"]').value = email;
		}
		document.dispatchEvent(new CustomEvent('popup'));
		setTimeout(() =>
			document.querySelector('html').scrollTo({ top: document.querySelector('element.login .registration').getBoundingClientRect().top + document.querySelector('html').scrollTop, behavior: 'smooth' }), 50);
	}

	static contactDelete() {
		var button = document.querySelector('dialog-popup').content().querySelector('button.delete');
		if (button.classList.contains('confirmed'))
			api.contact.delete(() => action.logoff());
		else
			button.classList.add('confirmed');
	}

	static contactRemove() {
		var popup = document.querySelector('dialog-popup').content();
		var button = popup.querySelector('button.delete');
		if (button.classList.contains('confirmed'))
			api.contact.remove(popup.querySelector('input[name="id"]').value, () => {
				document.dispatchEvent(new CustomEvent('popup'));
				document.dispatchEvent(new CustomEvent('contact'));
			});
		else
			button.classList.add('confirmed');
	}

	static eventDelete(id) {
		var button = document.querySelector('dialog-popup').content().querySelector('button.delete');
		if (button.classList.contains('confirmed'))
			api.event.delete(id, () => {
				document.dispatchEvent(new CustomEvent('popup'));
				document.dispatchEvent(new CustomEvent('event'));
			});
		else
			button.classList.add('confirmed');
	}

	static eventImageDelete(event, id) {
		var e = document.querySelector('dialog-popup').content().querySelector('value.pictures [i="' + id + '"]');
		var popup = true;
		if (!e) {
			e = document.querySelector('view-image').data().querySelector('thumbnail[i="' + id + '"]');
			popup = false;
		}
		if (e.querySelector('delete')) {
			if (event.target.nodeName == 'DELETE') {
				if (popup)
					e.remove();
				else
					api.event.deleteImage(id, () => {
						e.remove();
						document.dispatchEvent(new CustomEvent('event'));
					});
			} else
				e.querySelector('delete').remove();
		} else
			e.appendChild(document.createElement('delete')).innerText = 'Löschen?';
	}

	static locationPut() {
		var popup = document.querySelector('dialog-popup').content();
		var name = popup.querySelector('input[name="locationName"]').value.trim();
		if (!name)
			return;
		var address = popup.querySelector('textarea[name="address"]').value.trim();
		var moved = popup.querySelector('input-map').moved;
		var keepCoordinates = moved || address == popup.querySelector('input[name="addressOriginal"]').value.trim();
		api.location.put({
			id: popup.querySelector('input[name="id"]').value,
			name: name,
			address: address,
			latitude: keepCoordinates ? popup.querySelector('input[name="latitude"]').value || null : null,
			longitude: keepCoordinates ? popup.querySelector('input[name="longitude"]').value || null : null
		}, () => {
			document.dispatchEvent(new CustomEvent('event'));
			document.dispatchEvent(new CustomEvent('popup'));
		});
	}

	static eventPatch() {
		var popup = document.querySelector('dialog-popup').content();
		var date = popup.querySelector('element input-date').getAttribute('value');
		if (date) {
			api.event.patch({
				id: popup.querySelector('element input[name="id"]').value,
				date: date,
				note: popup.querySelector('element input-textarea[name="note"]').value,
				hashtags: popup.querySelector('element input[name="hashtags"]').value,
				location: {
					id: popup.querySelector('element input-selection[name="locationId"]').getAttribute('value')
				}
			}, () => {
				document.dispatchEvent(new CustomEvent('event'));
				document.dispatchEvent(new CustomEvent('popup'));
			});
		}
	}

	static eventPost() {
		var popup = document.querySelector('dialog-popup').content();
		var date = popup.querySelector('element input-date').getAttribute('value');
		if (date) {
			var event = {
				date: date,
				note: popup.querySelector('element input-textarea[name="note"]').value,
				hashtags: popup.querySelector('element input[name="hashtags"]').value,
				rating: popup.querySelector('element input-rating').getAttribute('value'),
				location: {
					name: popup.querySelector('element input[name="locationName"]').value,
					address: popup.querySelector('element textarea[name="address"]').value,
					longitude: popup.querySelector('element input[name="longitude"]').value,
					latitude: popup.querySelector('element input[name="latitude"]').value,
					altitude: popup.querySelector('element input[name="altitude"]').value
				}
			};
			document.dispatchEvent(new CustomEvent('progressbar', { detail: { type: 'open' } }));
			api.event.postExists(event, exists => {
				if (exists == 'false') {
					api.event.post(event, id => {
						var call = (pictures, index) => {
							if (pictures[index]) {
								var formData = new FormData();
								formData.append('file', dialog.files[pictures[index].getAttribute('i')].file);
								api.event.postImage(id, 'jpg', formData, false, () => call(pictures, index + 1));
							} else {
								document.dispatchEvent(new CustomEvent('progressbar'));
								document.dispatchEvent(new CustomEvent('event'));
								document.dispatchEvent(new CustomEvent('popup'));
							}
						};
						call(popup.querySelectorAll('element value.pictures div'), 0);
					});
				} else {
					document.dispatchEvent(new CustomEvent('progressbar'));
					document.dispatchEvent(new CustomEvent('popup', { detail: { body: 'Der Eintrag existiert bereits.' } }));
				}
			});
		}
	}

	static contactPatch() {
		var popup = document.querySelector('dialog-popup').content();
		var contact = {
			id: popup.querySelector('input[name="id"]')?.value || null,
			name: popup.querySelector('input[name="name"]').value,
			email: popup.querySelector('input[name="email"]').value
		};
		if (api.user.admin && contact.id == api.user.id)
			contact.client = {
				name: popup.querySelector('input[name="clientName"]')?.value || null,
				note: popup.querySelector('input[name="clientNote"]')?.value || null,
				image: popup.querySelector('input[name="clientImage"]')?.value || null
			};
		api.contact.patch(
			contact,
			id => {
				if (contact.client.name)
					document.querySelector('body>[name="clientName"]').innerText = contact.client.name;
				document.dispatchEvent(new CustomEvent('contact', { detail: { id: id } }));
				document.dispatchEvent(new CustomEvent('popup'));
			}
		);
	}

	static participate(contactId, eventId) {
		var data = document.querySelector('view-image').data();
		var e = data.querySelector('participants item[i="' + contactId + '"]');
		if (e.getAttribute('contactEventId')) {
			api.contact.deleteEvent(e.getAttribute('contactEventId'), () => {
				e.classList.remove('selected');
				e.removeAttribute('contactEventId');
			});
		} else {
			api.contact.postEvent(contactId, eventId, id => {
				e.classList.add('selected');
				e.setAttribute('contactEventId', id);
			});
		}
	}

	static resize() {
		clearTimeout(this.resizeTimeout);
		var mobile = parseFloat(getComputedStyle(document.body).fontSize) * 50 < window.innerWidth ? 0 : 3;
		if (mobile && this.resizeTimeout)
			return;
		this.resizeTimeout = setTimeout(() => {
			var diagonal = Math.sqrt(Math.pow(window.innerWidth, 2) + Math.pow(window.innerHeight, 2));
			var fontSize = parseInt(Math.min(7 + diagonal / 160, 26) + mobile);
			if (mobile && fontSize > 18)
				fontSize = 18;
			if (fontSize == parseInt(document.body.style.fontSize))
				return;
			document.body.style.fontSize = fontSize + 'px';
			this.resizeTimeout = null;
		}, 600);
	}

	static export(type) {
		var content = document.querySelector('dialog-popup').content();
		var error = content.querySelector('error');
		error.innerText = '';
		var table = document.querySelector('view-table');
		var ids = [];
		table.table().querySelectorAll('tr.selected').forEach(e => ids.push(table.list[e.getAttribute('i')].id));
		if (ids.length == 0)
			error.innerText = 'Selektiere Einträge aus der Liste aus.';
		else if (type == 'email') {
			var emails = content.querySelector('input[name="emails"]').value.trim();
			emails = emails.replace(/,/g, ' ');
			emails = emails.replace(/;/g, ' ');
			while (emails.indexOf('  ') > -1)
				emails = emails.replace(/  /g, ' ');
			if (emails) {
				emails = emails.split(' ');
				for (var i = 0; i < emails.length; i++) {
					if (emails[i].indexOf('@') < 1) {
						error.innerText = 'Gib eine valide Emailadresse ein.';
						return;
					}
				}
				api.event.postEmail(ids, emails, () => document.dispatchEvent(new CustomEvent('popup')));
			} else
				error.innerText = 'Gib eine Emailadresse ein.';
		} else
			api.event.postPdf(ids, () => document.dispatchEvent(new CustomEvent('popup')));
	}

	static pdfDownload() {
		const content = document.querySelector('dialog-popup').content();
		const error = content.querySelector('error');
		error.innerText = '';

		// Filtere nach ausgewählten Jahren
		const selectedYears = new Set();
		content.querySelectorAll('input-checkbox[name^="year-"]').forEach(checkbox => {
			if (checkbox.getAttribute('checked') == 'true')
				selectedYears.add(parseInt(checkbox.getAttribute('name').replace('year-', '')));
		});

		if (selectedYears.size === 0) {
			error.innerText = 'Wähle ein Jahr aus.';
			return;
		}

		// Filtere Events nach ausgewählten Jahren
		const filteredIds = [];
		const allEvents = document.querySelector('view-table').list;
		allEvents.forEach(event => {
			const eventYear = new Date(event.date).getFullYear();
			if (selectedYears.has(eventYear))
				filteredIds.push(event.id);
		});

		if (filteredIds.length === 0) {
			error.innerText = 'Keine Einträge für die ausgewählten Jahre gefunden.';
			return;
		}

		// Starte PDF-Download
		api.event.postPdfExport(filteredIds, () => {
			document.dispatchEvent(new CustomEvent('popup'));
		});
	}
}

window.addEventListener('resize', action.resize);

customElements.define('dialog-popup', DialogPopup);
customElements.define('input-checkbox', InputCheckbox);
customElements.define('input-date', InputDate);
customElements.define('input-image', InputImage);
customElements.define('input-map', InputMap);
customElements.define('input-password', InputPassword);
customElements.define('input-rating', InputRating);
customElements.define('input-selection', InputSelection);
customElements.define('input-textarea', InputTextarea);
customElements.define('progress-bar', ProgressBar);
customElements.define('view-calendar', ViewCalendar);
customElements.define('view-chat', ViewChat);
customElements.define('view-image', ViewImage);
customElements.define('view-map', ViewMap);
customElements.define('view-search', ViewSearch);
customElements.define('view-statistics', ViewStatistics);
customElements.define('view-table', ViewTable);

window.api = api;
window.action = action;
window.listener = listener;
window.dialog = dialog;
window.ui = ui;
