import { api } from "./api";
import { InputDate } from "./element/InputDate";
import { hashtagsMarkup, hashtagStyle, renderHashtags, splitHashtags } from "./hashtags";
import { listener } from "./listener";
import { ui } from "./ui";

export { dialog };

class dialog {
	static files;
	static stylePictures = `
value.pictures {
	width: 100%;
	min-height: 3.2em;
}

value.pictures div {
	width: 90%;
	max-width: 20em;
	margin: 1%;
	border-radius: 0.5em;
	vertical-align: top;
	display: inline-block;
	position: relative;
}

value.pictures div delete {
	position: absolute;
	left: 0;
	bottom: 0;
	background: rgba(255, 255, 255, 0.8);
	padding: 0.5em;
	border-radius: 0 0.5em;
	font-size: 0.8em;
}

value.pictures div img,
value.pictures div video {
	border-radius: 0.5em;
	width: 100%;
	padding: 0;
}`;

	static add(event) {
		dialog.files = [];
		var popup = document.createElement('div');
		popup.appendChild(document.createElement('style')).textContent = `
element {
	width: 40em;
	max-width: 100%;
	display: block;
}

button.location {
	background-size: 1.4em;
	top: 0.4em;
	right: 0.4em;
	border-radius: 0 0.4em;
	background-repeat: no-repeat;
	background-position-x: 0.3em;
	background-position-y: 0.3em;
}

${dialog.stylePictures}`;
		var element = popup.appendChild(document.createElement('element'));
		element.appendChild(document.createElement('label')).innerText = 'Bild';
		var pictures = element.appendChild(document.createElement('value'));
		pictures.classList.add('pictures');
		var buttonImage = pictures.appendChild(document.createElement('input-image'));
		buttonImage.style.right = 0;
		buttonImage.style.top = 0;
		buttonImage.style.borderRadius = '0 0.5em';
		buttonImage.setAttribute('max', 1000);
		buttonImage.setSuccess(e => {
			var div = pictures.appendChild(document.createElement('div'));
			var content = document.querySelector('dialog-popup').content();
			var image;
			if (e.datetime)
				content.querySelector('input-date[name="date"]').setAttribute('value', InputDate.local2server(e.datetime));
			if (e.location) {
				content.querySelector('input[name="locationName"]').value = e.location.name;
				content.querySelector('input[name="longitude"]').value = e.location.longitude || '';
				content.querySelector('input[name="latitude"]').value = e.location.latitude || '';
				content.querySelector('input[name="altitude"]').value = e.location.altitude || '';
				content.querySelector('textarea[name="address"]').value = e.location.address;
			}
			if (e.data.indexOf('.mov') > 0 || e.data.indexOf('.mp4') > 0) {
				image = div.appendChild(document.createElement('video'));
				image.autoplay = true;
				image.muted = true;
				image.loop = true;
				image.setAttribute('playsinline', true);
				var source = image.appendChild(document.createElement('source'));
				source.src = e.data;
				source.type = 'video/mp4';
			} else {
				image = div.appendChild(document.createElement('img'));
				image.src = e.data;
			}
			image.parentElement.setAttribute('i', dialog.files.length);
			image.parentElement.setAttribute('onclick', 'action.eventImageDelete(event,' + dialog.files.length + ')');
			dialog.files.push(e);
		});
		var inputDate = dialog.createField(element, 'Datum', 'date', 'input-date', event?.year ? InputDate.local2server(event.year + '-' + event.month + '-' + event.day + ' ' + new Date().getHours() + ':00') : null);
		inputDate.setAttribute('minuteStep', 15);
		document.querySelector('event view-table').table().querySelectorAll('tr>td:first-child').forEach(td => inputDate.addOccupied(new Date(parseInt(td.getAttribute('value')))));
		var location = dialog.createField(element, 'Ortname', 'locationName', 'input').parentElement;
		var buttonToggle = location.appendChild(document.createElement('button'));
		buttonToggle.innerText = '+';
		buttonToggle.setAttribute('style', 'position: absolute; right: -0.11em; border-radius: 0 0.4em 0.4em 0; width: 2em; height: 1.53em; font-size: 1.3em; text-align: center; padding: 0;');
		buttonToggle.onclick = () => {
			var classList = document.querySelector('dialog-popup').content().querySelector('input-selection').classList;
			if (classList.contains('open'))
				classList.remove('open');
			else
				classList.add('open');
		};
		location.appendChild(document.createElement('input-selection')).addEventListener('changed', event => {
			document.querySelector('dialog-popup').content().querySelector('input[name="locationName"]').value = event.detail.label.split(' · ')[0];
			document.querySelector('dialog-popup').content().querySelector('textarea[name="address"]').value = event.detail.label.split(' · ')[1].replace(/, /g, '\n');
		});
		var address = dialog.createField(element, 'Adresse', 'address', 'textarea');
		var input = address.parentElement.appendChild(document.createElement('input'));
		input.setAttribute('type', 'hidden');
		input.setAttribute('name', 'longitude');
		input = address.parentElement.appendChild(document.createElement('input'));
		input.setAttribute('type', 'hidden');
		input.setAttribute('name', 'latitude');
		input = address.parentElement.appendChild(document.createElement('input'));
		input.setAttribute('type', 'hidden');
		input.setAttribute('name', 'altitude');
		if (navigator.geolocation) {
			var locationButton = address.parentElement.appendChild(document.createElement('button'));
			var locationIcon = locationButton.appendChild(document.createElement('img'));
			locationIcon.src = 'image/location.svg';
			locationIcon.style.filter = 'invert(1)';
			locationButton.classList.add('icon');
			locationButton.classList.add('location');
			locationButton.onclick = () => {
				navigator.geolocation.getCurrentPosition(result => {
					if (result.coords && result.coords.latitude) {
						api.location.getAddress(result.coords.latitude, result.coords.longitude, e => {
							var popup = document.querySelector('dialog-popup').content();
							popup.querySelector('element input[name="locationName"]').value = e.name;
							popup.querySelector('element textarea[name="address"]').value = e.address;
							popup.querySelector('element input[name="longitude"]').value = result.coords.longitude;
							popup.querySelector('element input[name="latitude"]').value = result.coords.latitude;
							popup.querySelector('element input[name="altitude"]').value = result.coords.altitude;
							var locationButton = popup.querySelector('button.location');
							if (locationButton)
								locationButton.remove();
						});
					}
				}, error => console.warn('Location lookup failed:', error && error.code, error && error.message),
					{ timeout: 10000, maximumAge: 10000, enableHighAccuracy: true });
			};
		}
		dialog.createField(element, 'Bemerkung', 'note', 'input-textarea');
		dialog.hashtagField(element);
		var rating = dialog.createField(element, 'Bewertung', 'rating', 'input-rating');
		rating.setAttribute('type', 'edit');
		rating.parentElement.style.textAlign = 'center';
		var buttonDiv = dialog.createButton(element, 'action.eventPost()');
		document.dispatchEvent(new CustomEvent('popup', { detail: { body: popup } }));
		document.dispatchEvent(new CustomEvent('location'));
		location.querySelector('input-selection')._root.querySelector('input').style.marginTop = '1em';
	}

	static addUser() {
		var popup = document.createElement('div');
		dialog.createField(popup, 'Name', 'name');
		dialog.createField(popup, 'Email', 'email');
		dialog.createButton(popup, 'action.contactPatch()');
		document.dispatchEvent(new CustomEvent('popup', { detail: { body: popup } }));
	}

	static contact(event) {
		var contact = document.querySelector('user view-table').list[ui.parents(event.target, 'tr').getAttribute('i')];
		var popup = document.createElement('div');
		popup.appendChild(document.createElement('style')).textContent = `
img {
	max-width: 30em;
}
hint {
	color: red;
	padding: 0.5em 3em 0.5em 0.5em;
	display: block;
	position: relative;
}
eventLinks {
	postion: relative;
	display: block;
	width: 100%;
	white-space: nowrap;
	position: relative;
	display: block;
	overflow-x: hidden;
	padding: 1em 0;
	font-size: 0.8em;
}
eventLinks>div {
	padding-top: 1em;
	font-weight: bold;
}
eventLinks>a {
	overflow-x: auto;
	position: relative;
	display: block;
	color: darkblue;
	cursor: pointer;
	padding-top: 1em;
}
eventLinks>a.outdated {
	color: grey;
	cursor: default;
}
${dialog.stylePictures}`;
		if (api.user.admin || contact.id == api.user.id) {
			popup.style.minWidth = '16em';
			popup.style.maxWidth = '25em';
			var id = popup.appendChild(document.createElement('input'));
			id.setAttribute('type', 'hidden');
			id.setAttribute('name', 'id');
			id.value = contact.id;
			dialog.createField(popup, 'Name', 'name', null, contact.name);
			dialog.createField(popup, 'Email', 'email');
			if (api.user.admin && contact.id == api.user.id) {
				dialog.createField(popup, 'Blogname', 'clientName', null, api.clients[api.user.currentClientId].name);
				dialog.createField(popup, 'Beschreibung', 'clientNote', 'textarea', api.clients[api.user.currentClientId].note);
				popup.appendChild(document.createElement('label')).innerText = 'Bild';
				var pictures = popup.appendChild(document.createElement('value'));
				pictures.classList.add('pictures');
				pictures.appendChild(document.createElement('hint'));
				var clientImage = pictures.appendChild(document.createElement('img'));
				clientImage.style.display = 'none';
				clientImage.setAttribute('name', 'clientImage');
				var buttonImage = pictures.appendChild(document.createElement('input-image'));
				buttonImage.style.right = 0;
				buttonImage.style.top = 0;
				buttonImage.style.borderRadius = '0 0.5em';
				buttonImage.setAttribute('max', 2500);
				buttonImage.setSuccess(file => {
					if (file.scaled.width > 800 && file.scaled.height > 800) {
						pictures.querySelector('hint').innerText = '';
						var image = pictures.querySelector('img');
						image.src = file.data;
						image.style.display = '';
						image.parentElement.setAttribute('onclick', 'action.clientImageDelete(event)');
					} else {
						pictures.querySelector('hint').innerText = 'Bild Größe ' + file.scaled.width + ' x ' + file.scaled.height + ' ist zu klein, Mindestgröße 800 x 800.';
						pictures.querySelector('img').style.display = 'none';
					}
				});
			}
		} else
			popup.appendChild(document.createTextNode(contact.name));
		if (!contact.verified) {
			var hint = popup.appendChild(document.createElement('div'));
			hint.style.textAlign = 'center';
			hint.style.fontSize = '0.8em';
			hint.style.paddingBottom = '1.5em';
			hint.innerText = 'Teilnehmer ist noch nicht verifiziert. Du kannst ihm erneut die Email senden, damit er sich verifizieren kann.';
		}
		var button = dialog.createButton(popup, 'action.contactPatch()').querySelector('button');
		if (!contact.verified)
			button.innerText = 'Email senden';
		if (api.user.admin && contact.id == api.user.id) {
			button = dialog.createButton(popup, 'action.contactDelete()').querySelector('button');
			button.classList.add('delete');
			button.innerText = 'Profil löschen';
		}
		document.dispatchEvent(new CustomEvent('popup', { detail: { body: popup } }));
	}

	static event(event) {
		var popup = document.createElement('div');
		popup.appendChild(document.createElement('style')).textContent = `
element {
	width: 40em;
	max-width: 100%;
	display: block;
}`;
		var element = popup.appendChild(document.createElement('element'));
		var inputDate = dialog.createField(element, 'Datum', 'date', 'input-date', event.date);
		inputDate.setAttribute('minuteStep', 15);
		var date = new Date();
		date.setFullYear(date.getFullYear() - 10);
		inputDate.setAttribute('min', date.toISOString());
		document.querySelector('event view-table').table().querySelectorAll('tr>td:first-child').forEach(td => inputDate.addOccupied(new Date(parseInt(td.getAttribute('value')))));
		dialog.createField(element, 'Bemerkung', 'note', 'input-textarea', event.note);
		dialog.hashtagField(element, event.hashtags);
		dialog.createField(element, 'Ort', 'locationId', 'input-selection').classList.add('open');
		var inputId = element.appendChild(document.createElement('input'));
		inputId.setAttribute('type', 'hidden');
		inputId.setAttribute('name', 'id');
		inputId.setAttribute('value', event.id);
		var buttonDiv = dialog.createButton(element, 'action.eventPatch()');
		var button = buttonDiv.appendChild(document.createElement('button'));
		button.innerText = 'Löschen';
		button.classList.add('delete');
		button.setAttribute('onclick', 'action.eventDelete(' + event.id + ')');
		document.dispatchEvent(new CustomEvent('popup', { detail: { body: popup } }));
		document.dispatchEvent(new CustomEvent('location', { detail: { id: event.location.id } }));
	}

	static location(location, owner) {
		var popup = document.createElement('div');
		popup.appendChild(document.createElement('style')).textContent = `
element {
	width: 40em;
	max-width: 100%;
	display: block;
}`;
		var element = popup.appendChild(document.createElement('element'));
		var map = element.appendChild(document.createElement('input-map'));
		if (location.latitude != null && location.longitude != null) {
			map.setAttribute('latitude', location.latitude);
			map.setAttribute('longitude', location.longitude);
		}
		var name = dialog.createField(element, 'Ortname', 'locationName', 'input', location.name);
		var address = dialog.createField(element, 'Adresse', 'address', 'textarea', location.address);
		var hidden = (fieldName, value) => {
			var input = address.parentElement.appendChild(document.createElement('input'));
			input.setAttribute('type', 'hidden');
			input.setAttribute('name', fieldName);
			input.value = value ?? '';
		};
		if (owner) {
			hidden('id', location.id);
			hidden('latitude', location.latitude);
			hidden('longitude', location.longitude);
			hidden('addressOriginal', location.address);
			map.addEventListener('changed', event => {
				var content = document.querySelector('dialog-popup').content();
				content.querySelector('input[name="latitude"]').value = event.detail.latitude;
				content.querySelector('input[name="longitude"]').value = event.detail.longitude;
			});
			dialog.createButton(element, 'action.locationPut()');
		} else {
			name.setAttribute('readonly', true);
			address.setAttribute('readonly', true);
			name.style.background = 'transparent';
			address.style.background = 'transparent';
			name.style.paddingLeft = 0;
			address.style.paddingLeft = 0;
		}
		document.dispatchEvent(new CustomEvent('popup', { detail: { body: popup } }));
	}

	static hashtagField(element, value) {
		var input = dialog.createField(element, 'Hashtags (kommagetrennt)', 'hashtags', 'input', value);
		input.placeholder = 'z. B. freunde, glücksmoment';
		var buttons = input.parentElement.appendChild(document.createElement('hashtags'));
		buttons.style.marginTop = '0.5em';
		input.parentElement.appendChild(document.createElement('style')).textContent = hashtagStyle;
		var tags = [];
		var render = () => renderHashtags(buttons, tags, splitHashtags(input.value), tag => {
			var selected = splitHashtags(input.value);
			var found = selected.some(item => item.toLocaleLowerCase() == tag.toLocaleLowerCase());
			input.value = (found ? selected.filter(item => item.toLocaleLowerCase() != tag.toLocaleLowerCase()) : [...selected, tag]).join(', ');
			render();
		});
		input.addEventListener('input', render);
		api.event.getHashtags(result => { tags = result; render(); });
	}

	static createField(element, label, name, type, value) {
		if (label)
			element.appendChild(document.createElement('label')).innerText = label;
		var field = element.appendChild(document.createElement('field'));
		var input = field.appendChild(document.createElement(type ? type : 'input'));
		input.setAttribute('name', name);
		if (value) {
			if (type == 'textarea')
				input.innerHTML = value.replace(/\n/g, '&#10;');
			else if (type == 'input-checkbox')
				input.setAttribute('checked', value);
			else
				input.setAttribute('value', value);
		}
		return input;
	}

	static createButton(element, action) {
		var div = element.appendChild(document.createElement('div'));
		div.style.textAlign = 'center';
		div.style.clear = 'left';
		var button = div.appendChild(document.createElement('button'));
		button.innerText = 'Speichern';
		button.setAttribute('onclick', action);
		return div;
	}

	static feedback(feedback) {
		var popup = document.createElement('div');
		var textarea = popup.appendChild(document.createElement('textarea'));
		textarea.value = feedback.note;
		textarea.setAttribute('name', 'note');
		var id = popup.appendChild(document.createElement('input'));
		id.setAttribute('name', 'id');
		id.setAttribute('type', 'hidden');
		id.value = feedback.id;
		var div = popup.appendChild(document.createElement('div'));
		div.style.textAlign = 'center';
		div.style.marginTop = '0.75em';
		var button = div.appendChild(document.createElement('button'));
		button.innerText = 'Speichern';
		button.setAttribute('onclick', 'action.feedbackPut()');
		var button = div.appendChild(document.createElement('button'));
		button.innerText = 'Löschen';
		button.setAttribute('onclick', 'action.feedbackDelete()');
		document.dispatchEvent(new CustomEvent('popup', { detail: { body: popup } }));
	}

	static client() {
		var popup = document.createElement('div');
		var selection = popup.appendChild(document.createElement('input-selection'));
		selection.setAttribute('value', api.user.currentClientId);
		document.dispatchEvent(new CustomEvent('popup', { detail: { body: popup } }));
		var keys = Object.keys(api.clients);
		for (var i = 0; i < keys.length; i++)
			selection.add(keys[i], api.clients[keys[i]].name);
		selection.open();
		document.querySelector('dialog-popup').content().querySelector('input-selection').addEventListener('changed', () => {
			api.user.currentClientId = document.querySelector('dialog-popup').content().querySelector('input-selection').getAttribute('value');
			document.dispatchEvent(new CustomEvent('event'));
			document.dispatchEvent(new CustomEvent('contact'));
			document.dispatchEvent(new CustomEvent('popup'));
		});
	}

	static pdf() {
		// Bestimme die Jahres-Grenzen basierend auf verfügbaren Events
		const currentYear = new Date().getFullYear();
		const events = document.querySelector('view-table')?.table()?.querySelectorAll('tr[data-id]') || [];
		const years = new Set();

		events.forEach(row => {
			const dateStr = row.querySelector('td:nth-child(2)')?.innerText; // Annahme: 2. Spalte ist das Datum
			if (dateStr) {
				const year = dateStr.match(/\d{4}/)?.[0];
				if (year) years.add(parseInt(year));
			}
		});

		if (years.size === 0) {
			// Fallback: Wenn keine Jahrsangaben gefunden, aktuelle Jahr
			years.add(currentYear);
		}

		const sortedYears = Array.from(years).sort((a, b) => b - a); // Neueste zuerst

		var popup = document.createElement('div');
		popup.style.overflowX = 'hidden';
		var id = new Date().getTime() + Math.random;
		popup.setAttribute('i', id);
		const element = popup.appendChild(document.createElement('element'));
		element.appendChild(document.createElement('label')).innerText = 'Jahre filtern';
		const value = element.appendChild(document.createElement('value'));

		// Erstelle Checkboxen für jedes Jahr
		sortedYears.forEach(year => {
			const isCurrentOrPrevious = year === currentYear || year === currentYear - 1;
			const checkbox = value.appendChild(document.createElement('input-checkbox'));
			checkbox.setAttribute('label', year === currentYear ? `Dieses Jahr (${year})` : `${year}`);
			checkbox.setAttribute('name', `year-${year}`);
			if (isCurrentOrPrevious)
				checkbox.click();
		});

		// Info-Text
		const info = element.appendChild(document.createElement('label'));
		info.innerText = `Verfügbar: ${Math.min(sortedYears.length, sortedYears[0] - sortedYears[sortedYears.length - 1] + 1)} Jahre`;
		info.style.fontSize = '0.9em';
		info.style.color = '#666';
		popup.appendChild(document.createElement('error'));
		var buttonDiv = dialog.createButton(popup, 'action.pdfDownload()');
		buttonDiv.querySelector('button').innerText = 'PDF Export';
		document.dispatchEvent(new CustomEvent('popup', { detail: { body: popup } }));
		document.addEventListener('popup', () => {
			document.querySelector('event view-table').removeAttribute('mode');
			table.removeEventListener('select', dialog.countListener);
		}, { once: true });
	}

	static email() {
		ui.navigate();
		var table = document.querySelector('event view-table');
		table.setAttribute('mode', 'selection');
		var popup = document.createElement('div');
		popup.style.overflowX = 'hidden';
		var id = new Date().getTime() + Math.random;
		popup.setAttribute('i', id);
		var element = popup.appendChild(document.createElement('element'));
		var inputDate = dialog.createField(element, 'Ab', 'date', 'input-date');
		inputDate.addEventListener('changed', e => {
			table.deselectAll();
			var date = inputDate.getAttribute('value');
			for (var i = 0; i < table.list.length; i++) {
				if (table.list[i].date > date)
					table.select(i);
				else
					break;
			}
		});
		table.list.forEach(e => inputDate.addOccupied(new Date(e.date)));
		inputDate.setAttribute('type', 'date');
		inputDate.setAttribute('min', table.list[table.list.length - 1].date);
		inputDate.setAttribute('max', table.list[0].date);
		dialog.createField(popup.appendChild(document.createElement('element')), 'Email', 'emails').parentElement.appendChild(document.createElement('input-selection')).addEventListener('changed', event => {
			var e = document.querySelector('dialog-popup').content().querySelector('input[name="emails"]');
			if (e.value.indexOf(event.detail.label) < 0)
				e.value = (e.value + ' ' + event.detail.label).trim();
		});
		var count = popup.appendChild(document.createElement('count'));
		count.style.position = 'relative';
		count.style.display = 'block';
		count.style.textAlign = 'center';
		count.style.opacity = 0.4;
		count.style.fontSize = '0.8em';
		table.addEventListener('select', dialog.countListener);

		popup.appendChild(document.createElement('error'));
		var buttonDiv = dialog.createButton(popup, 'action.export("email")');
		buttonDiv.querySelector('button').innerText = 'Email senden';
		document.dispatchEvent(new CustomEvent('popup', { detail: { body: popup } }));
		document.addEventListener('popup', () => {
			document.querySelector('event view-table').removeAttribute('mode');
			table.removeEventListener('select', dialog.countListener);
		}, { once: true });
		var popup = document.querySelector('dialog-popup').content().querySelector('div');
		api.event.getEmailList(list => {
			var s = popup.querySelector('input-selection');
			list.forEach(e => s.add(e, e));
			if (list.length)
				s.open();
		});
		popup.appendChild(document.createElement('style')).textContent = `
a {
	display: block;
	font-size: 0.8em;
	padding: 0.5em;
}
toggle {
	text-align: center;
	margin-top: 1em;
}
div.toggle>div {
	max-height: 15em;
	overflow: auto;
}`;
		var toggle = popup.appendChild(document.createElement('toggle'));
		toggle.setAttribute('onclick', 'ui.toggle(event)');
		toggle.innerText = 'Bereits geteilte Links';
		toggle.style.display = 'none';
		var eventLinks = popup.appendChild(document.createElement('div'));
		eventLinks.classList.add('toggle');
		eventLinks = eventLinks.appendChild(document.createElement('div'));
		api.event.getLinkList(list => {
			if (list.length > 0)
				toggle.style.display = '';
			for (var i = 0; i < list.length; i++) {
				var item = eventLinks.appendChild(document.createElement('a'));
				var text = 'Erstellt am ' + ui.formatTime(new Date(list[i].createdAt.replace('+00:00', ''))) + '<br/>' +
					list[i].email + (list[i].start ? '<br/>Erster Zugriff am ' + ui.formatTime(new Date((list[i].start).replace('+00:00', ''))) : '');
				var date = list[i].start ? new Date(list[i].start.replace('+00:00', '')) : new Date();
				date.setDate(date.getDate() + 1);
				if (date >= new Date()) {
					item.setAttribute('href', 'https://diary.cafe?access=' + list[i].identifier);
					item.setAttribute('target', '_blank');
				} else {
					item.classList.add('outdated');
					text += ' (abgelaufen)';
				}
				text += '<br/>' + list[i].events.length + ' Einträge';
				if (list[i].count)
					text += ' · ' + list[i].count + (list[i].count == 1 ? ' Zugriff' : ' Zugriffe');
				item.innerHTML = text;
			}
		});
	}

	static countListener() {
		var x = document.querySelector('view-table').table().querySelectorAll('tr.selected').length;
		var popup = document.querySelector('dialog-popup').content();
		popup.querySelector('count').innerText = x == 0 ? '' : (x + (x == 1 ? ' Eintrag' : ' Einträge'));
		popup.querySelector('error').innerText = '';
	}

	static eventList(event) {
		var list = document.querySelector('event view-table').list;
		var e = document.createElement('div');
		e.appendChild(document.createElement('style')).textContent = `
list {
	display: block;
	position: relative;
	max-height: 70vh;
	overflow-y: auto;
}
value {
	width: 100%;
	cursor: pointer;
}
word {
	font-weight: bold;
	display: block;
	position: relative;
	text-align: center;
	padding-bottom: 1em;
}
word no {
	font-size: 0.8em;
	opacity: 0.2;
	position: absolute;
	left: 0;
	right: 0;
	top: 1.7em;
}
label {
	padding: 0.4em 0.8em 0 0.7em;
	color: initial;
}
date {
	position: relative;
}
note {
	position: relative;
	display: block;
}
note b {
	color: blue;
}
images {
	position: relative;
	display: block;
	text-align: center;
	white-space: nowrap;
	width: 100%;
	overflow-x: auto;
	overflow-y: hidden;
}
images img {
	border-radius: 0.5em;
	margin: 0.5em 0.5em 0 0.5em;
}
input-rating {
	position: absolute;
	right: 0.5em;
	font-size: 0.8em;
}
${hashtagStyle}`;
		var heading = e.appendChild(document.createElement('word'));
		if (event.detail.dateLabel)
			heading.textContent = event.detail.dateLabel;
		else
			heading.innerHTML = event.detail.text ? event.detail.text + ' · ' + event.detail.count : '<input-rating value="' + event.detail.rating + '"></input-rating><no>' + event.detail.rating + '%</no>';
		var items = e.appendChild(document.createElement('list'));
		for (var i = 0; i < event.detail.ids.length; i++) {
			let l = list[event.detail.ids[i]];
			var label = items.appendChild(document.createElement('label'));
			label.appendChild(document.createElement('date')).innerText = ui.formatTime(new Date(l.date.replace('+00:00', ''))) + ' ' + l.location.name;
			var value = items.appendChild(document.createElement('value'));
			var note = value.appendChild(document.createElement('note'));
			dialog.highlightStatisticNote(note, l.note || '', event.detail.matches || (event.detail.text ? [event.detail.text] : []));
			var hashtags = splitHashtags(l.hashtags);
			if (hashtags.length)
				value.insertAdjacentHTML('beforeend', hashtagsMarkup(hashtags));
			value.addEventListener('click', event => {
				event.stopPropagation();
				listener.updateViewImage(l.id);
				document.dispatchEvent(new CustomEvent('popup'));
			});
			if (l.rating) {
				var rating = value.appendChild(document.createElement('input-rating'));
				rating.classList.add('line');
				rating.setAttribute('value', l.rating);
			}
			var images = value.appendChild(document.createElement('images'));
			for (var i2 = 0; i2 < l.eventImages.length; i2++)
				images.appendChild(document.createElement('img')).src = api.mediaUrl(l.eventImages[i2].imageThumbnail);
		}
		e.addEventListener('click', () => {
			listener.updateViewImage(list[event.detail.ids[0]].id);
			document.dispatchEvent(new CustomEvent('popup'));
		});
		document.dispatchEvent(new CustomEvent('popup', { detail: { body: e } }));
	}

	static highlightStatisticNote(element, text, matches) {
		if (!matches.length) {
			element.textContent = text;
			return;
		}
		var alternatives = matches.filter(Boolean).sort((a, b) => b.length - a.length)
			.map(match => match.replace(/[.*+?^${}()|[\]\\]/g, '\\$&'));
		if (!alternatives.length) {
			element.textContent = text;
			return;
		}
		var pattern = new RegExp('(?<!\\p{L})(?:' + alternatives.join('|') + ')(?!\\p{L})', 'giu');
		var last = 0;
		for (const match of text.matchAll(pattern)) {
			element.appendChild(document.createTextNode(text.slice(last, match.index)));
			element.appendChild(document.createElement('b')).textContent = match[0];
			last = match.index + match[0].length;
		}
		element.appendChild(document.createTextNode(text.slice(last)));
	}
}
