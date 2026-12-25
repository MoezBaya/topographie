import { formaterVolume } from '../utils/nombres.js';

/** Affichage des volumes et du détail par segment d'une cubature. */
export default function ResultatCubature({ cubature, hypothese }) {
  return (
    <section className="resultat">
      <h3>{cubature.nom}</h3>
      <div className="cartes">
        <div className="carte deblai">
          <span>Déblai</span>
          <strong>{formaterVolume(cubature.volumeDeblai)} m³</strong>
        </div>
        <div className="carte remblai">
          <span>Remblai</span>
          <strong>{formaterVolume(cubature.volumeRemblai)} m³</strong>
        </div>
        <div className="carte total">
          <span>Total remué</span>
          <strong>{formaterVolume(cubature.volumeTotal)} m³</strong>
        </div>
        <div className="carte net">
          <span>Bilan (déblai − remblai)</span>
          <strong>{formaterVolume(cubature.volumeNet)} m³</strong>
        </div>
      </div>

      {cubature.details?.length > 0 && (
        <div className="tableau-conteneur">
          <table className="tableau">
            <thead>
              <tr>
                <th>Segment</th>
                <th>Distance (m)</th>
                <th>S déblai (m²)</th>
                <th>S remblai (m²)</th>
                <th>V déblai (m³)</th>
                <th>V remblai (m³)</th>
              </tr>
            </thead>
            <tbody>
              {cubature.details.map((d) => (
                <tr key={`${d.profilDebut}-${d.profilFin}`}>
                  <td>{d.profilDebut} → {d.profilFin}</td>
                  <td>{formaterVolume(d.distance)}</td>
                  <td>{formaterVolume(d.surfaceDeblaiDebut)} / {formaterVolume(d.surfaceDeblaiFin)}</td>
                  <td>{formaterVolume(d.surfaceRemblaiDebut)} / {formaterVolume(d.surfaceRemblaiFin)}</td>
                  <td>{formaterVolume(d.volumeDeblai)}</td>
                  <td>{formaterVolume(d.volumeRemblai)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
      {hypothese && <p className="note">{hypothese}</p>}
    </section>
  );
}
