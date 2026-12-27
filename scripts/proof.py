"""End-to-end check of TH-1 and TH-2 against a running stack: python3 scripts/proof.py [base-url]"""
import json, sys, time, uuid, urllib.request

BASE = (sys.argv[1] if len(sys.argv) > 1 else "http://localhost:8080") + "/api/v1"
ADMIN = ("admin@courierdesk.local", "ChangeMe123!")


def call(path, body=None, token=None, raw=None, content_type="application/json"):
    data = raw if raw is not None else json.dumps(body).encode() if body is not None else None
    req = urllib.request.Request(BASE + path, data=data, headers={"Content-Type": content_type})
    if token:
        req.add_header("Authorization", "Bearer " + token)
    with urllib.request.urlopen(req, timeout=60) as res:
        return json.load(res)


def login(email, password):
    return call("/auth/login", {"email": email, "password": password})["token"]


email = f"proof-{uuid.uuid4().hex[:8]}@example.com"
seller_id = call("/auth/signup", {"name": "Proof", "email": email, "password": "password123"})["id"]
seller, admin = login(email, "password123"), login(*ADMIN)
call(f"/admin/wallets/{seller_id}/topup", {"amountPaise": 10_000_000, "note": "proof"}, admin)

parcel = {"fromPin": "600001", "toPin": "500001", "weightKg": 1, "lengthCm": 10, "widthCm": 10, "heightCm": 10}
call("/quotes", parcel, seller)  # warm up and save the PINs
start = time.time()
call("/quotes", parcel, seller)
print(f"TH-1 compare took {time.time() - start:.2f} s (target < 3.5)")

header = "courier,from_pin,to_pin,weight_kg,length_cm,width_cm,height_cm,receiver_name,receiver_phone,receiver_email,receiver_address\n"
rows = "".join(f"ALPHA,600001,500001,1,10,10,10,Person {i},9876543210,p{i}@example.com,Street {i}\n" for i in range(100))
boundary = uuid.uuid4().hex
body = (f'--{boundary}\r\nContent-Disposition: form-data; name="file"; filename="bulk.csv"\r\n'
        f"Content-Type: text/csv\r\n\r\n{header}{rows}\r\n--{boundary}--\r\n").encode()
start = time.time()
job_id = call("/bulk-jobs", token=seller, raw=body, content_type="multipart/form-data; boundary=" + boundary)["id"]
while (job := call(f"/bulk-jobs/{job_id}", token=seller))["status"] != "DONE" and time.time() - start < 120:
    time.sleep(0.5)
print(f"TH-2 {job['booked']} booked, {job['failed']} failed of {job['total']} in {time.time() - start:.1f} s (target < 30)")
