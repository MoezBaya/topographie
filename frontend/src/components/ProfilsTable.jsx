const POSITIONS = ['G1', 'A', 'D1'];
const SEUIL_CONFIANCE = 0.6;

// Compteur plutôt que crypto.randomUUID() : ce dernier n'existe pas en HTTP hors localhost
// (cas d'un test depuis un téléphone sur le réseau local).
let compteur = 0;

/** Une ligne vide prête à être saisie. */
export function nouvelleLigne() {
  compteur += 1;
  return {
    cle: `ligne-${compteur}`,
    profil: '',
    position: '',
    largeurTotale: '',
    cotePrecedente: '',
    coteLevee: '',
    confiance: null,
  };
}

/**
 * Tableau éditable des profils. Les valeurs sont gardées en texte pour permettre
 * la saisie avec virgule ; la conversion en nombres se fait à la validation.
 * Les cellules à faible confiance OCR sont surlignées.
 */
export default function ProfilsTable({ lignes, onChange }) {
  const modifier = (cle, champ, valeur) =>
    onChange(lignes.map((l) => (l.cle === cle ? { ...l, [champ]: valeur } : l)));

  const supprimer = (cle) => onChange(lignes.filter((l) => l.cle !== cle));

  const ajouter = () => onChange([...lignes, nouvelleLigne()]);

  const classeConfiance = (c) => {
    if (c === null || c === undefined) return '';
    return c < SEUIL_CONFIANCE ? 'faible' : 'bonne';
  };

  const champ = (ligne, nom, props = {}) => (
    <input
      value={ligne[nom]}
      onChange={(e) => modifier(ligne.cle, nom, e.target.value)}
      aria-label={nom}
      {...props}
    />
  );

  return (
    <div className="tableau-conteneur">
      <table className="tableau">
        <thead>
          <tr>
            <th>Profil</th>
            <th>Position</th>
            <th>Largeur (m)</th>
            <th>Cote préc. (m)</th>
            <th>Cote levée (m)</th>
            <th>Confiance</th>
            <th />
          </tr>
        </thead>
        <tbody>
          {lignes.map((l) => (
            <tr key={l.cle} className={classeConfiance(l.confiance) === 'faible' ? 'ligne-faible' : ''}>
              <td>{champ(l, 'profil', { placeholder: 'P62', maxLength: 20 })}</td>
              <td>
                <select
                  value={l.position}
                  onChange={(e) => modifier(l.cle, 'position', e.target.value)}
                  aria-label="position"
                >
                  <option value="">—</option>
                  {POSITIONS.map((p) => (
                    <option key={p} value={p}>{p}</option>
                  ))}
                </select>
              </td>
              <td>{champ(l, 'largeurTotale', { inputMode: 'decimal', placeholder: '5,50' })}</td>
              <td>{champ(l, 'cotePrecedente', { inputMode: 'decimal', placeholder: '148,34' })}</td>
              <td>{champ(l, 'coteLevee', { inputMode: 'decimal', placeholder: '149,59' })}</td>
              <td>
                {l.confiance === null || l.confiance === undefined ? (
                  <span className="badge neutre">manuel</span>
                ) : (
                  <span className={`badge ${classeConfiance(l.confiance)}`}>
                    {Math.round(l.confiance * 100)} %
                  </span>
                )}
              </td>
              <td>
                <button type="button" className="lien-danger" onClick={() => supprimer(l.cle)} title="Supprimer la ligne">
                  ✕
                </button>
              </td>
            </tr>
          ))}
        </tbody>
      </table>
      <button type="button" className="secondaire" onClick={ajouter}>+ Ajouter une ligne</button>
    </div>
  );
}
