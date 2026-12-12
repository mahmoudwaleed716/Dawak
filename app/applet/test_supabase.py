import urllib.request
import json

url = "https://tvzlkamwdxtjespmoteg.supabase.co/rest/v1/products?select=id,name_ar,name_en,price,image_url&limit=5"
req = urllib.request.Request(
    url,
    headers={
        "apikey": "sb_publishable_C2ll8oB09Y8kq2MMkNnUfg_adgeKPFc",
        "Authorization": "Bearer sb_publishable_C2ll8oB09Y8kq2MMkNnUfg_adgeKPFc",
        "Accept": "application/json"
    }
)
try:
    with urllib.request.urlopen(req) as resp:
        data = json.loads(resp.read().decode('utf-8'))
        print("Fetched products:", len(data))
        for p in data:
            print(p)
except Exception as e:
    print("Error:", e)
