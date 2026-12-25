import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { messageErreur, obtenirCubature } from '../api/client.js';
import ResultatCubature from '../components/ResultatCubature.jsx';

export default function CubatureDetailPage() {
  const { id } = useParams();
  const [reponse, setReponse] = useState(null);
  const [erreur, setErreur] = useState('');

  useEffect(() => {
    let annule = false;
    obtenirCubature(id)
      .then((data) => !annule && setReponse(data))
      .catch((e) => !annule && setErreur(messageErreur(e)));
    return () => {
      annule = true;
    };
  }, [id]);

  return (
    <div className="page">
      <p><Link to="/cubatures">← Retour à la liste</Link></p>
      {erreur && <p className="erreur" role="alert">{erreur}</p>}
      {!reponse && !erreur && <p>Chargement…</p>}
      {reponse && <ResultatCubature cubature={reponse.cubature} hypothese={reponse.hypothese} />}
    </div>
  );
}
