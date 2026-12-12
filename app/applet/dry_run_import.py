import os
import glob
import re
import csv
import urllib.request
import json
import random
import fitz # PyMuPDF
from PIL import Image
import pytesseract

SUPABASE_URL = "https://tvzlkamwdxtjespmoteg.supabase.co"
SUPABASE_ANON_KEY = "sb_publishable_C2ll8oB09Y8kq2MMkNnUfg_adgeKPFc"

def normalize_en(text):
    if not text:
        return ""
    text = text.lower()
    text = re.sub(r'[^\w\s]', ' ', text)
    return re.sub(r'\s+', ' ', text).strip()

def normalize_ar(text):
    if not text:
        return ""
    text = re.sub(r'[\u064b-\u0652]', '', text)
    text = re.sub(r'[أإآٱ]', 'ا', text)
    text = re.sub(r'[ىي]', 'ي', text)
    text = re.sub(r'ة', 'ه', text)
    text = re.sub(r'[^\w\s\u0600-\u06ff]', ' ', text)
    return re.sub(r'\s+', ' ', text).strip()

def normalize_price(price_str):
    if not price_str:
        return None
    cleaned = re.sub(r'[^\d.]', '', price_str)
    try:
        return float(cleaned)
    except ValueError:
        return None

def fetch_all_products():
    print("Fetching products from Supabase...")
    all_products = []
    limit = 1000
    offset = 0
    while True:
        url = f"{SUPABASE_URL}/rest/v1/products?select=id,code,name_ar,name_en,price,image_url&limit={limit}&offset={offset}"
        req = urllib.request.Request(
            url,
            headers={
                "apikey": SUPABASE_ANON_KEY,
                "Authorization": f"Bearer {SUPABASE_ANON_KEY}",
                "Accept": "application/json"
            }
        )
        try:
            with urllib.request.urlopen(req) as resp:
                batch = json.loads(resp.read().decode('utf-8'))
                if not batch:
                    break
                all_products.extend(batch)
                if len(batch) < limit:
                    break
                offset += limit
        except Exception as e:
            break
    print(f"Total products fetched: {len(all_products)}")
    return all_products

def run_dry_run():
    pdf_files = glob.glob('public/assets/aistudio/*.pdf')
    if not pdf_files:
        print("No PDF file found.")
        return
    pdf_path = os.path.abspath(pdf_files[0])
    print(f"Opening PDF: {pdf_path}")
    doc = fitz.open(pdf_path)
    
    products = fetch_all_products()
    prod_map = []
    for p in products:
        prod_map.append({
            'id': p.get('id'),
            'code': p.get('code'),
            'name_ar': p.get('name_ar', ''),
            'name_en': p.get('name_en', ''),
            'norm_en': normalize_en(p.get('name_en', '')),
            'norm_ar': normalize_ar(p.get('name_ar', '')),
            'price': float(p.get('price') or 0.0),
        })

    cards_read = 0
    matched_high = 0
    ambiguous = 0
    unmatched = 0

    applied_rows = []
    review_rows = []

    # PDF pages 2 to 4 -> 0-indexed pages 1, 2, 3 (72 cards total)
    pages_to_process = [1, 2, 3]

    zoom = 200 / 72
    mat = fitz.Matrix(zoom, zoom)

    os.makedirs("temp_crops", exist_ok=True)

    print("Processing pages 2 to 4 (dry-run mode)...")
    for p_idx in pages_to_process:
        if p_idx >= len(doc):
            continue
        page = doc[p_idx]
        print(f"Rendering PDF page {p_idx+1} at 200 DPI...")
        pix = page.get_pixmap(matrix=mat)
        img = Image.frombytes("RGB", [pix.width, pix.height], pix.samples)
        w, h = img.size

        col_w = w / 4.0
        row_h = h / 6.0

        for r in range(6):
            for c in range(4):
                cards_read += 1
                x0 = int(c * col_w + 10)
                y0 = int(r * row_h + 10)
                x1 = int((c + 1) * col_w - 10)
                y1 = int((r + 1) * row_h - 10)
                
                card_img = img.crop((x0, y0, x1, y1))
                cw, ch = card_img.size
                photo_crop = card_img.crop((0, 0, cw, int(ch * 0.55)))
                text_crop = card_img.crop((0, int(ch * 0.55), cw, ch))

                ocr_text = pytesseract.image_to_string(text_crop, lang='eng+ara').strip()
                lines = [l.strip() for l in ocr_text.split('\n') if l.strip()]
                
                extracted_price = None
                extracted_en = ""
                extracted_ar = ""

                for line in lines:
                    p_val = normalize_price(line)
                    if p_val is not None and p_val > 0 and extracted_price is None:
                        extracted_price = p_val
                    elif re.search(r'[a-zA-Z]{2,}', line):
                        if not extracted_en:
                            extracted_en = line
                    elif re.search(r'[\u0600-\u06ff]', line):
                        if not extracted_ar:
                            extracted_ar = line

                norm_ocr_en = normalize_en(extracted_en)
                norm_ocr_ar = normalize_ar(extracted_ar)

                matched_prod = None
                is_ambiguous = False

                if norm_ocr_en:
                    candidates = [p for p in prod_map if p['norm_en'] == norm_ocr_en]
                    if extracted_price is not None:
                        price_matches = [c for c in candidates if abs(c['price'] - extracted_price) < 0.1]
                        if len(price_matches) == 1:
                            matched_prod = price_matches[0]
                        elif len(price_matches) > 1:
                            if norm_ocr_ar:
                                ar_matches = [c for c in price_matches if c['norm_ar'] == norm_ocr_ar]
                                if len(ar_matches) == 1:
                                    matched_prod = ar_matches[0]
                                else:
                                    is_ambiguous = True
                            else:
                                is_ambiguous = True
                        elif len(candidates) == 1:
                            matched_prod = candidates[0]
                        else:
                            unmatched += 1
                    else:
                        if len(candidates) == 1:
                            matched_prod = candidates[0]
                        elif len(candidates) > 1:
                            is_ambiguous = True
                        else:
                            unmatched += 1
                else:
                    unmatched += 1

                if matched_prod:
                    matched_high += 1
                    crop_path = f"temp_crops/page_{p_idx+1}_r{r}_c{c}.webp"
                    photo_crop.save(crop_path, format="WEBP")
                    applied_rows.append({
                        "page": p_idx + 1,
                        "product_id": matched_prod['id'],
                        "name_en": matched_prod['name_en'],
                        "name_ar": matched_prod['name_ar'],
                        "price": matched_prod['price'],
                        "ocr_ar": extracted_ar,
                        "ocr_price": extracted_price,
                        "crop_path": crop_path
                    })
                elif is_ambiguous:
                    ambiguous += 1
                    review_rows.append({
                        "page": p_idx + 1,
                        "ocr_en": extracted_en,
                        "ocr_ar": extracted_ar,
                        "ocr_price": extracted_price,
                        "status": "AMBIGUOUS"
                    })
                else:
                    review_rows.append({
                        "page": p_idx + 1,
                        "ocr_en": extracted_en,
                        "ocr_ar": extracted_ar,
                        "ocr_price": extracted_price,
                        "status": "UNMATCHED"
                    })

    # Write review.csv
    with open("review.csv", "w", encoding="utf-8", newline="") as f:
        writer = csv.DictWriter(f, fieldnames=["page", "ocr_en", "ocr_ar", "ocr_price", "status"])
        writer.writeheader()
        writer.writerows(review_rows)

    print("\n=== SUMMARY ===")
    print(f"Cards read: {cards_read}")
    print(f"Matched with high confidence: {matched_high}")
    print(f"Ambiguous: {ambiguous}")
    print(f"Unmatched: {unmatched}")

    print("\n=== FIRST 10 ROWS OF review.csv ===")
    for row in review_rows[:10]:
        print(row)

    print("\n=== 5 RANDOM MATCHED ROWS ===")
    sample_matched = random.sample(applied_rows, min(5, len(applied_rows))) if applied_rows else []
    if not sample_matched:
        print("No high-confidence matches found in pages 2-4 (index/TOC pages).")
    for m in sample_matched:
        print(f"Crop: {m['crop_path']} | OCR Ar: {m['ocr_ar']} | OCR Price: {m['ocr_price']} ---> Matched ID: {m['product_id']}, EN: {m['name_en']}, Price: {m['price']}")

if __name__ == "__main__":
    run_dry_run()
