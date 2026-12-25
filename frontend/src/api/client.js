import axios from 'axios';

// Clé de stockage du JWT : à adapter si l'application hôte utilise un autre nom.
export const CLE_TOKEN = 'token';

const api = axios.create({ baseURL: '/v1/api/topographie' });

// Ajoute le JWT à chaque requête.
api.interceptors.request.use((config) => {
  try {
    const token = localStorage.getItem(CLE_TOKEN);
    if (token) config.headers.Authorization = `Bearer ${token}`;
  } catch {
    /* stockage indisponible : requête sans jeton */
  }
  return config;
});

/** Extrait un message lisible d'une erreur Axios (format ProblemDetail du backend). */
export function messageErreur(erreur) {
  const data = erreur?.response?.data;
  if (data?.erreurs) {
    return Object.entries(data.erreurs).map(([champ, msg]) => `${champ} : ${msg}`).join(' — ');
  }
  if (data?.detail) return data.detail;
  if (erreur?.response?.status === 401 || erreur?.response?.status === 403) {
    return "Accès refusé : vérifiez votre connexion et vos droits.";
  }
  return erreur?.message || 'Erreur inattendue';
}

export const extraireOcr = (fichier) => {
  const formData = new FormData();
  formData.append('image', fichier);
  return api.post('/ocr', formData).then((r) => r.data);
};

export const sauvegarderProfils = (projetId, profils) =>
  api.post('/profils', { projetId, profils }).then((r) => r.data);

export const calculerCubature = (payload) => api.post('/cubature', payload).then((r) => r.data);

export const listerCubatures = (projetId) =>
  api.get('/cubatures', { params: projetId ? { projetId } : {} }).then((r) => r.data);

export const obtenirCubature = (id) => api.get(`/cubatures/${id}`).then((r) => r.data);
