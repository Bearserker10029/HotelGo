"""
Lambda "hotelgo-fotos-validar" (Python 3.12). Se activa por SQS: S3 avisa de cada foto subida y esta función comprueba
el CONTENIDO real del archivo, no lo que el cliente declaró:

  * debe empezar con la firma de un JPEG (FF D8 FF) y pesar entre 1 B y 1 MB;
  * si no cumple, borra el objeto del bucket y deja el motivo en el registro.

Si la función falla (error de red, permisos), SQS reintenta hasta 3 veces y luego manda el mensaje a la cola de
errores hotelgo-fotos-dlq para revisarlo a mano.

Variables de entorno: ninguna (el bucket viene en el propio aviso de S3).
"""
import json
import urllib.parse

import boto3
from botocore.exceptions import ClientError

s3 = boto3.client("s3")
MAX_BYTES = 1024 * 1024
FIRMA_JPEG = b"\xff\xd8\xff"


def evaluar(cabecera, tamano):
    """Devuelve None si la foto es válida, o el motivo del rechazo."""
    if tamano < 1:
        return "archivo vacío"
    if tamano > MAX_BYTES:
        return "pesa más de 1 MB"
    if not cabecera.startswith(FIRMA_JPEG):
        return "no es un JPEG (firma inválida)"
    return None


def handler(evento, contexto):
    for mensaje in evento.get("Records", []):
        cuerpo = json.loads(mensaje["body"])
        for ev in cuerpo.get("Records", []):  # un aviso de prueba de S3 no trae "Records"
            if not ev.get("eventName", "").startswith("ObjectCreated"):
                continue
            bucket = ev["s3"]["bucket"]["name"]
            key = urllib.parse.unquote_plus(ev["s3"]["object"]["key"])
            try:
                tamano = s3.head_object(Bucket=bucket, Key=key)["ContentLength"]
                cabecera = s3.get_object(Bucket=bucket, Key=key, Range="bytes=0-11")["Body"].read() if tamano else b""
            except ClientError as e:
                if e.response["Error"]["Code"] in ("404", "NoSuchKey", "NotFound"):
                    continue  # ya no existe (se reemplazó o se borró)
                raise
            motivo = evaluar(cabecera, tamano)
            if motivo is None:
                print(json.dumps({"resultado": "OK", "key": key, "bytes": tamano}))
            else:
                s3.delete_object(Bucket=bucket, Key=key)
                print(json.dumps({"resultado": "RECHAZADA", "key": key, "bytes": tamano, "motivo": motivo}))
    return {"procesados": len(evento.get("Records", []))}
