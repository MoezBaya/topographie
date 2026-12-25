import { useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import { calculerCubature, messageErreur } from '../api/client.js';
import ResultatCubature from '../components/ResultatCubature.jsx';
import { useTopo } from '../context/TopoContext.jsx';
import { profilsDistincts, versNombre, versTexte } from '../utils/nombres.js';

export default function CubaturePage() {
  const { projetId, profils } = useTopo();
  const noms = useMemo(() => profilsDistincts(profils), [profils]);

  // Une distance entre chaque paire de profils consécutifs : n profils → n-1 distances.
  const [distances, setDistances] = useState({});
  const [uniforme, setUniforme] = useState('');
  const [nom, setNom] = useState('');
  const [resultat, setResultat] = useState(null);
  const [erreur, setErreur] = useState('');
  const [enCours, setEnCours] = useState(false);

  if (profils.length === 0) {
    return (
      <div className="page">
        <h2>Cubature</h2>
        <p>Aucun profil validé. <Link to="/upload">Commencez par extraire et valider une fiche.</Link></p>
      </div>
    );
  }

  const paires = noms.slice(0, -1).map((debut, i) => ({ cle: `${debut}-${noms[i + 1]}`, debut, fin: noms[i + 1] }));

  const appliquerUniforme = () => {
    const v = versNombre(uniforme);
    if (v === null || v <= 0) return;
    setDistances(Object.fromEntries(paires.map((p) => [p.cle, versTexte(v)])));
  };

  const calculer = async () => {
    setErreur('');
    const valeurs = paires.map((p) => versNombre(distances[p.cle]));
    if (valeurs.some((v) => v === null || v <= 0)) {
      setErreur('Renseignez une distance strictement positive entre chaque paire de profils.');
      return;
    }
    setEnCours(true);
    try {
      const reponse = await calculerCubature({
        projetId: Number(projetId),
        nom: nom.trim() || null,
        profils: profils.map(({ id, profil, position, largeurTotale, cotePrecedente, coteLevee, confianceOcr }) => ({
          id, profil, position, largeurTotale, cotePrecedente, coteLevee, confianceOcr,
        })),
        distances: valeurs,
      });
      setResultat(reponse);
    } catch (e) {
      setErreur(messageErreur(e));
      setResultat(null);
    } finally {
      setEnCours(false);
    }
  };

  return (
    <div className="page">
      <h2>Cubature — projet {projetId}</h2>

      <div className="bloc">
        <h3>Profils validés ({profils.length} lignes, {noms.length} profils)</h3>
        <div className="tableau-conteneur">
          <table className="tableau compact">
            <thead>
              <tr><th>Profil</th><th>Pos.</th><th>Largeur</th><th>Cote préc.</th><th>Cote levée</th><th>Différence</th></tr>
            </thead>
            <tbody>
              {profils.map((p) => (
                <tr key={p.id ?? `${p.profil}-${p.position}`}>
                  <td>{p.profil}</td>
                  <td>{p.position}</td>
                  <td>{versTexte(p.largeurTotale)}</td>
                  <td>{versTexte(p.cotePrecedente)}</td>
                  <td>{versTexte(p.coteLevee)}</td>
                  <td>
                    {p.coteLevee != null && p.cotePrecedente != null
                      ? versTexte(Math.round((p.coteLevee - p.cotePrecedente) * 1000) / 1000)
                      : '—'}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>

      <div className="bloc">
        <h3>Distances entre profils (m)</h3>
        {paires.length === 0 ? (
          <p className="erreur">Au moins deux profils distincts sont nécessaires.</p>
        ) : (
          <>
            <div className="rangee">
              <label className="champ en-ligne">
                Même distance partout
                <input value={uniforme} inputMode="decimal" onChange={(e) => setUniforme(e.target.value)} placeholder="20" />
              </label>
              <button type="button" className="secondaire" onClick={appliquerUniforme}>Appliquer</button>
            </div>
            <div className="grille-distances">
              {paires.map((p) => (
                <label key={p.cle} className="champ">
                  {p.debut} → {p.fin}
                  <input
                    value={distances[p.cle] ?? ''}
                    inputMode="decimal"
                    onChange={(e) => setDistances({ ...distances, [p.cle]: e.target.value })}
                    placeholder="m"
                  />
                </label>
              ))}
            </div>
          </>
        )}
        <label className="champ">
          Nom de la cubature (facultatif)
          <input value={nom} maxLength={150} onChange={(e) => setNom(e.target.value)} />
        </label>
        <button type="button" onClick={calculer} disabled={enCours || paires.length === 0}>
          {enCours ? 'Calcul…' : 'Calculer volume'}
        </button>
      </div>

      {erreur && <p className="erreur" role="alert">{erreur}</p>}
      {resultat && <ResultatCubature cubature={resultat.cubature} hypothese={resultat.hypothese} />}
    </div>
  );
}
