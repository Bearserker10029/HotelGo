"""Pruebas locales de validar_foto.py (sin AWS): python test_validar_foto.py"""
import json, os, sys, types

for m in ("boto3", "botocore", "botocore.exceptions"):
    sys.modules[m] = types.ModuleType(m)
class ClientError(Exception):
    def __init__(self, resp, op): self.response = resp
sys.modules["botocore.exceptions"].ClientError = ClientError

OBJETOS = {}
BORRADOS = []
class S3:
    def head_object(self, Bucket, Key):
        if Key not in OBJETOS: raise ClientError({"Error": {"Code": "404"}}, "head")
        return {"ContentLength": len(OBJETOS[Key])}
    def get_object(self, Bucket, Key, Range):
        n = int(Range.split("-")[1]) + 1
        return {"Body": types.SimpleNamespace(read=lambda: OBJETOS[Key][:n])}
    def delete_object(self, Bucket, Key): BORRADOS.append(Key); OBJETOS.pop(Key, None)
sys.modules["boto3"].client = lambda *a, **k: S3()
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import validar_foto as v

def evento(*claves, tipo="ObjectCreated:Put"):
    regs = [{"eventName": tipo, "s3": {"bucket": {"name": "b"}, "object": {"key": k}}} for k in claves]
    return {"Records": [{"body": json.dumps({"Records": regs})}]}

fallos = 0
def prueba(nombre, ok):
    global fallos
    fallos += 0 if ok else 1
    print("OK   " if ok else "FALLA", nombre)

JPEG = b"\xff\xd8\xff\xe0" + b"\x00" * 500
OBJETOS.update({"hoteles/1/fotos/buena.jpg": JPEG, "hoteles/1/fotos/texto.jpg": b"<?php system($_GET['x']); ?>" * 20,
                "hoteles/1/fotos/png.jpg": b"\x89PNG\r\n\x1a\n" + b"\x00" * 200, "hoteles/1/fotos/vacia.jpg": b"",
                "hoteles/1/fotos/enorme.jpg": b"\xff\xd8\xff" + b"\x00" * (1024 * 1024 + 10), "perfiles/abc123/cliente.jpg": JPEG})
v.handler(evento("hoteles/1/fotos/buena.jpg", "perfiles/abc123/cliente.jpg"), None)
prueba("JPEG válido se conserva", "hoteles/1/fotos/buena.jpg" in OBJETOS and "perfiles/abc123/cliente.jpg" in OBJETOS)
v.handler(evento("hoteles/1/fotos/texto.jpg"), None)
prueba("texto/script disfrazado de .jpg se borra", "hoteles/1/fotos/texto.jpg" in BORRADOS)
v.handler(evento("hoteles/1/fotos/png.jpg"), None)
prueba("PNG con extensión .jpg se borra", "hoteles/1/fotos/png.jpg" in BORRADOS)
v.handler(evento("hoteles/1/fotos/vacia.jpg"), None)
prueba("archivo vacío se borra", "hoteles/1/fotos/vacia.jpg" in BORRADOS)
v.handler(evento("hoteles/1/fotos/enorme.jpg"), None)
prueba("JPEG de más de 1 MB se borra", "hoteles/1/fotos/enorme.jpg" in BORRADOS)
n = len(BORRADOS)
v.handler(evento("hoteles/1/fotos/ya-no-existe.jpg"), None)
prueba("objeto inexistente se ignora sin error", len(BORRADOS) == n)
v.handler(evento("hoteles/1/fotos/buena.jpg", tipo="ObjectRemoved:Delete"), None)
prueba("evento de borrado se ignora", "hoteles/1/fotos/buena.jpg" in OBJETOS)
v.handler({"Records": [{"body": json.dumps({"Service": "Amazon S3", "Event": "s3:TestEvent"})}]}, None)
prueba("aviso de prueba de S3 no rompe", True)
v.handler(evento("hoteles/1/fotos/con%20espacio+y.jpg"), None)
prueba("clave con %20 y + se decodifica (no existe: se ignora)", True)
print("\nTODO BIEN" if not fallos else f"\n{fallos} PRUEBA(S) FALLARON")
sys.exit(1 if fallos else 0)
