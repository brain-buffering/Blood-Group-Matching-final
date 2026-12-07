const API = {
    donors: '/api/donors',
    matches: '/api/donors/match',
    requests: '/api/requests'
};

const state = {
    userLocation: null,
    toastTimer: null
};

const elements = {
    searchForm: document.getElementById('searchForm'),
    searchGroup: document.getElementById('searchGroup'),
    searchCity: document.getElementById('searchCity'),
    donorResults: document.getElementById('donorResults'),
    resultsCount: document.getElementById('resultsCount'),
    distanceNote: document.getElementById('distanceNote'),
    locationStatus: document.getElementById('locationStatus'),
    donorForm: document.getElementById('donorForm'),
    donorHospital: document.getElementById('dHospital'),
    otherHospital: document.getElementById('dOtherHospital'),
    donorHospitalStatus: document.getElementById('donorHospitalStatus'),
    requestForm: document.getElementById('requestForm'),
    requestList: document.getElementById('requestList'),
    requestCount: document.getElementById('requestCount'),
    contactDialog: document.getElementById('contactDialog'),
    toast: document.getElementById('toast')
};

function showToast(message, isError = false) {
    window.clearTimeout(state.toastTimer);
    elements.toast.textContent = message;
    elements.toast.className = `toast is-visible${isError ? ' is-error' : ''}`;
    state.toastTimer = window.setTimeout(() => {
        elements.toast.className = 'toast';
    }, 4200);
}

async function requestJson(url, options) {
    const response = await fetch(url, options);
    if (!response.ok) {
        const detail = (await response.text()).trim();
        throw new Error(detail || `Request failed (${response.status})`);
    }
    if (response.status === 204) return null;
    return response.json();
}

function setResultsMessage(message, isError = false) {
    const paragraph = document.createElement('p');
    paragraph.className = `results-message${isError ? ' is-error' : ''}`;
    paragraph.textContent = message;
    elements.donorResults.replaceChildren(paragraph);
}

function getCoordinates(donor) {
    const rawLatitude = donor.latitude ?? donor.lat ?? donor.locationLatitude;
    const rawLongitude = donor.longitude ?? donor.lng ?? donor.lon ?? donor.locationLongitude;
    if (rawLatitude === null || rawLatitude === undefined || rawLatitude === ''
        || rawLongitude === null || rawLongitude === undefined || rawLongitude === '') return null;
    const latitude = Number(rawLatitude);
    const longitude = Number(rawLongitude);
    if (!Number.isFinite(latitude) || !Number.isFinite(longitude) || Math.abs(latitude) > 90 || Math.abs(longitude) > 180) return null;
    return { latitude, longitude };
}

function distanceInKilometers(from, to) {
    const radians = (degrees) => degrees * Math.PI / 180;
    const latitudeDelta = radians(to.latitude - from.latitude);
    const longitudeDelta = radians(to.longitude - from.longitude);
    const a = Math.sin(latitudeDelta / 2) ** 2
        + Math.cos(radians(from.latitude)) * Math.cos(radians(to.latitude))
        * Math.sin(longitudeDelta / 2) ** 2;
    return 6371 * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
}

function prepareDonors(donors) {
    if (!state.userLocation) return donors.map((donor) => ({ donor, distance: null }));
    return donors
        .map((donor, index) => {
            const coordinates = getCoordinates(donor);
            return {
                donor,
                index,
                distance: coordinates ? distanceInKilometers(state.userLocation, coordinates) : null
            };
        })
        .sort((left, right) => {
            if (left.distance === null && right.distance !== null) return 1;
            if (left.distance !== null && right.distance === null) return -1;
            if (left.distance === null && right.distance === null) return left.index - right.index;
            return left.distance - right.distance;
        });
}

function makeDonorCard(donor, distance, isClosest) {
    const card = document.createElement('article');
    card.className = `donor-card${isClosest ? ' is-closest' : ''}`;

    const top = document.createElement('div');
    top.className = 'donor-card-top';
    const blood = document.createElement('span');
    blood.className = 'blood-type';
    blood.textContent = donor.bloodGroup || '—';
    top.append(blood);
    if (isClosest) {
        const closest = document.createElement('span');
        closest.className = 'closest-label';
        closest.textContent = 'Closest match';
        top.append(closest);
    } else if (distance !== null) {
        const distanceLabel = document.createElement('span');
        distanceLabel.className = 'donor-distance';
        distanceLabel.textContent = `${distance.toFixed(1)} km away`;
        top.append(distanceLabel);
    }

    const name = document.createElement('h4');
    name.className = 'donor-name';
    name.textContent = donor.name || 'Community donor';

    const meta = document.createElement('div');
    meta.className = 'donor-meta';
    meta.innerHTML = '<svg viewBox="0 0 20 20" fill="none" aria-hidden="true"><path d="M10 17s5-4.1 5-9a5 5 0 1 0-10 0c0 4.9 5 9 5 9Z" stroke="currentColor" stroke-width="1.5"/><circle cx="10" cy="8" r="1.5" stroke="currentColor" stroke-width="1.5"/></svg>';
    const city = document.createElement('span');
    city.textContent = donor.city || 'Location not provided';
    meta.append(city);
    if (donor.hospitalName) {
        const hospital = document.createElement('span');
        hospital.textContent = `Hospital: ${donor.hospitalName}`;
        meta.append(hospital);
    }

    const bottom = document.createElement('div');
    bottom.className = 'donor-card-bottom';
    const availability = document.createElement('span');
    availability.className = 'availability';
    availability.textContent = donor.isAvailable === false ? 'Availability unconfirmed' : 'Available donor';
    const contact = document.createElement('button');
    contact.className = 'contact-button';
    contact.type = 'button';
    contact.textContent = 'Contact donor →';
    contact.addEventListener('click', () => openContactDialog(donor));
    bottom.append(availability, contact);

    card.append(top, name, meta, bottom);
    return card;
}

function renderDonors(donors) {
    if (!Array.isArray(donors)) throw new Error('The donor search returned an unexpected response.');
    if (donors.length === 0) {
        elements.resultsCount.textContent = '0 matches';
        elements.distanceNote.hidden = true;
        setResultsMessage('No compatible donors found. Try another city or blood type.');
        return;
    }

    const prepared = prepareDonors(donors);
    const hasDistances = prepared.some((item) => item.distance !== null);
    const hasUnknownDistances = state.userLocation && prepared.some((item) => item.distance === null);
    elements.resultsCount.textContent = `${donors.length} ${donors.length === 1 ? 'donor' : 'donors'} found`;
    elements.distanceNote.hidden = !(state.userLocation && !hasDistances);
    if (state.userLocation && !hasDistances) {
        elements.distanceNote.textContent = 'Your GPS location is on this device, but this donor registry only provides city names, not donor coordinates. Distances cannot be calculated from the current API data.';
    } else if (state.userLocation && hasUnknownDistances) {
        elements.distanceNote.hidden = false;
        elements.distanceNote.textContent = 'Donors with coordinates are sorted by distance first. Other donors do not have coordinates in the registry.';
    }
    elements.donorResults.replaceChildren(...prepared.map((item, index) => makeDonorCard(
        item.donor,
        item.distance,
        hasDistances && index === 0 && item.distance !== null
    )));
}

async function searchDonors() {
    elements.resultsCount.textContent = 'Searching...';
    elements.distanceNote.hidden = true;
    setResultsMessage('Searching the donor registry...');
    const parameters = new URLSearchParams({ bloodGroup: elements.searchGroup.value });
    const city = elements.searchCity.value.trim();
    if (city) parameters.set('city', city);

    try {
        const donors = await requestJson(`${API.matches}?${parameters.toString()}`);
        renderDonors(donors);
    } catch (error) {
        console.error('Donor search failed:', error);
        elements.resultsCount.textContent = 'Search unavailable';
        setResultsMessage(`Could not load donors: ${error.message}`, true);
    }
}

function openContactDialog(donor) {
    document.getElementById('contactEyebrow').textContent = 'A direct connection';
    document.getElementById('contactTitle').textContent = 'Reach out to a donor.';
    document.getElementById('contactDescription').textContent = 'Give someone a call and take the next step together.';
    document.getElementById('dialogDonor').hidden = false;
    document.getElementById('dialogBlood').textContent = donor.bloodGroup || '—';
    document.getElementById('dialogName').textContent = donor.name || 'Community donor';
    document.getElementById('dialogCity').textContent = donor.city || 'Location not provided';
    const callLink = document.getElementById('dialogCall');
    callLink.href = donor.phone ? `tel:${donor.phone}` : 'tel:';
    callLink.textContent = donor.phone ? `Call ${donor.name || 'donor'}` : 'Phone number unavailable';
    callLink.setAttribute('aria-disabled', donor.phone ? 'false' : 'true');
    callLink.classList.toggle('is-disabled', !donor.phone);
    callLink.onclick = (event) => {
        if (!donor.phone) event.preventDefault();
    };
    elements.contactDialog.showModal();
}

function openGeneralContact() {
    document.getElementById('contactEyebrow').textContent = 'We are here to help';
    document.getElementById('contactTitle').textContent = 'Get in touch.';
    document.getElementById('contactDescription').textContent = 'Choose a donor from the list to see their contact details. For urgent medical needs, please contact your healthcare provider or local emergency services.';
    document.getElementById('dialogDonor').hidden = true;
    const callLink = document.getElementById('dialogCall');
    callLink.href = '#find-donors';
    callLink.textContent = 'Find a donor';
    callLink.setAttribute('aria-disabled', 'false');
    callLink.classList.remove('is-disabled');
    callLink.onclick = () => elements.contactDialog.close();
    elements.contactDialog.showModal();
}

function getCurrentLocation() {
    if (!navigator.geolocation) {
        elements.locationStatus.textContent = 'Location is not supported by this browser. You can search by city instead.';
        return;
    }
    elements.locationStatus.textContent = 'Requesting your location...';
    navigator.geolocation.getCurrentPosition(
        (position) => {
            state.userLocation = {
                latitude: position.coords.latitude,
                longitude: position.coords.longitude
            };
            const latitude = state.userLocation.latitude.toFixed(3);
            const longitude = state.userLocation.longitude.toFixed(3);
            elements.locationStatus.textContent = `Location ready (${latitude}, ${longitude}). Coordinates stay on this device.`;
            if (elements.donorResults.querySelector('.donor-card')) searchDonors();
        },
        (error) => {
            const message = error.code === error.PERMISSION_DENIED
                ? 'Location permission was denied. You can search by city instead.'
                : 'Could not get your location. You can search by city instead.';
            elements.locationStatus.textContent = message;
        },
        { enableHighAccuracy: true, timeout: 10000, maximumAge: 60000 }
    );
}

async function registerDonor(event) {
    event.preventDefault();
    const payload = {
        name: document.getElementById('dName').value.trim(),
        bloodGroup: document.getElementById('dGroup').value,
        city: document.getElementById('dCity').value.trim(),
        phone: document.getElementById('dPhone').value.trim(),
        hospitalName: elements.donorHospital.value === '__other__'
            ? elements.otherHospital.value.trim()
            : formatHospitalName(elements.donorHospital.value),
        hospitalUsername: elements.donorHospital.value === '__other__'
            ? null
            : elements.donorHospital.value
    };
    const submitButton = elements.donorForm.querySelector('button[type="submit"]');
    submitButton.disabled = true;
    try {
        await requestJson(API.donors, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(payload)
        });
        showToast(payload.hospitalUsername
            ? 'Donor registered. The hospital must confirm the donation before it appears in the community list or changes inventory.'
            : 'Donor registered. The unlisted hospital submission is unassigned and will not appear in the community list or change inventory.');
        elements.donorForm.reset();
        updateOtherHospitalField();
        await searchDonors();
    } catch (error) {
        console.error('Donor registration failed:', error);
        showToast(`Could not register donor: ${error.message}`, true);
    } finally {
        submitButton.disabled = false;
    }
}

function formatHospitalName(username) {
    return username
        .replace(/[-_]+/g, ' ')
        .replace(/\b\w/g, (letter) => letter.toUpperCase())
        .replace(/\bKims\b/g, 'KIMS');
}

function updateOtherHospitalField() {
    const isOther = elements.donorHospital.value === '__other__';
    elements.otherHospital.hidden = !isOther;
    elements.otherHospital.disabled = !isOther;
    elements.otherHospital.required = isOther;
    if (!isOther) elements.otherHospital.value = '';
}

async function loadHospitalOptions() {
    const hospitals = await requestJson('/api/hospitals');
    if (!Array.isArray(hospitals) || hospitals.some((hospital) => typeof hospital !== 'string')) {
        throw new Error('The hospital list returned an unexpected response.');
    }
    const options = [
        new Option('Choose a hospital', ''),
        ...hospitals.map((username) => {
            const name = formatHospitalName(username);
            return new Option(name, username);
        }),
        new Option('Other (not listed)', '__other__')
    ];
    elements.donorHospital.replaceChildren(...options);
    elements.donorHospitalStatus.hidden = true;
}

function makeRequestItem(request) {
    const item = document.createElement('article');
    item.className = 'request-item';
    const blood = document.createElement('span');
    blood.className = 'request-blood';
    blood.textContent = request.requiredBloodGroup || '—';

    const details = document.createElement('div');
    const patient = document.createElement('p');
    patient.className = 'request-patient';
    patient.textContent = request.patientName || 'Patient';
    const hospital = document.createElement('p');
    hospital.className = 'request-hospital';
    hospital.textContent = [request.hospitalName, request.city].filter(Boolean).join(' · ');
    details.append(patient, hospital);

    const contact = document.createElement('a');
    contact.className = 'request-contact';
    contact.textContent = request.contactNumber ? 'Contact' : 'No contact';
    contact.href = request.contactNumber ? `tel:${request.contactNumber}` : '#';
    if (!request.contactNumber) contact.setAttribute('aria-disabled', 'true');
    item.append(blood, details, contact);
    return item;
}

async function loadRequests() {
    elements.requestList.replaceChildren();
    try {
        const requests = await requestJson(API.requests);
        if (!Array.isArray(requests)) throw new Error('The request board returned an unexpected response.');
        if (requests.length === 0) {
            const empty = document.createElement('p');
            empty.className = 'results-message';
            empty.textContent = 'No urgent requests at the moment. The board will update when the community posts one.';
            elements.requestList.append(empty);
            elements.requestCount.textContent = 'No active requests';
            return;
        }
        elements.requestCount.textContent = `${requests.length} ${requests.length === 1 ? 'request' : 'requests'}`;
        elements.requestList.replaceChildren(...requests.map(makeRequestItem));
    } catch (error) {
        console.error('Loading requests failed:', error);
        const message = document.createElement('p');
        message.className = 'results-message is-error';
        message.textContent = `Could not load requests: ${error.message}`;
        elements.requestList.replaceChildren(message);
        elements.requestCount.textContent = 'Unavailable';
    }
}

async function postRequest(event) {
    event.preventDefault();
    const payload = {
        patientName: document.getElementById('rPatient').value.trim(),
        requiredBloodGroup: document.getElementById('rGroup').value,
        hospitalName: document.getElementById('rHospital').value.trim(),
        city: document.getElementById('rCity').value.trim(),
        contactNumber: document.getElementById('rPhone').value.trim()
    };
    const submitButton = elements.requestForm.querySelector('button[type="submit"]');
    submitButton.disabled = true;
    try {
        await requestJson(API.requests, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(payload)
        });
        showToast('Your request has been shared with the community.');
        elements.requestForm.reset();
        await loadRequests();
    } catch (error) {
        console.error('Posting blood request failed:', error);
        showToast(`Could not post request: ${error.message}`, true);
    } finally {
        submitButton.disabled = false;
    }
}

elements.searchForm.addEventListener('submit', (event) => {
    event.preventDefault();
    searchDonors();
});
elements.donorForm.addEventListener('submit', registerDonor);
elements.donorHospital.addEventListener('change', updateOtherHospitalField);
elements.requestForm.addEventListener('submit', postRequest);
document.getElementById('useLocation').addEventListener('click', getCurrentLocation);
document.getElementById('openGeneralContact').addEventListener('click', openGeneralContact);
document.getElementById('openFooterContact').addEventListener('click', openGeneralContact);
document.getElementById('closeContact').addEventListener('click', () => elements.contactDialog.close());
elements.contactDialog.addEventListener('click', (event) => {
    if (event.target === elements.contactDialog) elements.contactDialog.close();
});
elements.searchGroup.addEventListener('change', searchDonors);

searchDonors();
loadRequests();
loadHospitalOptions().catch((error) => {
    console.error('Loading hospitals failed:', error);
    elements.donorHospitalStatus.textContent = `Could not load hospital list: ${error.message}`;
    elements.donorHospitalStatus.hidden = false;
});
