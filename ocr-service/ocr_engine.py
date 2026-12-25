"""
Moteur OCR pour fiches topographiques manuscrites.

Pipeline (PaddleOCR 3.x + PPStructureV3) :
  1. Décodage, redimensionnement et redressement de l'image ;
  2. Prétraitement léger (conserve les traits fins de l'écriture manuscrite) ;
  3. PPStructureV3 sans reconnaissance de formules ;
  4. Placement des textes dans la grille de la fiche, d'après les libellés G1/A/D1.

LIMITE : PaddleOCR est entraîné surtout sur l'imprimé. Sur de l'écriture
manuscrite le taux d'erreur reste élevé : le résultat doit toujours être relu
et corrigé par l'utilisateur.
"""
from __future__ import annotations

import logging
import re
import threading

import cv2
import numpy as np

logger = logging.getLogger("ocr_engine")

COTE_MAX = 2800
COTE_MIN = 1600


class TableNonDetecteeError(ValueError):
    """Aucun tableau n'a pu être détecté."""


def decoder_image(contenu: bytes) -> np.ndarray:
    """Décode un JPEG/PNG en image BGR. Lève ValueError si illisible."""
    tampon = np.frombuffer(contenu, dtype=np.uint8)
    image = cv2.imdecode(tampon, cv2.IMREAD_COLOR)
    if image is None:
        raise ValueError("Image illisible")
    return image


def redimensionner(image: np.ndarray) -> np.ndarray:
    """Ramène le plus grand côté entre COTE_MIN et COTE_MAX."""
    grand_cote = max(image.shape[:2])
    if grand_cote > COTE_MAX:
        echelle = COTE_MAX / grand_cote
        return cv2.resize(image, None, fx=echelle, fy=echelle, interpolation=cv2.INTER_AREA)
    if grand_cote < COTE_MIN:
        echelle = COTE_MIN / grand_cote
        return cv2.resize(image, None, fx=echelle, fy=echelle, interpolation=cv2.INTER_CUBIC)
    return image


def redresser(image: np.ndarray) -> np.ndarray:
    """Corrige une légère inclinaison (< 15°) d'après les traits horizontaux."""
    gris = cv2.cvtColor(image, cv2.COLOR_BGR2GRAY)
    bords = cv2.Canny(gris, 50, 150)
    traits = cv2.HoughLinesP(
        bords, 1, np.pi / 720, threshold=100,
        minLineLength=image.shape[1] // 5, maxLineGap=10,
    )
    if traits is None:
        return image

    angles = []
    for x1, y1, x2, y2 in traits.reshape(-1, 4):
        angle = np.degrees(np.arctan2(y2 - y1, x2 - x1))
        angle = (angle + 90) % 180 - 90
        if abs(angle) < 15:
            angles.append(angle)
    if not angles:
        return image

    angle = float(np.median(angles))
    logger.info("Inclinaison corrigée : %.2f degrés", angle)
    h, w = image.shape[:2]
    matrice = cv2.getRotationMatrix2D((w / 2, h / 2), angle, 1.0)
    return cv2.warpAffine(
        image, matrice, (w, h), flags=cv2.INTER_CUBIC, borderMode=cv2.BORDER_REPLICATE
    )


def pretraiter_leger(image: np.ndarray) -> np.ndarray:
    """
    Prétraitement doux : conserve les traits fins de l'écriture manuscrite.
    Un débruitage trop fort efface les traits fins.
    """
    gris = cv2.cvtColor(image, cv2.COLOR_BGR2GRAY)
    gris = cv2.fastNlMeansDenoising(gris, None, h=1.5, templateWindowSize=7, searchWindowSize=21)
    gris = cv2.GaussianBlur(gris, (3, 3), 0.5)
    return cv2.cvtColor(gris, cv2.COLOR_GRAY2BGR)


POSITIONS = ("G1", "A", "D1")


def lire_textes(table: dict) -> list[dict]:
    """Textes d'un tableau : centre, boîte et score."""
    ocr = table.get("table_ocr_pred", {})
    # PaddleX découpe certains textes entre cellules : rec_boxes et rec_texts
    # contiennent les morceaux, rec_scores et rec_polys les détections d'origine.
    zones = [
        (*np.min(p, axis=0), *np.max(p, axis=0), float(s))
        for p, s in zip(ocr.get("rec_polys", []), ocr.get("rec_scores", []))
    ]
    textes = []
    for boite, texte in zip(ocr.get("rec_boxes", []), ocr.get("rec_texts", [])):
        texte = str(texte).strip(" ,.")
        if not texte:
            continue
        x1, y1, x2, y2 = map(float, boite)

        def recouvrement(z):
            return (max(0.0, min(x2, z[2]) - max(x1, z[0]))
                    * max(0.0, min(y2, z[3]) - max(y1, z[1])))

        zone = max(zones, key=recouvrement, default=None)
        score = float(zone[4]) if zone and recouvrement(zone) > 0 else 0.0
        textes.append({"t": texte, "x": (x1 + x2) / 2, "y": (y1 + y2) / 2,
                       "boite": (int(x1), int(y1), int(x2), int(y2)), "score": score})
    return textes


def normaliser_cote(texte: str) -> str:
    """Rétablit la virgule d'une cote lue sans elle (14959 -> 149,59)."""
    s = texte.replace(" ", "")
    # La virgule manuscrite est souvent lue comme un « 1 » (145197 -> 145,97)
    if re.fullmatch(r"\d{3}1\d{2}", s):
        return f"{s[:3]},{s[4:]}"
    return f"{s[:3]},{s[3:]}" if re.fullmatch(r"\d{5}", s) else s


def normaliser_largeur(texte: str) -> str:
    """Met une largeur au format attendu par le backend (S,6 -> 5,60 ; 66 -> 6,60)."""
    s = texte.replace(" ", "").replace("S", "5").replace("s", "5").replace(".", ",")
    if re.fullmatch(r"[2-9]\d", s):  # virgule non lue
        s = f"{s[0]},{s[1]}"
    if not re.fullmatch(r"\d{1,2}(,\d{1,2})?", s):
        return texte
    return f"{float(s.replace(',', '.')):.2f}".replace(".", ",")


def construire_grille(textes: list[dict]) -> list[dict]:
    """
    Grille attendue par le backend : colonnes 0 Profil, 1 Position, 2 Largeur,
    3 Cote précédente, 4 Cote levée. Les libellés imprimés G1/A/D1 servent de repères.
    """
    reperes = sorted((t for t in textes if t["t"].upper() in POSITIONS), key=lambda t: t["y"])
    if len(reperes) < 6:
        raise TableNonDetecteeError("Libellés G1/A/D1 introuvables : reprenez la photo")

    pas = float(np.median(np.diff([t["y"] for t in reperes])))
    xs, ys = np.array([[t["x"], t["y"]] for t in reperes]).T
    garde = np.ones(len(reperes), dtype=bool)
    for _ in range(2):  # écarte les faux libellés hors de la colonne Position
        pente, origine = np.polyfit(ys[garde], xs[garde], 1)
        garde = np.abs(xs - (pente * ys + origine)) < pas
    reperes = [t for t, g in zip(reperes, garde) if g]

    # Numéro de chaque repère, en tenant compte des libellés non lus
    rangs = [0]
    for a, b in zip(reperes, reperes[1:]):
        rangs.append(rangs[-1] + max(1, round((b["y"] - a["y"]) / pas)))
    decalages = [(POSITIONS.index(t["t"].upper()) - r) % 3 for t, r in zip(reperes, rangs)]
    decalage = max(set(decalages), key=decalages.count)
    rangs = [r + decalage for r in rangs]
    nb = (max(rangs) // 3 + 1) * 3

    # Dans le repère redressé : v = hauteur de la ligne, u = position horizontale
    def v(t):
        return t["y"] + pente * t["x"]

    def u(t):
        return t["x"] - pente * t["y"]

    lignes_v = np.interp(range(nb), rangs, [v(t) for t in reperes])
    for r in range(nb):  # extrapole avant le premier et après le dernier repère
        if r < rangs[0]:
            lignes_v[r] = v(reperes[0]) - (rangs[0] - r) * pas
        elif r > rangs[-1]:
            lignes_v[r] = v(reperes[-1]) + (r - rangs[-1]) * pas
    u_position = float(np.median([u(t) for t in reperes]))

    cases: dict[tuple[int, int], list[dict]] = {}
    for t in textes:
        r = int(np.argmin(np.abs(lignes_v - v(t))))
        ecart = abs(lignes_v[r] - v(t))
        d = (u(t) - u_position) / pas  # distance à la colonne Position
        chiffre = any(c.isdigit() for c in t["t"])
        if -7 < d < -1.5 and ecart < 1.5 * pas:
            cle = (r // 3, 0)  # profil : commun au bloc de 3 lignes
        elif 2 < d < 6.5 and ecart < 1.5 * pas and chiffre:
            cle = (r // 3, 2)  # largeur : commune au bloc de 3 lignes
        elif 6.5 <= d < 11 and ecart < 0.6 * pas and chiffre:
            cle = (r, 3)
        elif 11 <= d < 15 and ecart < 0.6 * pas and chiffre:
            cle = (r, 4)
        else:
            continue
        cases.setdefault(cle, []).append(t)

    def cellule(ligne, colonne, texte, t):
        x1, y1, x2, y2 = t["boite"]
        return {"cellule": {"x": x1, "y": y1, "w": x2 - x1, "h": y2 - y1},
                "texte": texte, "confiance": round(t["score"], 4),
                "ligne": ligne, "colonne": colonne}

    resultat = []
    for r in range(nb):
        # Seules les lignes portant au moins une cote sont renvoyées
        if (r, 3) not in cases and (r, 4) not in cases:
            continue
        repere = min(reperes, key=lambda t: abs(v(t) - lignes_v[r]))
        for col, cle in ((0, (r // 3, 0)), (2, (r // 3, 2)), (3, (r, 3)), (4, (r, 4))):
            if cle in cases:
                # Le texte le plus long : évite les doublons dus au découpage
                t = max(cases[cle], key=lambda c: (len(c["t"]), c["score"]))
                texte = t["t"]
                if col == 2:
                    texte = normaliser_largeur(texte)
                elif col >= 3:
                    texte = normaliser_cote(texte)
                resultat.append(cellule(r, col, texte, t))
        resultat.append(cellule(r, 1, POSITIONS[r % 3], repere))
    return sorted(resultat, key=lambda c: (c["ligne"], c["colonne"]))


class MoteurOcr:
    """Enveloppe PPStructureV3 (initialisation paresseuse, accès sérialisé)."""

    def __init__(self) -> None:
        self._engine = None
        self._verrou = threading.Lock()

    def charger(self) -> None:
        """Charge PPStructureV3 (télécharge les poids au premier lancement)."""
        with self._verrou:
            if self._engine is None:
                from paddleocr import PPStructureV3
                logger.info("Chargement de PPStructureV3 (sans reconnaissance de formules)...")
                self._engine = PPStructureV3(
                    use_doc_orientation_classify=False,
                    use_doc_unwarping=False,
                    use_formula_recognition=False,
                    text_detection_model_name="PP-OCRv5_mobile_det",
                    text_recognition_model_name="PP-OCRv5_mobile_rec",
                )

    def extraire_tableau(self, contenu: bytes) -> list[dict]:
        """
        Retourne une liste de {cellule: {x, y, w, h}, texte, confiance, ligne, colonne}.
        Lève ValueError (image illisible) ou TableNonDetecteeError.
        """
        image = redimensionner(decoder_image(contenu))
        image = pretraiter_leger(redresser(image))

        self.charger()
        with self._verrou:
            resultats = list(self._engine.predict(
                image,
                use_ocr_results_with_table_cells=True,
                use_textline_orientation=False,
                use_seal_recognition=False,
                use_chart_recognition=False,
            ))

        textes: list[dict] = []
        for resultat in resultats:
            donnees = resultat.json
            if isinstance(donnees, dict) and "res" in donnees:
                donnees = donnees["res"]
            if not isinstance(donnees, dict):
                logger.warning("Format résultat inattendu : %s", type(donnees))
                continue
            for table in donnees.get("table_res_list", []):
                textes.extend(lire_textes(table))

        cellules = construire_grille(textes)
        if not cellules:
            raise TableNonDetecteeError("Aucune cote lue dans le tableau détecté")

        logger.info(
            "%d cellules, %d lignes",
            len(cellules), len({c["ligne"] for c in cellules}),
        )
        return cellules
