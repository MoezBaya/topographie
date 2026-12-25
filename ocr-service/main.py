"""
Service OCR (FastAPI) appelé par Spring Boot.

Lancement : uvicorn main:app --host 127.0.0.1 --port 8000
Le service n'est destiné qu'à un usage local : ne pas l'exposer sur le réseau.
"""
from __future__ import annotations

import logging
from contextlib import asynccontextmanager

from fastapi import FastAPI, File, HTTPException, UploadFile
from pydantic import BaseModel

from ocr_engine import MoteurOcr, TableNonDetecteeError

logging.basicConfig(level=logging.INFO, format="%(asctime)s %(levelname)s %(name)s : %(message)s")
logger = logging.getLogger("ocr-service")

TAILLE_MAX_OCTETS = 10 * 1024 * 1024  # 10 Mo
TYPES_ACCEPTES = {"image/jpeg", "image/png"}

moteur = MoteurOcr()


@asynccontextmanager
async def cycle_de_vie(_: FastAPI):
    # Préchargement : évite que la première requête paie le chargement du modèle.
    try:
        moteur.charger()
    except Exception:  # noqa: BLE001 - le service démarre quand même, l'erreur sera remontée à l'appel
        logger.exception("Préchargement de PaddleOCR impossible")
    yield


app = FastAPI(title="Service OCR topographie", version="1.0.0", lifespan=cycle_de_vie)


class Boite(BaseModel):
    x: int
    y: int
    w: int
    h: int


class CelluleOut(BaseModel):
    cellule: Boite
    texte: str
    confiance: float
    ligne: int      # indice de ligne dans la grille (0 = en-tête)
    colonne: int    # indice de colonne (0 = Profil, 1 = Position, ...)


def _signature_valide(contenu: bytes) -> bool:
    """Vérifie la signature réelle du fichier (le Content-Type est falsifiable)."""
    return contenu[:3] == b"\xff\xd8\xff" or contenu[:4] == b"\x89PNG"


@app.get("/health")
def sante() -> dict:
    return {"statut": "ok"}


@app.post("/ocr", response_model=list[CelluleOut])
def ocr_table(file: UploadFile = File(...)) -> list[dict]:
    """Reçoit une photo de tableau, retourne les cellules lues."""
    if file.content_type not in TYPES_ACCEPTES:
        raise HTTPException(status_code=415, detail="Types acceptés : JPEG, PNG")

    contenu = file.file.read(TAILLE_MAX_OCTETS + 1)
    if len(contenu) > TAILLE_MAX_OCTETS:
        raise HTTPException(status_code=413, detail="Image supérieure à 10 Mo")
    if not _signature_valide(contenu):
        raise HTTPException(status_code=422, detail="Le fichier n'est pas une image JPEG/PNG valide")

    try:
        return moteur.extraire_tableau(contenu)
    except TableNonDetecteeError as e:
        raise HTTPException(status_code=422, detail=str(e)) from e
    except ValueError as e:
        raise HTTPException(status_code=422, detail=str(e)) from e
    except Exception as e:  # noqa: BLE001
        logger.exception("Erreur OCR inattendue")
        raise HTTPException(status_code=500, detail="Erreur interne du moteur OCR") from e
