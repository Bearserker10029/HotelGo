"""Pruebas locales de fotos_firmar.py (sin AWS ni Google): python test_fotos_firmar.py"""
import json, os, sys, types

os.environ["BUCKET"] = "bucket-prueba"
for m in ("boto3", "botocore", "botocore.config"):
    sys.modules[m] = types.ModuleType(m)
BORRADOS = []
class _S3:
    def delete_object(self, Bucket, Key): BORRADOS.append(Key)
    def generate_presigned_post(self, bucket, key, **kw): return {"url": "https://s3/x", "fields": {"key": key}}
    def generate_presigned_url(self, op, Params, ExpiresIn): return "https://s3/firmado/" + Params["Key"]
sys.modules["boto3"].client = lambda *a, **k: _S3()
sys.modules["botocore.config"].Config = lambda **k: None
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import fotos_firmar as f

UID = "854EhU5b6latSkPNCgfArajzNfS2"
f.verificar_token = lambda t: {"sub": UID if t == "tok-cliente" else "ADMINuid123456"}
FS = {}
f._firestore = lambda ruta, token: FS.get((ruta, token))

def evento(cuerpo, token="tok-cliente", metodo="POST", ruta="/fotos/firmar", **extra):
    return {"requestContext": {"http": {"method": metodo}, "domainName": "api.test"}, "rawPath": ruta,
            "headers": {"Authorization": "Bearer " + token} if token else {}, "body": json.dumps(cuerpo), **extra}

fallos = 0
def prueba(nombre, ev, codigo, clave=None):
    global fallos
    r = f.handler(ev, None)
    cuerpo = json.loads(r["body"]) if r.get("body") else {}
    ok = r["statusCode"] == codigo and (clave is None or cuerpo.get("key") == clave)
    fallos += 0 if ok else 1
    print(("OK   " if ok else "FALLA"), nombre, "->", r["statusCode"], cuerpo.get("key") or cuerpo.get("error") or "")

# Perfil: el uid sale del token
prueba("perfil propio", evento({"carpeta": "perfil", "rol": "cliente"}), 200, f"perfiles/{UID}/cliente.jpg")
prueba("perfil: intenta fijar otro uid en el pedido", evento({"carpeta": "perfil", "rol": "cliente", "uid": "OTRO"}), 200, f"perfiles/{UID}/cliente.jpg")
prueba("perfil: rol inventado", evento({"carpeta": "perfil", "rol": "root"}), 400)
prueba("perfil: rol con ruta", evento({"carpeta": "perfil", "rol": "../admin"}), 400)
prueba("perfil: sin token", evento({"carpeta": "perfil", "rol": "cliente"}, token=None), 401)

FS[("reservas/HG-D1001", "tok-cliente")] = {"clienteUid": {"stringValue": UID}, "hotelId": {"integerValue": "1"}}
BORRADOS.clear()
prueba("perfil: borrar la propia foto", evento({"carpeta": "perfil", "rol": "admin", "borrar": True}), 200)
fallos += 0 if BORRADOS == [f"perfiles/{UID}/admin.jpg"] else 1
print("OK   " if BORRADOS == [f"perfiles/{UID}/admin.jpg"] else "FALLA", "solo se borró la clave propia:", BORRADOS)
BORRADOS.clear()
prueba("perfil: borrar con otro uid en el pedido", evento({"carpeta": "perfil", "rol": "admin", "borrar": True, "uid": "OTRO"}), 200)
fallos += 0 if BORRADOS == [f"perfiles/{UID}/admin.jpg"] else 1
prueba("resenas: 'borrar' se ignora", evento({"carpeta": "resenas", "hotelId": 1, "codigo": "HG-D1001", "borrar": True}), 200, "hoteles/1/resenas/HG-D1001.jpg")

# Reseñas: solo el dueño de la reserva
FS[("reservas/HG-D1001", "tok-cliente")] = {"clienteUid": {"stringValue": UID}, "hotelId": {"integerValue": "1"}}
prueba("reseña propia", evento({"carpeta": "resenas", "hotelId": 1, "codigo": "HG-D1001"}), 200, "hoteles/1/resenas/HG-D1001.jpg")
prueba("reseña: hotel que no es el de la reserva", evento({"carpeta": "resenas", "hotelId": 2, "codigo": "HG-D1001"}), 403)
FS[("reservas/HG-OTRA", "tok-cliente")] = {"clienteUid": {"stringValue": "alguien-mas"}, "hotelId": {"integerValue": "1"}}
prueba("reseña: reserva de otro cliente", evento({"carpeta": "resenas", "hotelId": 1, "codigo": "HG-OTRA"}), 403)
prueba("reseña: reserva inexistente", evento({"carpeta": "resenas", "hotelId": 1, "codigo": "HG-NO"}), 403)
prueba("reseña: código con ruta", evento({"carpeta": "resenas", "hotelId": 1, "codigo": "../../x"}), 403)
prueba("reseña: sin código", evento({"carpeta": "resenas", "hotelId": 1}), 400)

# Hoteles: sigue como antes (solo staff del hotel)
prueba("fotos de hotel: cliente sin rol de admin", evento({"carpeta": "fotos", "hotelId": 1}), 403)
FS[("cuentas/ADMINuid123456", "tok-admin")] = {"rol": {"stringValue": "admin"}, "usuarioId": {"integerValue": "17"}}
FS[("usuarios/17", "tok-admin")] = {"hotelAsignadoId": {"integerValue": "1"}}
r = f.handler(evento({"carpeta": "fotos", "hotelId": 1}, token="tok-admin"), None)
prueba("fotos de hotel: admin de ese hotel", evento({"carpeta": "fotos", "hotelId": 1}, token="tok-admin"), 200)
prueba("fotos de hotel: admin de OTRO hotel", evento({"carpeta": "fotos", "hotelId": 2}, token="tok-admin"), 403)
prueba("habitaciones sin número", evento({"carpeta": "habitaciones", "hotelId": 1}, token="tok-admin"), 400)
prueba("carpeta inventada", evento({"carpeta": "../../etc"}), 400)

# Lectura
for k, esp in [("hoteles/1/fotos/x.jpg", 302), (f"perfiles/{UID}/cliente.jpg", 302), ("hoteles/1/resenas/HG-D1001.jpg", 302),
               ("perfiles/../x/cliente.jpg", 404), ("perfiles/abc/root.jpg", 404), ("otra/cosa.jpg", 404)]:
    prueba("ver " + k, evento({}, token=None, metodo="GET", ruta="/fotos/ver/" + k, pathParameters={"key": k}), esp)

print("\nTODO BIEN" if not fallos else f"\n{fallos} PRUEBA(S) FALLARON")
sys.exit(1 if fallos else 0)
