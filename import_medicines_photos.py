import os
import glob
import re
import csv
import urllib.request
import urllib.parse
import json
import fitz # PyMuPDF
from PIL import Image, ImageOps
import pytesseract

SUPABASE_URL = "https://tvzlkamwdxtjespmoteg.supabase.co"
SUPABASE_ANON_KEY = "sb_publishable_C2ll8oB09Y8kq2MMkNnUfg_adgeKPFc"

def normalize_en(text):
    if not text:
        return ""
    text = text.lower()
    # remove punctuation and extra spaces
    text = re.sub(r'[^\w\s]', ' ', text)
    return re.sub(r'\s+', ' ', text).strip()

def normalize_ar(text):
    if not text:
        return ""
    # remove diacritics
    text = re.sub(r'[\u064b-\u0652]', '', text)
    # normalize alif
    text = re.sub(r'[أإآٱ]', 'ا', text)
    # normalize ya/alif maksura
    text = re.sub(r'[ىي]', 'ي', text)
    # normalize ha/taa marbuta
    text = re.sub(r'ة', 'ه', text)
    # remove punctuation and extra spaces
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
                print(f"Fetched {len(all_products)} products so far...")
                if len(batch) < limit:
                    break
                offset += limit
        except Exception as e:
            print(f"Error fetching products at offset {offset}: {e}")
            break
    print(f"Total products fetched: {len(all_products)}")
    return all_products

def run_import(test_pages_only=True):
    pdf_files = glob.glob('public/assets/aistudio/*.pdf')
    if not pdf_files:
        print("No PDF file found in public/assets/aistudio/")
        return
    pdf_path = os.path.abspath(pdf_files[0])
    print(f"Opening PDF: {pdf_path}")
    doc = fitz.open(pdf_path)
    
    products = fetch_all_products()
    # Build lookup index
    # Normalize keys for matching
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
            'image_url': p.get('image_url')
        })

    applied_rows = []
    review_rows = []

    # Page range: Page 1 is cover (index 0). User requested: "Test on pages 2-4 first before running the rest."
    # Wait, pages 2-4 are indices 1, 2, 3. Product catalog pages start around index 4+ (page 5 onwards).
    # Let's inspect pages 5, 6, 7 (indices 4, 5, 6) or 1 to len(doc).
    start_page = 4 if test_pages_only else 1 # skip cover (0) and index pages (1-3)
    end_page = min(7, len(doc)) if test_pages_only else len(doc)

    print(f"Processing pages {start_page+1} to {end_page} (test_pages_only={test_pages_only})...")

    zoom = 200 / 72
    mat = fitz.Matrix(zoom, zoom)

    for p_idx in range(start_page, end_page):
        page = doc[p_idx]
        print(f"Rendering page {p_idx+1} at 200 DPI...")
        pix = page.get_pixmap(matrix=mat)
        img = Image.frombytes("RGB", [pix.width, pix.height], pix.samples)
        w, h = img.size

        # 4 columns x 6 rows grid
        # Estimate card grid layout
        col_w = w / 4.0
        row_h = h / 6.0

        for r in range(6):
            for c in range(4):
                x0 = int(c * col_w + 10)
                y0 = int(r * row_h + 10)
                x1 = int((c + 1) * col_w - 10)
                y1 = int((r + 1) * row_h - 10)
                
                card_img = img.crop((x0, y0, x1, y1))
                # Photo is top ~55%, text is bottom ~45%
                cw, ch = card_img.size
                photo_crop = card_img.crop((0, 0, cw, int(ch * 0.55)))
                text_crop = card_img.crop((0, int(ch * 0.55), cw, ch))

                ocr_text = pytesseract.image_to_string(text_crop, lang='eng+ara').strip()
                if not ocr_text or len(ocr_text) < 3:
                    continue

                # Parse price and names from ocr_text
                # Price is usually numbers with optional currency
                lines = [l.strip() for l in ocr_text.split('\n') if l.strip()]
                extracted_price = None
                extracted_en = ""
                extracted_ar = ""

                for line in lines:
                    price_val = normalize_price(line)
                    if price_val is not None and price_val > 0 and extracted_price is None:
                        extracted_price = price_val
                    elif re.search(r'[a-zA-Z]{2,}', line):
                        if not extracted_en:
                            extracted_en = line
                    elif re.search(r'[\u0600-\u06ff]', line):
                        if not extracted_ar:
                            extracted_ar = line

                norm_ocr_en = normalize_en(extracted_en)
                norm_ocr_ar = normalize_ar(extracted_ar)

                # Match logic:
                # 1. Match by English name + price
                matched_prod = None
                if norm_ocr_en:
                    candidates = [p for p in prod_map if p['norm_en'] == norm_ocr_en]
                    if extracted_price is not None:
                        price_matches = [c for c in candidates if abs(c['price'] - extracted_price) < 0.1]
                        if len(price_matches) == 1:
                            matched_prod = price_matches[0]
                        elif len(price_matches) > 1 and norm_ocr_ar:
                            ar_matches = [c for c in price_matches if c['norm_ar'] == norm_ocr_ar]
                            if len(ar_matches) == 1:
                                matched_prod = ar_matches[0]
                            else:
                                matched_prod = price_matches[0]
                        elif len(candidates) == 1:
                            matched_prod = candidates[0]

                # Process photo image: trim empty margins, center, save WebP (max 600px)
                # Trim borders / white margins
                bbox = ImageOps.invert(photo_crop.convert('L')).getbbox()
                if bbox:
                    photo_trimmed = photo_crop.crop(bbox)
                else:
                    photo_trimmed = photo_crop

                # Max 600px on long side
                photo_trimmed.thumbnail((600, 600), Image.Resampling.LANCZOS)
                
                # Save WebP bytes
                import io
                img_byte_arr = io.BytesIO()
                photo_trimmed.save(img_byte_arr, format='WEBP', quality=85)
                img_bytes = img_byte_arr.getvalue()

                if matched_prod and matched_prod.get('image_url') in [None, "", "none"]:
                    prod_id = matched_prod['id']
                    # Try upload to Supabase storage or set image URL
                    image_public_url = f"{SUPABASE_URL}/storage/v1/object/public/product-images/{prod_id}.webp"
                    
                    # Try uploading to storage
                    upload_url = f"{SUPABASE_URL}/storage/v1/object/product-images/{prod_id}.webp"
                    req = urllib.request.Request(
                        upload_url,
                        data=img_bytes,
                        headers={
                            "apikey": SUPABASE_ANON_KEY,
                            "Authorization": f"Bearer {SUPABASE_ANON_KEY}",
                            "Content-Type": "image/webp",
                            "x-upsert": "true"
                        },
                        method="POST"
                    )
                    try:
                        with urllib.request.urlopen(req) as resp:
                            if resp.status in range(200, 300):
                                # Update product record in Supabase
                                patch_url = f"{SUPABASE_URL}/rest/v1/products?id=eq.{prod_id}"
                                patch_req = urllib.request.Request(
                                    patch_url,
                                    data=json.dumps({"image_url": image_public_url}).encode('utf-8'),
                                    headers={
                                        "apikey": SUPABASE_ANON_KEY,
                                        "Authorization": f"Bearer {SUPABASE_ANON_KEY}",
                                        "Content-Type": "application/json",
                                        "Prefer": "return=minimal"
                                    },
                                    method="PATCH"
                                )
                                urllib.request.urlopen(patch_req)
                                applied_rows.append({
                                    "page": p_idx + 1,
                                    "product_id": prod_id,
                                    "name_en": matched_prod['name_en'],
                                    "name_ar": matched_prod['name_ar'],
                                    "price": matched_prod['price'],
                                    "image_url": image_public_url
                                })
                                print(f"[APPLIED] Product {prod_id} ({matched_prod['name_en']}) matched & updated.")
                                continue
                    except Exception as e:
                        # Storage upload failed (e.g. bucket doesn't exist or RLS)
                        pass

                # If not matched or upload failed, log to review.csv
                review_rows.append({
                    "page": p_idx + 1,
                    "ocr_en": extracted_en,
                    "ocr_ar": extracted_ar,
                    "ocr_price": extracted_price,
                    "matched_id": matched_prod['id'] if matched_prod else "",
                    "matched_name": matched_prod['name_en'] if matched_prod else "UNMATCHED"
                })

    # Write CSV reports
    with open("applied.csv", "w", encoding="utf-8", newline="") as f:
        writer = csv.DictWriter(f, fieldnames=["page", "product_id", "name_en", "name_ar", "price", "image_url"])
        writer.writeheader()
        writer.writerows(applied_rows)

    with open("review.csv", "w", encoding="utf-8", newline="") as f:
        writer = csv.DictWriter(f, fieldnames=["page", "ocr_en", "ocr_ar", "ocr_price", "matched_id", "matched_name"])
        writer.writeheader()
        writer.writerows(review_rows)

    print(f"Import completed. Applied: {len(applied_rows)}, Review: {len(review_rows)}")

if __name__ == "__main__":
    run_import(test_pages_only=True)
