import { useState } from 'react';
import { CLE_TOKEN } from '../api/client.js';

/** Saisie manuelle du JWT, utile pour tester en autonome. */
export default function TokenBar() {
  const [valeur, setValeur] = useState(() => {
    try {
      return localStorage.getItem(CLE_TOKEN) || '';
    } catch {
      return '';
    }
  });

  const changer = (e) => {
    setValeur(e.target.value);
    try {
      localStorage.setItem(CLE_TOKEN, e.target.value.trim());
    } catch {
      /* ignoré */
    }
  };

  return (
    <label className="token">
      JWT
      <input type="password" value={valeur} onChange={changer} placeholder="coller le jeton" />
    </label>
  );
}
