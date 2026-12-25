import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { extraireOcr, messageErreur, sauvegarderProfils } from '../api/client.js';
import ProfilsTable, { nouvelleLigne } from '../components/ProfilsTable.jsx';
import { useTopo } from '../context/TopoContext.jsx';
import { versNombre, versTexte } from '../utils/nombres.js';

const TAILLE_MAX = 10 * 1024 * 1024; // 10 Mo
const TYPES = ['image/jpeg', 'image/png'];

export default function UploadPage() {
  const navigate = useNavigate();
  const { projetId, setProjetId, setProfils } = useTopo();

  const [fichier, setFichier] = useState(null);
  const [apercu, setApercu] = useState(null);
  const [lignes, setLignes] = useState([]);
  const [avertissement, setAvertissement] = useState('');
  const [erreur, setErreur] = useState('');
  const [enCours, setEnCours] = useState(false);

  // Aperçu de l'image ; l'URL est libérée au changement de fichier.
  useEffect(() => {
    if (!fichier) {
      setApercu(null);
      return undefined;
    }
    const url = URL.createObjectURL(fichier);
    setApercu(url);
    return () => URL.revokeObjectURL(url);
  }, [fichier]);

  const choisirFichier = (e) => {
    const f = e.target.files?.[0];
    setErreur('');
    if (!f) return;
    if (!TYPES.includes(f.type)) {
      setErreur('Format non accepté : JPEG ou PNG uniquement.');
      return;
    }
    if (f.size > TAILLE_MAX) {
      setErreur("L'image dépasse 10 Mo.");
      return;
    }
    setFichier(f);
    setLignes([]);
  };

  const extraire = async () => {
    if (!fichier) return;
    setEnCours(true);
    setErreur('');
    try {
      const reponse = await extraireOcr(fichier);
      setAvertissement(reponse.avertissement);
      setLignes(
        reponse.lignes.map((l) => ({
          ...nouvelleLigne(),
          profil: l.profil ?? '',
          position: l.position ?? '',
          largeurTotale: versTexte(l.largeurTotale),
          cotePrecedente: versTexte(l.cotePrecedente),
          coteLevee: versTexte(l.coteLevee),
          confiance: l.confiance,
        })),
      );
      if (reponse.lignes.length === 0) {
        setErreur("Aucune ligne n'a été reconnue. Vous pouvez saisir les valeurs manuellement.");
      }
    } catch (e) {
      setErreur(messageErreur(e));
    } finally {
      setEnCours(false);
    }
  };

  const valider = async () => {
    setErreur('');
    if (!projetId) {
      setErreur('Indiquez le numéro du projet.');
      return;
    }
    const incompletes = lignes.filter((l) => !l.profil.trim() || !l.position);
    if (lignes.length === 0 || incompletes.length > 0) {
      setErreur('Chaque ligne doit avoir un profil et une position (G1, A ou D1).');
      return;
    }
    // Un texte non vide mais non numérique est refusé plutôt que silencieusement ignoré.
    const champsNumeriques = ['largeurTotale', 'cotePrecedente', 'coteLevee'];
    const invalide = lignes.find((l) =>
      champsNumeriques.some((c) => l[c].trim() !== '' && versNombre(l[c]) === null));
    if (invalide) {
      setErreur(`Valeur numérique invalide sur la ligne du profil ${invalide.profil}.`);
      return;
    }

    const payload = lignes.map((l) => ({
      profil: l.profil.trim(),
      position: l.position,
      largeurTotale: versNombre(l.largeurTotale),
      cotePrecedente: versNombre(l.cotePrecedente),
      coteLevee: versNombre(l.coteLevee),
      confianceOcr: l.confiance,
    }));

    setEnCours(true);
    try {
      const sauves = await sauvegarderProfils(Number(projetId), payload);
      setProfils(sauves);
      navigate('/cubature');
    } catch (e) {
      setErreur(messageErreur(e));
    } finally {
      setEnCours(false);
    }
  };

  return (
    <div className="page">
      <h2>Photo de la fiche</h2>
      <div className="bloc">
        <label className="champ">
          Projet n°
          <input
            type="number"
            min="1"
            value={projetId}
            onChange={(e) => setProjetId(e.target.value)}
            placeholder="ex. 12"
          />
        </label>
        <label className="champ">
          Image (JPEG ou PNG, 10 Mo max)
          {/* capture="environment" ouvre directement l'appareil photo arrière sur mobile */}
          <input type="file" accept="image/jpeg,image/png" capture="environment" onChange={choisirFichier} />
        </label>
        {apercu && <img className="apercu" src={apercu} alt="Aperçu de la fiche topographique" />}
        <button type="button" onClick={extraire} disabled={!fichier || enCours}>
          {enCours ? 'Analyse en cours…' : 'Extraire'}
        </button>
      </div>

      {erreur && <p className="erreur" role="alert">{erreur}</p>}

      {lignes.length > 0 && (
        <div className="bloc">
          <h2>Vérifier et corriger</h2>
          {avertissement && <p className="avertissement">{avertissement}</p>}
          <p className="note">Les lignes surlignées ont une faible confiance de lecture : vérifiez-les en priorité.</p>
          <ProfilsTable lignes={lignes} onChange={setLignes} />
          <button type="button" onClick={valider} disabled={enCours}>
            Valider et enregistrer
          </button>
        </div>
      )}
    </div>
  );
}
