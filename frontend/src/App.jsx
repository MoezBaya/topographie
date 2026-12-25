import { NavLink, Navigate, Route, Routes } from 'react-router-dom';
import UploadPage from './pages/UploadPage.jsx';
import CubaturePage from './pages/CubaturePage.jsx';
import CubaturesListPage from './pages/CubaturesListPage.jsx';
import CubatureDetailPage from './pages/CubatureDetailPage.jsx';
import TokenBar from './components/TokenBar.jsx';

export default function App() {
  const lien = ({ isActive }) => (isActive ? 'actif' : undefined);
  return (
    <>
      <header className="entete">
        <h1>Fiche topographique</h1>
        <nav>
          <NavLink to="/upload" className={lien}>1. Photo &amp; OCR</NavLink>
          <NavLink to="/cubature" className={lien}>2. Cubature</NavLink>
          <NavLink to="/cubatures" className={lien}>3. Historique</NavLink>
        </nav>
        {/* À retirer si l'application hôte gère déjà la connexion JWT. */}
        <TokenBar />
      </header>
      <main>
        <Routes>
          <Route path="/" element={<Navigate to="/upload" replace />} />
          <Route path="/upload" element={<UploadPage />} />
          <Route path="/cubature" element={<CubaturePage />} />
          <Route path="/cubatures" element={<CubaturesListPage />} />
          <Route path="/cubatures/:id" element={<CubatureDetailPage />} />
          <Route path="*" element={<p>Page introuvable.</p>} />
        </Routes>
      </main>
    </>
  );
}
