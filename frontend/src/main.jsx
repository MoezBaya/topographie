import React from 'react';
import ReactDOM from 'react-dom/client';
import { BrowserRouter } from 'react-router-dom';
import App from './App.jsx';
import { TopoProvider } from './context/TopoContext.jsx';
import './styles.css';

ReactDOM.createRoot(document.getElementById('root')).render(
  <React.StrictMode>
    <BrowserRouter>
      <TopoProvider>
        <App />
      </TopoProvider>
    </BrowserRouter>
  </React.StrictMode>,
);
