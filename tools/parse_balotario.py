"""Parse the official MTC A-I balotario PDF into a structured JSON file.

Extracts the 200 questions (statement, 4 alternatives, correct answer) and the
signal images embedded next to each question.

Usage: python3 parse_balotario.py
Outputs: tools/out/balotario_raw.json and tools/out/img/q<N>.png
"""
import json
import os
import re

import pymupdf

HERE = os.path.dirname(os.path.abspath(__file__))
SRC = os.path.join(HERE, "source", "balotario_a1.pdf")
OUT = os.path.join(HERE, "out")
IMG = os.path.join(OUT, "img")


def clean(s):
    if s is None:
        return ""
    s = s.replace("\n", " ")
    s = s.replace("¿", "\"") if s.count("¿") >= 2 and "?" not in s else s
    s = re.sub(r"\s+", " ", s).strip()
    return s


def strip_letter(s):
    return re.sub(r"^[a-dA-D]\)\s*", "", s).strip()


def main():
    os.makedirs(IMG, exist_ok=True)
    doc = pymupdf.open(SRC)
    questions = {}
    rows_bbox = []  # (page, qnum, bbox)
    for pno, page in enumerate(doc):
        tabs = page.find_tables()
        for tab in tabs.tables:
            data = tab.extract()
            for ridx, row in enumerate(data):
                if not row or row[0] is None:
                    continue
                num = clean(row[0])
                if not num.isdigit():
                    continue
                n = int(num)
                cells = [clean(c) for c in row]
                # Table has merged/empty columns; the last 7 are always:
                # tema, descripcion, alt1, alt2, alt3, alt4, respuesta
                if len(cells) < 8:
                    print("WARN short row", n, cells)
                    continue
                tail = cells[-7:]
                questions[n] = {
                    "id": n,
                    "materia": cells[1],
                    "tema": tail[0],
                    "statement": tail[1],
                    "options": [strip_letter(c) for c in tail[2:6]],
                    "answer": tail[6].lower().strip()[:1],
                    "page": pno + 1,
                }
                try:
                    rb = tab.rows[ridx].bbox
                    rows_bbox.append((pno, n, pymupdf.Rect(rb)))
                except Exception as e:  # noqa: BLE001
                    print("WARN bbox", n, e)

    # Images: map each image to the question row whose bbox contains its center.
    for pno, page in enumerate(doc):
        for info in page.get_image_info(xrefs=True):
            r = pymupdf.Rect(info["bbox"])
            c = pymupdf.Point((r.x0 + r.x1) / 2, (r.y0 + r.y1) / 2)
            match = [n for (p, n, b) in rows_bbox if p == pno and b.contains(c)]
            if not match:
                print("WARN unmatched image page", pno + 1, r)
                continue
            n = match[0]
            pix = pymupdf.Pixmap(doc, info["xref"])
            if pix.alpha or pix.n - pix.alpha > 3:
                pix = pymupdf.Pixmap(pymupdf.csRGB, pix)
            name = f"q{n:03d}.png"
            if "image" in questions[n]:
                name = f"q{n:03d}_{len(questions[n].get('extra', [])) + 2}.png"
                questions[n].setdefault("extra", []).append(name)
            else:
                questions[n]["image"] = name
            pix.save(os.path.join(IMG, name))

    missing = [i for i in range(1, 201) if i not in questions]
    print("parsed", len(questions), "missing", missing)
    bad = [q["id"] for q in questions.values() if q["answer"] not in "abcd" or not q["answer"]]
    print("bad answers", bad)
    with open(os.path.join(OUT, "balotario_raw.json"), "w", encoding="utf-8") as f:
        json.dump([questions[k] for k in sorted(questions)], f, ensure_ascii=False, indent=1)


if __name__ == "__main__":
    main()
