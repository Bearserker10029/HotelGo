"""
Lambda "hotelgo-fotos" (Python 3.12) detrás de API Gateway HTTP API (payload v2).

Rutas:
  POST /fotos/firmar        -> devuelve una URL + campos para subir UNA foto a S3 (presigned POST, 5 min)
  GET  /fotos/ver/{key+}    -> redirige (302) a una URL firmada de lectura (2 min)

Carpetas que acepta POST /fotos/firmar (campo "carpeta"):
  fotos | habitaciones      -> solo el superadmin o el admin de ESE hotel (hoteles/{id}/fotos|habitaciones/...)
  resenas                   -> el cliente dueño de la reserva (hoteles/{id}/resenas/{codigo}.jpg)
  perfil                    -> la propia cuenta (perfiles/{uid}/{rol}.jpg; el uid sale del token, nunca del pedido);
                               con "borrar": true elimina esa foto

Seguridad:
  * Verifica el token de Firebase (RS256) con las claves públicas de Google. Sin librerías externas.
  * El rol sale de Firestore (cuentas/{uid}) leído con el propio token del usuario, así que las reglas de
    Firestore siguen mandando. Solo 'admin' (de ese hotel) o 'superadmin' pueden subir.
  * La subida queda limitada por la propia firma: carpeta del hotel, image/jpeg y entre 1 B y 1 MB.
  * El bucket es privado; la Lambda solo tiene permiso sobre ese bucket (ver rol en docs/aws-fotos.md).

Variables de entorno: BUCKET (obligatoria), FIREBASE_PROJECT (por defecto hotelgo-89e15).
"""
import base64
import hashlib
import hmac
import json
import os
import re
import time
import urllib.error
import urllib.request
import uuid

import boto3
from botocore.config import Config

BUCKET = os.environ["BUCKET"]
PROJECT = os.environ.get("FIREBASE_PROJECT", "hotelgo-89e15")
JWKS_URL = "https://www.googleapis.com/service_accounts/v1/jwk/securetoken@system.gserviceaccount.com"
MAX_BYTES = 1024 * 1024
CARPETAS = ("fotos", "habitaciones")
ROLES_PERFIL = ("cliente", "admin", "superadmin", "taxista")
# Claves válidas:
#   hoteles/{id}/fotos/{uuid}.jpg | hoteles/{id}/habitaciones/{numero}/{uuid}.jpg
#   hoteles/{id}/resenas/{codigo}.jpg | perfiles/{uid}/{rol}.jpg
KEY_RE = re.compile(
    r"^(?!.*\.\.)(hoteles/\d+/(fotos|habitaciones)/[A-Za-z0-9._\-]{1,40}(/[A-Za-z0-9._\-]{1,60})?"
    r"|hoteles/\d+/resenas/[A-Za-z0-9\-]{1,40}"
    r"|perfiles/[A-Za-z0-9]{6,64}/(cliente|admin|superadmin|taxista))\.jpg$")

s3 = boto3.client("s3", config=Config(signature_version="s3v4"))
_cache = {"hasta": 0, "claves": {}}

# Prefijo ASN.1 de un SHA-256 dentro de una firma PKCS#1 v1.5
_SHA256_PREFIJO = bytes.fromhex("3031300d060960864801650304020105000420")


class Rechazo(Exception):
    def __init__(self, codigo, mensaje):
        super().__init__(mensaje)
        self.codigo = codigo
        self.mensaje = mensaje


def _b64(dato):
    return base64.urlsafe_b64decode(dato + "=" * (-len(dato) % 4))


def _claves_google():
    if time.time() > _cache["hasta"]:
        with urllib.request.urlopen(JWKS_URL, timeout=5) as r:
            claves = json.load(r)["keys"]
        _cache["claves"] = {k["kid"]: k for k in claves}
        _cache["hasta"] = time.time() + 3600
    return _cache["claves"]


def verificar_token(token):
    """Devuelve los datos del token de Firebase o lanza Rechazo(401)."""
    try:
        cab_b64, carga_b64, firma_b64 = token.split(".")
        cabecera = json.loads(_b64(cab_b64))
        carga = json.loads(_b64(carga_b64))
        firma = int.from_bytes(_b64(firma_b64), "big")
    except Exception:
        raise Rechazo(401, "Token mal formado")
    if cabecera.get("alg") != "RS256":
        raise Rechazo(401, "Algoritmo no permitido")
    clave = _claves_google().get(cabecera.get("kid"))
    if clave is None:
        raise Rechazo(401, "Clave desconocida")

    n = int.from_bytes(_b64(clave["n"]), "big")
    e = int.from_bytes(_b64(clave["e"]), "big")
    largo = (n.bit_length() + 7) // 8
    recuperado = pow(firma, e, n).to_bytes(largo, "big")
    digest = hashlib.sha256(f"{cab_b64}.{carga_b64}".encode()).digest()
    relleno = b"\x00\x01" + b"\xff" * (largo - len(_SHA256_PREFIJO) - len(digest) - 3) + b"\x00"
    esperado = relleno + _SHA256_PREFIJO + digest
    if not hmac.compare_digest(recuperado, esperado):
        raise Rechazo(401, "Firma inválida")

    ahora = time.time()
    if carga.get("exp", 0) < ahora or carga.get("iat", 0) > ahora + 300:
        raise Rechazo(401, "Token vencido")
    if carga.get("aud") != PROJECT or carga.get("iss") != f"https://securetoken.google.com/{PROJECT}":
        raise Rechazo(401, "Token de otro proyecto")
    if not carga.get("sub"):
        raise Rechazo(401, "Token sin usuario")
    return carga


def _firestore(ruta, token):
    url = f"https://firestore.googleapis.com/v1/projects/{PROJECT}/databases/(default)/documents/{ruta}"
    req = urllib.request.Request(url, headers={"Authorization": f"Bearer {token}"})
    try:
        with urllib.request.urlopen(req, timeout=5) as r:
            return json.load(r).get("fields", {})
    except urllib.error.HTTPError as err:
        if err.code in (403, 404):
            return None
        raise


def _valor(campo):
    if not campo:
        return None
    return campo.get("stringValue", campo.get("integerValue"))


def autorizar_subida(token, uid, hotel_id):
    """Solo el superadmin o el admin de ESE hotel."""
    cuenta = _firestore(f"cuentas/{uid}", token)
    rol = _valor((cuenta or {}).get("rol"))
    if rol == "superadmin":
        return
    if rol == "admin":
        usuario_id = _valor(cuenta.get("usuarioId"))
        usuario = _firestore(f"usuarios/{usuario_id}", token) if usuario_id else None
        if usuario and str(_valor(usuario.get("hotelAsignadoId"))) == str(hotel_id):
            return
    raise Rechazo(403, "No puedes subir fotos a ese hotel")


def _json(codigo, cuerpo):
    return {"statusCode": codigo, "headers": {"Content-Type": "application/json"}, "body": json.dumps(cuerpo)}


def firmar(evento, base):
    cab = {k.lower(): v for k, v in (evento.get("headers") or {}).items()}
    auth = cab.get("authorization", "")
    if not auth.startswith("Bearer "):
        raise Rechazo(401, "Falta el token")
    token = auth[7:]
    carga = verificar_token(token)

    cuerpo = evento.get("body") or "{}"
    if evento.get("isBase64Encoded"):
        cuerpo = base64.b64decode(cuerpo).decode()
    try:
        datos = json.loads(cuerpo)
        carpeta = datos["carpeta"]
    except Exception:
        raise Rechazo(400, "Pide la carpeta")

    if carpeta == "perfil":
        rol = datos.get("rol")
        if rol not in ROLES_PERFIL:
            raise Rechazo(400, "Rol no permitido")
        key = f"perfiles/{carga['sub']}/{rol}.jpg"          # el uid sale del token verificado
    elif carpeta == "resenas":
        try:
            hotel_id = int(datos["hotelId"])
        except Exception:
            raise Rechazo(400, "Pide hotelId")
        codigo = re.sub(r"[^A-Za-z0-9\-]", "", str(datos.get("codigo", "")))[:40]
        if not codigo:
            raise Rechazo(400, "Falta el código de la reserva")
        reserva = _firestore(f"reservas/{codigo}", token)     # las reglas solo dejan leer las propias
        if not reserva or _valor(reserva.get("clienteUid")) != carga["sub"] \
                or str(_valor(reserva.get("hotelId"))) != str(hotel_id):
            raise Rechazo(403, "Esa reserva no es tuya")
        key = f"hoteles/{hotel_id}/resenas/{codigo}.jpg"
    elif carpeta in CARPETAS:
        try:
            hotel_id = int(datos["hotelId"])
        except Exception:
            raise Rechazo(400, "Pide hotelId")
        habitacion = re.sub(r"[^A-Za-z0-9._\-]", "-", str(datos.get("habitacion", "")).strip())[:40]
        if carpeta == "habitaciones" and not habitacion:
            raise Rechazo(400, "Falta la habitación")
        autorizar_subida(token, carga["sub"], hotel_id)
        partes = ["hoteles", str(hotel_id), carpeta] + ([habitacion] if carpeta == "habitaciones" else [])
        key = "/".join(partes) + f"/{uuid.uuid4()}.jpg"
    else:
        raise Rechazo(400, "Carpeta no permitida")
    if not KEY_RE.match(key):
        raise Rechazo(400, "Nombre no válido")
    if carpeta == "perfil" and datos.get("borrar") is True:   # la persona quitó su foto de perfil
        s3.delete_object(Bucket=BUCKET, Key=key)
        return _json(200, {"borrado": True})
    post = s3.generate_presigned_post(
        BUCKET, key,
        Fields={"Content-Type": "image/jpeg"},
        Conditions=[{"Content-Type": "image/jpeg"}, ["content-length-range", 1, MAX_BYTES]],
        ExpiresIn=300,
    )
    return _json(200, {"url": post["url"], "campos": post["fields"], "key": key, "urlLectura": f"{base}/fotos/ver/{key}"})


def ver(evento):
    key = (evento.get("pathParameters") or {}).get("key", "")
    if not KEY_RE.match(key):
        raise Rechazo(404, "No existe")
    url = s3.generate_presigned_url("get_object", Params={"Bucket": BUCKET, "Key": key}, ExpiresIn=120)
    return {"statusCode": 302, "headers": {"Location": url, "Cache-Control": "private, max-age=60"}, "body": ""}


def handler(evento, contexto):
    http = evento["requestContext"]["http"]
    base = "https://" + evento["requestContext"]["domainName"]
    try:
        if http["method"] == "POST" and evento["rawPath"] == "/fotos/firmar":
            return firmar(evento, base)
        if http["method"] == "GET" and evento["rawPath"].startswith("/fotos/ver/"):
            return ver(evento)
        raise Rechazo(404, "No existe")
    except Rechazo as r:
        return _json(r.codigo, {"error": r.mensaje})
    except Exception as e:  # nunca devolver detalles internos
        print("ERROR", repr(e))
        return _json(500, {"error": "Error interno"})
