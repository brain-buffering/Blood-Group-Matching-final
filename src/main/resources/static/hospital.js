const stockGrid = document.getElementById('stockGrid');
const activityRows = document.getElementById('activityRows');
const pendingDonations = document.getElementById('pendingDonations');
const inventoryTotal = document.getElementById('inventoryTotal');
const toast = document.getElementById('portalToast');
const logoutCsrfToken = document.getElementById('logoutCsrfToken');
const logoutForm = document.querySelector('.logout-form');
let toastTimer;

function getCsrfCookie() {
    const cookie = document.cookie.split('; ').find((item) => item.startsWith('XSRF-TOKEN='));
    return cookie ? decodeURIComponent(cookie.substring('XSRF-TOKEN='.length)) : '';
}

function showPortalToast(message, isError = false) {
    window.clearTimeout(toastTimer);
    toast.textContent = message;
    toast.className = `toast is-visible${isError ? ' is-error' : ''}`;
    toastTimer = window.setTimeout(() => {
        toast.className = 'toast';
    }, 4200);
}

async function loadInventory() {
    const response = await fetch('/api/hospital/inventory');
    if (response.status === 401) {
        window.location.assign('/hospital-login.html');
        return;
    }
    if (!response.ok) throw new Error((await response.text()) || `Request failed (${response.status})`);
    const inventory = await response.json();
    if (!Array.isArray(inventory.stocks) || !Array.isArray(inventory.entries)
        || !Number.isInteger(inventory.totalBags) || typeof inventory.hospitalName !== 'string') {
        throw new Error('The inventory service returned an unexpected response.');
    }
    logoutCsrfToken.value = getCsrfCookie();
    renderStock(inventory);
    renderActivity(inventory.entries);
}

async function loadPendingDonations() {
    const response = await fetch('/api/hospital/donations/pending');
    if (response.status === 401) {
        window.location.assign('/hospital-login.html');
        return;
    }
    if (!response.ok) throw new Error((await response.text()) || `Request failed (${response.status})`);
    const donations = await response.json();
    if (!Array.isArray(donations)) {
        throw new Error('The pending donation service returned an unexpected response.');
    }
    renderPendingDonations(donations);
}

function renderPendingDonations(donations) {
    if (donations.length === 0) {
        pendingDonations.replaceChildren(Object.assign(document.createElement('p'), {
            className: 'results-message',
            textContent: 'No pending donations for this hospital.'
        }));
        return;
    }

    pendingDonations.replaceChildren(...donations.map((donation) => {
        const card = document.createElement('article');
        card.className = 'pending-donation-card';
        const details = document.createElement('div');
        details.className = 'pending-donation-details';
        const title = document.createElement('strong');
        title.textContent = `${donation.donorName || 'Community donor'} · ${donation.bloodGroup}`;
        const contact = document.createElement('p');
        contact.textContent = [donation.city, donation.phone].filter(Boolean).join(' · ');
        const submitted = document.createElement('p');
        submitted.textContent = `Submitted ${new Date(donation.submittedAt).toLocaleString()}`;
        details.append(title, contact, submitted);

        const button = document.createElement('button');
        button.className = 'button button-primary pending-confirm-button';
        button.type = 'button';
        button.textContent = 'Confirm collected blood (+1 bag)';
        button.addEventListener('click', () => confirmPendingDonation(donation.id, button));
        card.append(details, button);
        return card;
    }));
}

async function confirmPendingDonation(id, button) {
    button.disabled = true;
    try {
        const csrfResponse = await fetch('/api/csrf');
        if (!csrfResponse.ok) throw new Error('Could not prepare a secure donation confirmation. Please try again.');
        const csrf = await csrfResponse.json();
        const response = await fetch(`/api/hospital/donations/${encodeURIComponent(id)}/confirm`, {
            method: 'POST',
            headers: { 'X-XSRF-TOKEN': csrf.token }
        });
        if (response.status === 401) {
            window.location.assign('/hospital-login.html');
            return;
        }
        if (!response.ok) {
            const detail = await response.text();
            throw new Error(detail || `Request failed (${response.status})`);
        }
        await Promise.all([loadInventory(), loadPendingDonations()]);
        showPortalToast('Donation confirmed; 1 bag added to inventory.');
    } catch (error) {
        showPortalToast(`Could not confirm donation: ${error.message}`, true);
    } finally {
        if (button.isConnected) button.disabled = false;
    }
}

function renderStock(inventory) {
    inventoryTotal.textContent = `${inventory.totalBags} ${inventory.totalBags === 1 ? 'blood bag' : 'blood bags'} available`;
    document.getElementById('hospitalName').textContent = inventory.hospitalName;
    stockGrid.replaceChildren(...inventory.stocks.map((stock) => {
        const card = document.createElement('article');
        card.className = 'stock-card';
        const group = document.createElement('span');
        group.className = 'stock-group';
        group.textContent = stock.bloodGroup;
        const bags = document.createElement('strong');
        bags.className = 'stock-units';
        bags.textContent = stock.availableBags;
        const label = document.createElement('span');
        label.className = 'stock-label';
        label.textContent = stock.availableBags === 1 ? 'blood bag available' : 'blood bags available';
        card.append(group, bags, label);
        return card;
    }));
}

function renderActivity(entries) {
    if (entries.length === 0) {
        const empty = document.createElement('tr');
        const message = document.createElement('td');
        message.colSpan = 5;
        message.className = 'activity-empty';
        message.textContent = 'No inventory entries yet. Record a donation to get started.';
        empty.append(message);
        activityRows.replaceChildren(empty);
        return;
    }
    activityRows.replaceChildren(...entries.map((entry) => {
        const row = document.createElement('tr');
        const action = document.createElement('td');
        action.textContent = entry.action === 'DONATED' ? 'Donated' : 'Received by patient';
        const group = document.createElement('td');
        group.textContent = entry.bloodGroup;
        const bags = document.createElement('td');
        bags.textContent = entry.bags;
        const user = document.createElement('td');
        user.textContent = entry.recordedBy;
        const date = document.createElement('td');
        date.textContent = new Date(entry.recordedAt).toLocaleString();
        row.append(action, group, bags, user, date);
        return row;
    }));
}

logoutForm.addEventListener('submit', async (event) => {
    event.preventDefault();
    const button = logoutForm.querySelector('button[type="submit"]');
    button.disabled = true;
    try {
        const response = await fetch('/api/csrf');
        if (!response.ok) throw new Error('Could not prepare a secure sign-out. Please try again.');
        const csrf = await response.json();
        logoutCsrfToken.value = csrf.token;
        logoutForm.submit();
    } catch (error) {
        showPortalToast(error.message, true);
        button.disabled = false;
    }
});

document.querySelectorAll('.inventory-form').forEach((form) => {
    form.addEventListener('submit', async (event) => {
        event.preventDefault();
        const button = form.querySelector('button[type="submit"]');
        const formData = new FormData(form);
        button.disabled = true;
        try {
            const csrfResponse = await fetch('/api/csrf');
            if (!csrfResponse.ok) throw new Error('Could not prepare a secure inventory update. Please try again.');
            const csrf = await csrfResponse.json();
            const response = await fetch('/api/hospital/inventory', {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json',
                    'X-XSRF-TOKEN': csrf.token
                },
                body: JSON.stringify({
                    bloodGroup: formData.get('bloodGroup'),
                    bags: Number(formData.get('bags')),
                    action: form.dataset.action
                })
            });
            if (response.status === 401) {
                window.location.assign('/hospital-login.html');
                return;
            }
            if (!response.ok) {
                const detail = await response.text();
                let message = detail;
                try {
                    message = JSON.parse(detail).detail || detail;
                } catch {
                    message = detail;
                }
                throw new Error(message || `Request failed (${response.status})`);
            }
            form.reset();
            await loadInventory();
            showPortalToast(form.dataset.action === 'DONATED'
                ? 'Donation added to inventory.'
                : 'Received blood bags deducted from inventory.');
        } catch (error) {
            showPortalToast(`Could not update inventory: ${error.message}`, true);
        } finally {
            button.disabled = false;
        }
    });
});

loadInventory().catch((error) => {
    inventoryTotal.textContent = 'Inventory unavailable';
    stockGrid.replaceChildren(Object.assign(document.createElement('p'), {
        className: 'results-message is-error',
        textContent: `Could not load inventory: ${error.message}`
    }));
    activityRows.replaceChildren();
});
loadPendingDonations().catch((error) => {
    pendingDonations.replaceChildren(Object.assign(document.createElement('p'), {
        className: 'results-message is-error',
        textContent: `Could not load pending donations: ${error.message}`
    }));
});
