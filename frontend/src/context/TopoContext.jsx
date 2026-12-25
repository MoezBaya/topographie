import { createContext, useContext, useMemo, useState } from 'react';

/**
 * État partagé entre les pages : projet courant et profils validés
 * (renvoyés par le backend après enregistrement).
 */
const TopoContext = createContext(null);

export function TopoProvider({ children }) {
  const [projetId, setProjetId] = useState('');
  const [profils, setProfils] = useState([]);

  const valeur = useMemo(() => ({ projetId, setProjetId, profils, setProfils }), [projetId, profils]);
  return <TopoContext.Provider value={valeur}>{children}</TopoContext.Provider>;
}

export function useTopo() {
  const ctx = useContext(TopoContext);
  if (!ctx) throw new Error('useTopo doit être utilisé dans <TopoProvider>');
  return ctx;
}
