import urllib.request
import json

supabase_url = "https://tvzlkamwdxtjespmoteg.supabase.co"
anon_key = "sb_publishable_C2ll8oB09Y8kq2MMkNnUfg_adgeKPFc"

req = urllib.request.Request(
    f"{supabase_url}/rest/v1/products?select=id,name_ar,name_en,price,image_url&limit=10",
    headers={
        "apikey": anon_key,
        "Authorization": f"Bearer {anon_key}",
        "Accept": "application/json"
    }
)
with urllib.request.urlopen(req) as resp:
    products = json.loads(resp.read().decode('utf-8'))
    for p in products:
        print(p)
