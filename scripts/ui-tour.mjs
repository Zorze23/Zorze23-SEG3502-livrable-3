// Parcours de l'interface dans Chromium (Playwright) contre l'application lancée par docker compose.
// Enregistre des captures d'écran dans ui-screenshots/ et échoue si une étape ou la console signale une erreur.
import { chromium } from 'playwright';
import { mkdirSync } from 'node:fs';

const BASE = process.env.BASE ?? 'http://localhost:4200';
const OUT = 'ui-screenshots';
mkdirSync(OUT, { recursive: true });

const browser = await chromium.launch();
const context = await browser.newContext({ viewport: { width: 1280, height: 860 }, locale: 'fr-CA' });
const page = await context.newPage();
const errors = [];
page.on('pageerror', (e) => errors.push(`pageerror: ${e.message}`));
page.on('console', (m) => { if (m.type() === 'error' && !/401|403|422/.test(m.text())) errors.push(`console: ${m.text()}`); });

let n = 0;
const shot = async (name) => {
  await page.waitForTimeout(400);
  await page.screenshot({ path: `${OUT}/${String(++n).padStart(2, '0')}-${name}.png`, fullPage: true });
  console.log(`capture ${name}`);
};
const login = async (email, password) => {
  await page.goto(`${BASE}/connexion`);
  await page.fill('#email', email);
  await page.fill('#password', password);
  await page.click('button[type=submit]');
  await page.waitForURL((u) => !u.pathname.startsWith('/connexion'));
};
const logout = async () => {
  await page.click('text=Se déconnecter');
  await page.waitForURL(/connexion/);
};
page.on('dialog', async (d) => (d.type() === 'prompt' ? d.accept('Avis de verglas') : d.accept()));

// Visiteur
await page.goto(BASE);
await page.waitForSelector('app-hike-card');
await shot('visiteur-randonnees');
await page.fill('#trailName', 'zzz-introuvable');
await page.click('text=Rechercher');
await page.waitForSelector('text=Aucune randonnée ouverte');
await page.click('button[title=Effacer]');
await page.waitForSelector('app-hike-card');
await page.goto(`${BASE}/inscription`);
await shot('enregistrer-randonneur');

// Connexion refusée puis organisateur
await page.goto(`${BASE}/connexion`);
await page.fill('#email', 'organisateur@cairn-club.ca');
await page.fill('#password', 'mauvais');
await page.click('button[type=submit]');
await page.waitForSelector('.alert-danger');
await shot('connexion-refusee');
await login('organisateur@cairn-club.ca', 'Organisateur2026!');
await page.waitForSelector('text=Créer une randonnée');
await shot('organisateur-connecte');

// Créer une randonnée
await page.goto(`${BASE}/randonnees/nouvelle`);
await page.waitForSelector('#trail option[value="CCN-CV-53"]', { state: 'attached' });
await page.fill('#title', 'Randonnée créée par le parcours UI');
await page.selectOption('#trail', 'CCN-CV-53');
await page.fill('#description', 'Boucle du trottoir de bois de la Mer-Bleue.');
const iso = (d) => new Date(Date.now() + d * 3600e3 - new Date().getTimezoneOffset() * 60e3).toISOString().slice(0, 16);
await page.fill('#startsAt', iso(72));
await page.fill('#deadline', iso(48));
await page.fill('#capacity', '1');
await shot('creer-randonnee-formulaire');
await page.click('button[type=submit]');
await page.waitForURL(/randonnees\/gestion/);
await page.waitForSelector('text=Randonnée créée par le parcours UI');
await shot('gerer-randonnees');
await logout();
await shot('deconnexion');

// Randonneur : s'inscrire, liste d'attente, mes inscriptions, profil
await login('randonneur@cairn-club.ca', 'Randonneur2026!');
await page.waitForSelector('app-hike-card');
const card = page.locator('app-hike-card', { hasText: 'Randonnée créée par le parcours UI' });
await card.locator('button').click();
await page.waitForSelector('.alert-success');
await shot('inscription-confirmee');
await page.goto(`${BASE}/mes-inscriptions`);
await page.waitForSelector('text=Confirmée');
await shot('mes-inscriptions');
await page.goto(`${BASE}/profil`);
await page.waitForSelector('#name');
await shot('mon-profil');
await logout();

await login('randonneuse@cairn-club.ca', 'Randonneur2026!');
await page.locator('app-hike-card', { hasText: 'Randonnée créée par le parcours UI' }).locator('button').click();
await page.waitForSelector("text=liste d'attente");
await shot('liste-attente');
await logout();

// Administrateur
await login('admin@cairn-club.ca', 'Admin2026!');
await page.goto(`${BASE}/admin/randonneurs`);
await page.waitForSelector('text=randonneur@cairn-club.ca');
await shot('admin-randonneurs');
await page.goto(`${BASE}/admin/rapport`);
await page.waitForSelector('#trail option[value="CCN-CV-53"]', { state: 'attached' });
await page.selectOption('#trail', 'CCN-CV-53');
await page.click('button[type=submit]');
await page.waitForSelector('text=participants');
await shot('rapport-utilisation');
await page.goto(`${BASE}/admin/outils`);
await page.waitForSelector('text=Horloge du système');
await page.fill('input[name=hours]', '49');
await page.click('text=/Avancer de/');
await page.waitForSelector('.alert-info');
await shot('planificateur');
await page.goto(`${BASE}/randonnees/gestion`);
await page.waitForSelector('text=Toutes les randonnées');
await shot('admin-gerer-randonnees');
await page.goto(`${BASE}/admin/outils`);
await page.click("text=Revenir à l'heure réelle");
await logout();

// Page protégée sans connexion : retour à la connexion
await page.goto(`${BASE}/mes-inscriptions`);
await page.waitForURL(/connexion\?retour/);

await browser.close();
if (errors.length) {
  console.error(errors.join('\n'));
  process.exit(1);
}
console.log(`Parcours de l'interface réussi (${n} captures).`);
