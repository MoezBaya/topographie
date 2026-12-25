import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { listerCubatures, messageErreur } from '../api/client.js';
import { formaterVolume } from '../utils/nombres.js';

export default function CubaturesListPage() {
  const [cubatures, setCubatures] = useState([]);
  const [filtre, setFiltre] = useState('');
  const [erreur, setErreur] = useState('');
  const [chargement, setChargement] = useState(true);

  useEffect(() => {
    let annule = false;
    setChargement(true);
    listerCubatures(filtre ? Number(filtre) : undefined)
      .then((data) => {
        if (!annule) {
          setCubatures(data);
          setErreur('');
        }
      })
      .catch((e) => !annule && setErreur(messageErreur(e)))
      .finally(() => !annule && setChargement(false));
    return () => {
      annule = true;
    };
  }, [filtre]);

  return (
    <div className="page">
      <h2>Historique des cubatures</h2>
      <label className="champ en-ligne">
        Filtrer par projet n°
        <input type="number" min="1" value={filtre} onChange={(e) => setFiltre(e.target.value)} />
      </label>

      {erreur && <p className="erreur" role="alert">{erreur}</p>}
      {chargement && <p>Chargement…</p>}
      {!chargement && !erreur && cubatures.length === 0 && <p>Aucune cubature enregistrée.</p>}

      {cubatures.length > 0 && (
        <div className="tableau-conteneur">
          <table className="tableau">
            <thead>
              <tr><th>Date</th><th>Nom</th><th>Projet</th><th>Déblai (m³)</th><th>Remblai (m³)</th><th>Total (m³)</th><th /></tr>
            </thead>
            <tbody>
              {cubatures.map((c) => (
                <tr key={c.id}>
                  <td>{new Date(c.dateCalcul).toLocaleString('fr-FR')}</td>
                  <td>{c.nom}</td>
                  <td>{c.projetId}</td>
                  <td>{formaterVolume(c.volumeDeblai)}</td>
                  <td>{formaterVolume(c.volumeRemblai)}</td>
                  <td>{formaterVolume(c.volumeTotal)}</td>
                  <td><Link to={`/cubatures/${c.id}`}>Détails</Link></td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}
