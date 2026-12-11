#!/usr/bin/env python3
"""Exporta el contrato solo si cumple OAS y las comprobaciones locales del proyecto."""
import argparse
import json
from pathlib import Path
from urllib.request import urlopen
from openapi_spec_validator import validate

RAIZ = Path(__file__).resolve().parents[1]
AREAS = ("mascotas", "citas", "expedientes", "productos", "ventas", "recompensas")


def comprobar(nodo, documento):
    if isinstance(nodo, dict):
        if "example" in nodo and "examples" in nodo:
            raise ValueError("example y examples no pueden coexistir")
        referencia = nodo.get("$ref", "")
        if referencia.startswith("#/"):
            destino = documento
            for segmento in referencia[2:].split("/"):
                destino = destino[segmento.replace("~1", "/").replace("~0", "~")]
        for valor in nodo.values():
            comprobar(valor, documento)
    elif isinstance(nodo, list):
        for valor in nodo:
            comprobar(valor, documento)


def main():
    argumentos = argparse.ArgumentParser(description=__doc__)
    argumentos.add_argument("--url", default="http://localhost:8080/v3/api-docs")
    opciones = argumentos.parse_args()
    with urlopen(opciones.url, timeout=30) as respuesta:
        documento = json.load(respuesta)
    validate(documento)
    comprobar(documento, documento)
    if "ErrorResponse" not in documento.get("components", {}).get("schemas", {}):
        raise ValueError("Falta ErrorResponse: revisar el personalizador y sus referencias")
    for ruta, operaciones in documento["paths"].items():
        if not any(ruta.startswith("/api/" + area) for area in AREAS):
            continue
        for metodo, operacion in operaciones.items():
            if metodo == "post" and not ruta.endswith("/canjes") and "201" not in operacion["responses"]:
                raise ValueError(f"La creación {ruta} debe declarar 201")
    # No sobrescribe el entregable cuando la validación falla.
    salida = RAIZ / "openapi.json"
    salida.write_text(json.dumps(documento, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    print("OpenAPI válido. Archivo actualizado: openapi.json")


if __name__ == "__main__":
    main()
