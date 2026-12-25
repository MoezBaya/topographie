/** Convertit une saisie ("148,34" ou "148.34") en nombre ; null si vide ou invalide. */
export function versNombre(texte) {
  if (texte === null || texte === undefined) return null;
  const s = String(texte).trim().replace(',', '.');
  if (s === '') return null;
  const n = Number(s);
  return Number.isFinite(n) ? n : null;
}

/** Affiche un nombre avec la virgule française pour l'édition. */
export function versTexte(nombre) {
  return nombre === null || nombre === undefined ? '' : String(nombre).replace('.', ',');
}

/** Formate un volume / une surface : 2 décimales, séparateur français. */
export function formaterVolume(valeur) {
  return Number(valeur ?? 0).toLocaleString('fr-FR', { minimumFractionDigits: 2, maximumFractionDigits: 3 });
}

/** Noms de profils distincts, dans l'ordre d'apparition. */
export function profilsDistincts(lignes) {
  const vus = [];
  lignes.forEach((l) => {
    const nom = (l.profil || '').trim().toUpperCase();
    if (nom && !vus.includes(nom)) vus.push(nom);
  });
  return vus;
}
